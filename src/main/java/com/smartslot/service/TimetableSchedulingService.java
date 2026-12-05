package com.smartslot.service;

import com.smartslot.dao.SchedulingSnapshotRepository;
import com.smartslot.dao.jdbc.JdbcSolverRunDao;
import com.smartslot.dao.jdbc.JdbcTimetableDao;
import com.smartslot.dao.jdbc.JdbcTimetableEntryDao;
import com.smartslot.db.MysqlAdvisoryLocks;
import com.smartslot.db.TransactionCallback;
import com.smartslot.db.TransactionManager;
import com.smartslot.dto.SchedulingSnapshot;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.FacultyAvailability;
import com.smartslot.model.FacultySubject;
import com.smartslot.model.SolverRun;
import com.smartslot.model.TeachingRequirement;
import com.smartslot.model.Timetable;
import com.smartslot.model.TimetableEntry;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.enums.SolverRunStatus;
import com.smartslot.model.enums.TimetableStatus;
import com.smartslot.scheduler.algorithm.BacktrackingScheduler;
import com.smartslot.scheduler.algorithm.GreedyScheduler;
import com.smartslot.scheduler.algorithm.SchedulingAlgorithm;
import com.smartslot.scheduler.input.SchedulingInputPreparer;
import com.smartslot.scheduler.input.TermSchedulingPolicy;
import com.smartslot.scheduler.model.QualityScore;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingPurpose;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.model.SolverOutcome;
import com.smartslot.scheduler.optimize.LocalSearchOptimizer;
import com.smartslot.scheduler.parallel.ParallelAlgorithmComparator;
import com.smartslot.service.support.ScheduleContentFingerprint;
import com.smartslot.service.support.SessionGuard;
import com.smartslot.session.SessionManager;
import com.smartslot.util.AppClock;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Orchestrates snapshot load, solve (no open TX), validation, explicit draft save,
 * and read-only saved timetable retrieval.
 */
public final class TimetableSchedulingService {

    public enum AlgorithmChoice {
        GREEDY,
        BACKTRACKING
    }

    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;
    private final SchedulingSnapshotRepository snapshotRepository;
    private final AcademicTermService academicTermService;
    private final JdbcTimetableDao timetableDao;
    private final JdbcTimetableEntryDao timetableEntryDao;
    private final JdbcSolverRunDao solverRunDao;
    private final AppClock clock;

    public TimetableSchedulingService(
            TransactionManager transactionManager,
            SessionManager sessionManager,
            SchedulingSnapshotRepository snapshotRepository,
            AcademicTermService academicTermService,
            JdbcTimetableDao timetableDao,
            JdbcTimetableEntryDao timetableEntryDao,
            JdbcSolverRunDao solverRunDao,
            AppClock clock) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.sessionManager = Objects.requireNonNull(sessionManager);
        this.snapshotRepository = Objects.requireNonNull(snapshotRepository);
        this.academicTermService = Objects.requireNonNull(academicTermService);
        this.timetableDao = Objects.requireNonNull(timetableDao);
        this.timetableEntryDao = Objects.requireNonNull(timetableEntryDao);
        this.solverRunDao = Objects.requireNonNull(solverRunDao);
        this.clock = Objects.requireNonNull(clock);
    }

    public record PreparedRun(
            AcademicTerm term,
            SchedulingSnapshot snapshot,
            SchedulingProblem problem,
            String inputFingerprint,
            List<String> warnings,
            SchedulingPurpose purpose) {
    }

    public record SaveDraftResult(long timetableId, int versionNumber, String name) {
    }

    public record SavedTimetableSummary(
            long timetableId,
            long academicTermId,
            String name,
            int versionNumber,
            TimetableStatus status,
            String algorithmName,
            BigDecimal qualityScore,
            LocalDateTime createdAt,
            Integer scheduledSessions,
            Integer scheduledPeriods,
            Long solverRunId) {
    }

    public record SavedTimetableDetail(
            SavedTimetableSummary summary,
            AcademicTerm term,
            SchedulingSnapshot snapshot,
            List<TimetableEntry> entries) {
    }

    public PreparedRun prepare(long termId, SchedulingPurpose purpose) {
        SessionGuard.requireAdministrator(sessionManager);
        AcademicTerm term = requireTerm(termId);
        TermSchedulingPolicy.Decision decision = TermSchedulingPolicy.evaluate(term, purpose, clock);
        if (!decision.allowed()) {
            throw new ValidationException(decision.denialReason());
        }
        SchedulingSnapshot snapshot = transactionManager.executeInTransaction(
                (TransactionCallback<SchedulingSnapshot>) c -> snapshotRepository.loadForTerm(c, termId));
        SchedulingProblem problem = SchedulingInputPreparer.fromSnapshot(snapshot);
        return new PreparedRun(term, snapshot, problem, fingerprint(snapshot), decision.warnings(), purpose);
    }

    public SchedulingSnapshot loadSnapshotForReadiness(long termId) {
        SessionGuard.requireAdministrator(sessionManager);
        return transactionManager.executeInTransaction(
                (TransactionCallback<SchedulingSnapshot>) c -> snapshotRepository.loadForTerm(c, termId));
    }

    public SchedulingResult solve(
            PreparedRun prepared,
            AlgorithmChoice choice,
            SchedulingConfiguration configuration) {
        SessionGuard.requireAdministrator(sessionManager);
        if (configuration != null
                && configuration.cancellationToken() != null
                && configuration.cancellationToken().isCancelled()) {
            // Honour pre-start cancellation without inventing COMPLETE
            return new GreedyScheduler().solve(prepared.problem(), configuration);
        }
        SchedulingAlgorithm algorithm = choice == AlgorithmChoice.BACKTRACKING
                ? new BacktrackingScheduler()
                : new GreedyScheduler();
        return algorithm.solve(prepared.problem(), configuration);
    }

    public record ComparisonResult(
            SchedulingResult greedy,
            SchedulingResult backtracking,
            boolean parallel,
            long wallClockMs,
            Long greedyTaskMs,
            Long backtrackingTaskMs,
            String greedyError,
            String backtrackingError) {

        public ComparisonResult(SchedulingResult greedy, SchedulingResult backtracking) {
            this(greedy, backtracking, false, -1L, null, null, null, null);
        }
    }

    public ComparisonResult compare(PreparedRun prepared, SchedulingConfiguration configuration) {
        SessionGuard.requireAdministrator(sessionManager);
        long start = System.nanoTime();
        SchedulingResult greedy = new GreedyScheduler().solve(prepared.problem(), configuration);
        SchedulingResult backtracking = new BacktrackingScheduler().solve(prepared.problem(), configuration);
        long wall = (System.nanoTime() - start) / 1_000_000L;
        return new ComparisonResult(
                greedy,
                backtracking,
                false,
                wall,
                greedy.metrics() == null ? null : greedy.metrics().durationMs(),
                backtracking.metrics() == null ? null : backtracking.metrics().durationMs(),
                null,
                null);
    }

    /**
     * Independent parallel Greedy + Backtracking on equivalent immutable inputs.
     * Failures in one algorithm are isolated; check error fields before using a null result.
     */
    public ComparisonResult compareParallel(PreparedRun prepared, SchedulingConfiguration configuration) {
        SessionGuard.requireAdministrator(sessionManager);
        try (ParallelAlgorithmComparator comparator = new ParallelAlgorithmComparator()) {
            ParallelAlgorithmComparator.ParallelComparison raw =
                    comparator.compare(prepared.problem(), configuration);
            return new ComparisonResult(
                    raw.greedy(),
                    raw.backtracking(),
                    true,
                    raw.wallClockMs(),
                    raw.greedyTaskMs(),
                    raw.backtrackingTaskMs(),
                    raw.greedyError(),
                    raw.backtrackingError());
        }
    }

    public LocalSearchOptimizer.OptimizationReport optimizeSelected(
            PreparedRun prepared,
            SchedulingResult baseline,
            SchedulingConfiguration configuration,
            LocalSearchOptimizer.OptimizationBudget budget) {
        SessionGuard.requireAdministrator(sessionManager);
        Objects.requireNonNull(baseline, "baseline");
        return LocalSearchOptimizer.optimize(
                prepared.problem(),
                baseline,
                configuration,
                budget == null ? LocalSearchOptimizer.OptimizationBudget.defaults() : budget);
    }

    public List<SavedTimetableSummary> listSavedTimetables(long termId) {
        SessionGuard.requireAdministrator(sessionManager);
        return transactionManager.executeInTransaction((TransactionCallback<List<SavedTimetableSummary>>) c -> {
            List<Timetable> headers = timetableDao.findByTermId(c, termId);
            List<SolverRun> runs = solverRunDao.findByTermId(c, termId);
            List<SavedTimetableSummary> out = new ArrayList<>();
            for (Timetable t : headers) {
                SolverRun run = runs.stream()
                        .filter(r -> t.getId().equals(r.getTimetableId()))
                        .findFirst()
                        .orElse(null);
                int periodCount = timetableEntryDao.findByTimetableId(c, t.getId()).size();
                out.add(new SavedTimetableSummary(
                        t.getId(),
                        t.getAcademicTermId(),
                        t.getName(),
                        t.getVersionNumber(),
                        t.getStatus(),
                        run == null ? null : run.getAlgorithmName(),
                        t.getQualityScore(),
                        t.getCreatedAt(),
                        run == null ? null : run.getScheduledSessionCount(),
                        periodCount,
                        run == null ? null : run.getId()));
            }
            out.sort(Comparator.comparingInt(SavedTimetableSummary::versionNumber).reversed());
            return out;
        });
    }

    /** Read-only solver-run history for the academic term (no mutations). */
    public List<SolverRun> listSolverRuns(long termId) {
        SessionGuard.requireAdministrator(sessionManager);
        return transactionManager.executeInTransaction((TransactionCallback<List<SolverRun>>) c ->
                List.copyOf(solverRunDao.findByTermId(c, termId)));
    }

    public SavedTimetableDetail loadSavedTimetable(long timetableId) {
        SessionGuard.requireAdministrator(sessionManager);
        return transactionManager.executeInTransaction((TransactionCallback<SavedTimetableDetail>) c -> {
            Timetable header = timetableDao.findById(c, timetableId)
                    .orElseThrow(() -> new ValidationException("Saved timetable was not found."));
            List<TimetableEntry> entries = timetableEntryDao.findByTimetableId(c, timetableId);
            List<SolverRun> runs = solverRunDao.findByTermId(c, header.getAcademicTermId());
            SolverRun run = runs.stream()
                    .filter(r -> header.getId().equals(r.getTimetableId()))
                    .findFirst()
                    .orElse(null);
            SchedulingSnapshot snapshot = snapshotRepository.loadForTerm(c, header.getAcademicTermId());
            AcademicTerm term = snapshot.getAcademicTerm();
            SavedTimetableSummary summary = new SavedTimetableSummary(
                    header.getId(),
                    header.getAcademicTermId(),
                    header.getName(),
                    header.getVersionNumber(),
                    header.getStatus(),
                    run == null ? null : run.getAlgorithmName(),
                    header.getQualityScore(),
                    header.getCreatedAt(),
                    run == null ? null : run.getScheduledSessionCount(),
                    entries.size(),
                    run == null ? null : run.getId());
            return new SavedTimetableDetail(summary, term, snapshot, List.copyOf(entries));
        });
    }

    /**
     * Persists a complete validated draft. Rejects equivalent content already saved for the term
     * (application-level protection; direct SQL is not covered).
     */
    public SaveDraftResult saveDraft(
            PreparedRun prepared,
            SchedulingResult result,
            AlgorithmChoice algorithm,
            String timetableName) {
        SessionGuard.requireAdministrator(sessionManager);
        if (!result.isCompleteAndValid()) {
            throw new ValidationException(
                    "Only complete, independently validated schedules can be saved as DRAFT.");
        }
        if (result.outcome() == SolverOutcome.CANCELLED
                || result.outcome() == SolverOutcome.TIMEOUT
                || result.outcome() == SolverOutcome.FAILED) {
            throw new ValidationException("Cancelled, timed-out or failed results cannot be saved.");
        }
        if (result.qualityScore() == null
                || result.qualityScore().kind() != QualityScore.QualityKind.FINAL) {
            throw new ValidationException(
                    "Draft save requires a final quality score for a complete valid timetable.");
        }
        AcademicTerm freshTerm = requireTerm(prepared.term().getId());
        TermSchedulingPolicy.Decision decision =
                TermSchedulingPolicy.evaluate(freshTerm, prepared.purpose(), clock);
        if (!decision.allowed()) {
            throw new ValidationException(decision.denialReason());
        }
        String contentFingerprint = ScheduleContentFingerprint.fromAssignments(result.assignments());
        long rawUserId = sessionManager.requireUser().getUserId();
        Long createdBy = rawUserId > 0 ? rawUserId : null;
        LocalDateTime started = LocalDateTime.now();
        return transactionManager.executeInTransaction((TransactionCallback<SaveDraftResult>) c -> {
            try {
                MysqlAdvisoryLocks.acquireForTransaction(
                        c, MysqlAdvisoryLocks.timetableVersion(prepared.term().getId()));
            } catch (SQLException ex) {
                throw new ValidationException("Unable to allocate timetable version safely.");
            }
            SchedulingSnapshot fresh = snapshotRepository.loadForTerm(c, prepared.term().getId());
            String freshFp = fingerprint(fresh);
            if (!freshFp.equals(prepared.inputFingerprint())) {
                throw new ValidationException(
                        "Scheduling inputs changed since generation. Re-run the solver before saving.");
            }
            Optional<Timetable> duplicate = findEquivalentDraft(c, prepared.term().getId(), contentFingerprint);
            if (duplicate.isPresent()) {
                Timetable existing = duplicate.get();
                throw new ValidationException(
                        "An equivalent timetable is already saved as id="
                                + existing.getId()
                                + " (version " + existing.getVersionNumber()
                                + "). Open it from Saved Timetables instead of saving again.");
            }
            int nextVersion = timetableDao.findByTermId(c, prepared.term().getId()).stream()
                    .mapToInt(Timetable::getVersionNumber)
                    .max()
                    .orElse(0) + 1;
            Timetable header = new Timetable();
            header.setAcademicTermId(prepared.term().getId());
            String name = timetableName == null || timetableName.isBlank()
                    ? "Draft v" + nextVersion
                    : timetableName.trim();
            header.setName(name);
            header.setVersionNumber(nextVersion);
            header.setParentTimetableId(null);
            header.setStatus(TimetableStatus.DRAFT);
            header.setQualityScore(BigDecimal.valueOf(result.qualityScore().total())
                    .setScale(2, RoundingMode.HALF_UP));
            header.setCreatedByUserId(createdBy);
            long timetableId = timetableDao.insert(c, header);

            List<TimetableEntry> entries = toEntries(prepared.term().getId(), timetableId, result.assignments());
            int inserted = timetableEntryDao.insertAll(c, entries);
            if (inserted != prepared.problem().requiredPeriods()) {
                throw new ValidationException(
                        "Expected " + prepared.problem().requiredPeriods()
                                + " timetable entries, inserted " + inserted + ".");
            }

            SolverRun run = new SolverRun();
            run.setAcademicTermId(prepared.term().getId());
            run.setTimetableId(timetableId);
            run.setAlgorithmName(algorithm.name());
            run.setStatus(mapStatus(result.outcome()));
            run.setStartedAt(started);
            run.setFinishedAt(LocalDateTime.now());
            run.setDurationMs(result.metrics().durationMs());
            run.setScheduledSessionCount(result.metrics().scheduledSessions());
            run.setRequiredSessionCount(result.metrics().requiredSessions());
            run.setHardConflictCount(result.metrics().hardViolations());
            run.setQualityScore(header.getQualityScore());
            run.setConfigSnapshotJson("{\"fingerprint\":\"" + prepared.inputFingerprint()
                    + "\",\"contentFingerprint\":\"" + contentFingerprint + "\"}");
            run.setDiagnosticSummary("Draft save of complete validated timetable.");
            solverRunDao.insert(c, run);
            return new SaveDraftResult(timetableId, nextVersion, name);
        });
    }

    private Optional<Timetable> findEquivalentDraft(java.sql.Connection c, long termId, String contentFingerprint) {
        for (Timetable existing : timetableDao.findByTermId(c, termId)) {
            List<TimetableEntry> entries = timetableEntryDao.findByTimetableId(c, existing.getId());
            String existingFp = ScheduleContentFingerprint.fromEntries(entries);
            if (contentFingerprint.equals(existingFp)) {
                return Optional.of(existing);
            }
        }
        return Optional.empty();
    }

    private AcademicTerm requireTerm(long termId) {
        return academicTermService.listAll().stream()
                .filter(t -> t.getId() != null && t.getId() == termId)
                .findFirst()
                .orElseThrow(() -> new ValidationException("Academic term was not found."));
    }

    private static List<TimetableEntry> toEntries(
            long termId, long timetableId, List<ScheduledAssignment> assignments) {
        List<TimetableEntry> entries = new ArrayList<>();
        for (ScheduledAssignment a : assignments) {
            int offset = 0;
            for (TimeSlot slot : a.slots()) {
                TimetableEntry e = new TimetableEntry();
                e.setAcademicTermId(termId);
                e.setTimetableId(timetableId);
                e.setTeachingRequirementId(a.occurrence().requirementId());
                e.setBatchId(a.occurrence().batchId());
                e.setSubjectId(a.occurrence().subjectId());
                e.setFacultyId(a.facultyId());
                e.setRoomId(a.roomId());
                e.setTimeSlotId(slot.getId());
                e.setSessionGroupId(a.sessionGroupId());
                e.setPeriodOffset(offset++);
                entries.add(e);
            }
        }
        return entries;
    }

    private static SolverRunStatus mapStatus(SolverOutcome outcome) {
        return switch (outcome) {
            case COMPLETE -> SolverRunStatus.COMPLETE;
            case PARTIAL -> SolverRunStatus.PARTIAL;
            case TIMEOUT -> SolverRunStatus.TIMEOUT;
            case CANCELLED -> SolverRunStatus.CANCELLED;
            case PROVEN_INFEASIBLE -> SolverRunStatus.PROVEN_INFEASIBLE;
            case FAILED -> SolverRunStatus.FAILED;
        };
    }

    static String fingerprint(SchedulingSnapshot snapshot) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            StringBuilder sb = new StringBuilder();
            sb.append("term=").append(snapshot.getAcademicTerm().getId())
                    .append('|').append(snapshot.getAcademicTerm().getStatus()).append('|')
                    .append(snapshot.getAcademicTerm().getEndDate()).append('\n');
            snapshot.getActiveBatches().stream()
                    .sorted(Comparator.comparing(b -> b.getId()))
                    .forEach(b -> sb.append("B").append(b.getId()).append(':')
                            .append(b.getStudentStrength()).append(':')
                            .append(b.isActive()).append(';'));
            sb.append('\n');
            snapshot.getActiveFaculty().stream()
                    .sorted(Comparator.comparing(f -> f.getId()))
                    .forEach(f -> sb.append("F").append(f.getId()).append(':')
                            .append(f.getMaxWeeklyPeriods()).append(':')
                            .append(f.isActive()).append(';'));
            sb.append('\n');
            snapshot.getActiveSubjects().stream()
                    .sorted(Comparator.comparing(s -> s.getId()))
                    .forEach(s -> sb.append("S").append(s.getId()).append(':').append(s.isActive()).append(';'));
            sb.append('\n');
            snapshot.getActiveRooms().stream()
                    .sorted(Comparator.comparing(r -> r.getId()))
                    .forEach(r -> sb.append("R").append(r.getId()).append(':')
                            .append(r.getRoomType()).append(':')
                            .append(r.getCapacity()).append(':')
                            .append(r.isActive()).append(';'));
            sb.append('\n');
            snapshot.getOrderedTeachingSlots().stream()
                    .sorted(Comparator.comparing(TimeSlot::getId))
                    .forEach(s -> sb.append("T").append(s.getId()).append(':')
                            .append(s.getWeekday()).append(':')
                            .append(s.getPeriodNumber()).append(':')
                            .append(s.getStartTime()).append('-').append(s.getEndTime()).append(':')
                            .append(s.isActive()).append(';'));
            sb.append('\n');
            snapshot.getQualifications().stream()
                    .sorted(Comparator
                            .comparing(FacultySubject::getFacultyId, Comparator.nullsLast(Long::compareTo))
                            .thenComparing(FacultySubject::getSubjectId, Comparator.nullsLast(Long::compareTo)))
                    .forEach(q -> sb.append("Q").append(q.getFacultyId()).append('-')
                            .append(q.getSubjectId()).append(';'));
            sb.append('\n');
            snapshot.getAvailability().stream()
                    .sorted(Comparator
                            .comparing(FacultyAvailability::getFacultyId, Comparator.nullsLast(Long::compareTo))
                            .thenComparing(FacultyAvailability::getTimeSlotId, Comparator.nullsLast(Long::compareTo)))
                    .forEach(a -> sb.append("A").append(a.getFacultyId()).append('-')
                            .append(a.getTimeSlotId()).append('=')
                            .append(a.isAvailable()).append(';'));
            sb.append('\n');
            snapshot.getActiveRequirements().stream()
                    .sorted(Comparator.comparing(TeachingRequirement::getId))
                    .forEach(r -> sb.append("REQ").append(r.getId()).append(':')
                            .append(r.getBatchId()).append(':')
                            .append(r.getSubjectId()).append(':')
                            .append(r.getAssignedFacultyId()).append(':')
                            .append(r.getSessionsPerWeek()).append('x')
                            .append(r.getPeriodsPerSession()).append(':')
                            .append(r.getRequiredRoomType()).append(':')
                            .append(r.getPriority()).append(':')
                            .append(r.isActive()).append(';'));
            md.update(sb.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(md.digest());
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to fingerprint scheduling snapshot.", ex);
        }
    }
}
