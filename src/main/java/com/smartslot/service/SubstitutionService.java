package com.smartslot.service;

import com.smartslot.dao.AcademicTermDao;
import com.smartslot.dao.FacultyAvailabilityDao;
import com.smartslot.dao.FacultyDao;
import com.smartslot.dao.FacultyLeaveDao;
import com.smartslot.dao.FacultySubjectDao;
import com.smartslot.dao.SubstitutionDao;
import com.smartslot.dao.TimeSlotDao;
import com.smartslot.dao.TimetableDao;
import com.smartslot.dao.TimetableEntryDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyAvailability;
import com.smartslot.model.FacultyLeave;
import com.smartslot.model.FacultySubject;
import com.smartslot.model.Substitution;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.Timetable;
import com.smartslot.model.TimetableEntry;
import com.smartslot.model.enums.LeaveStatus;
import com.smartslot.model.enums.SubstitutionStatus;
import com.smartslot.model.enums.TimetableStatus;
import com.smartslot.service.leave.AffectedSession;
import com.smartslot.service.leave.LeaveImpactAnalyzer;
import com.smartslot.service.leave.LeaveImpactReport;
import com.smartslot.service.substitution.SubstituteCandidateFinder;
import com.smartslot.service.substitution.SubstituteSearchResult;
import com.smartslot.service.support.SessionGuard;
import com.smartslot.session.SessionManager;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/** Leave impact simulation and substitution lifecycle (Package 6B). */
public final class SubstitutionService {

    public enum TimetableSource {
        /** Published ACTIVE timetable — operational writes allowed when present. */
        OPERATIONAL_ACTIVE,
        /** Explicit draft timetable — analysis only. */
        SIMULATION_DRAFT
    }

    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;
    private final FacultyLeaveDao leaveDao;
    private final SubstitutionDao substitutionDao;
    private final TimetableDao timetableDao;
    private final TimetableEntryDao entryDao;
    private final FacultyDao facultyDao;
    private final FacultySubjectDao facultySubjectDao;
    private final FacultyAvailabilityDao availabilityDao;
    private final AcademicTermDao academicTermDao;
    private final TimeSlotDao timeSlotDao;

    public SubstitutionService(
            TransactionManager transactionManager,
            SessionManager sessionManager,
            FacultyLeaveDao leaveDao,
            SubstitutionDao substitutionDao,
            TimetableDao timetableDao,
            TimetableEntryDao entryDao,
            FacultyDao facultyDao,
            FacultySubjectDao facultySubjectDao,
            FacultyAvailabilityDao availabilityDao,
            AcademicTermDao academicTermDao,
            TimeSlotDao timeSlotDao) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.sessionManager = Objects.requireNonNull(sessionManager);
        this.leaveDao = Objects.requireNonNull(leaveDao);
        this.substitutionDao = Objects.requireNonNull(substitutionDao);
        this.timetableDao = Objects.requireNonNull(timetableDao);
        this.entryDao = Objects.requireNonNull(entryDao);
        this.facultyDao = Objects.requireNonNull(facultyDao);
        this.facultySubjectDao = Objects.requireNonNull(facultySubjectDao);
        this.availabilityDao = Objects.requireNonNull(availabilityDao);
        this.academicTermDao = Objects.requireNonNull(academicTermDao);
        this.timeSlotDao = Objects.requireNonNull(timeSlotDao);
    }

    public boolean isOperationalMode(long academicTermId) {
        SessionGuard.requireAdministrator(sessionManager);
        return transactionManager.executeInTransaction(
                (com.smartslot.db.TransactionCallback<Boolean>)
                        c -> timetableDao.findActiveByTermId(c, academicTermId).isPresent());
    }

    public List<Timetable> listTimetablesForTerm(long academicTermId) {
        SessionGuard.requireAdministrator(sessionManager);
        return transactionManager.executeInTransaction(
                (com.smartslot.db.TransactionCallback<java.util.List<Timetable>>)
                        c -> timetableDao.findByTermId(c, academicTermId));
    }

    public LeaveImpactReport analyzeLeaveImpact(
            long leaveId, LocalDate analysisDate, long academicTermId, TimetableSource source, Long draftTimetableId) {
        SessionGuard.requireAdministrator(sessionManager);
        Objects.requireNonNull(analysisDate, "analysisDate");
        return transactionManager.executeInTransaction(c -> {
            FacultyLeave leave = leaveDao.findById(c, leaveId)
                    .orElseThrow(() -> new ValidationException("Leave not found."));
            LoadedTimetable loaded = loadTimetable(c, academicTermId, source, draftTimetableId);
            return LeaveImpactAnalyzer.analyzeForDate(leave, loaded.entries(), loaded.slotsById(), analysisDate);
        });
    }

    public LeaveImpactReport analyzeLeaveImpactRange(
            long leaveId,
            LocalDate from,
            LocalDate to,
            long academicTermId,
            TimetableSource source,
            Long draftTimetableId) {
        SessionGuard.requireAdministrator(sessionManager);
        return transactionManager.executeInTransaction(c -> {
            FacultyLeave leave = leaveDao.findById(c, leaveId)
                    .orElseThrow(() -> new ValidationException("Leave not found."));
            LoadedTimetable loaded = loadTimetable(c, academicTermId, source, draftTimetableId);
            return LeaveImpactAnalyzer.analyzeRange(leave, loaded.entries(), loaded.slotsById(), from, to);
        });
    }

    public SubstituteSearchResult findSubstitutes(
            long leaveId,
            LocalDate date,
            String sessionGroupId,
            long academicTermId,
            TimetableSource source,
            Long draftTimetableId) {
        SessionGuard.requireAdministrator(sessionManager);
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(sessionGroupId, "sessionGroupId");
        return transactionManager.executeInTransaction(c -> {
            FacultyLeave leave = leaveDao.findById(c, leaveId)
                    .orElseThrow(() -> new ValidationException("Leave not found."));
            LoadedTimetable loaded = loadTimetable(c, academicTermId, source, draftTimetableId);
            LeaveImpactReport impact =
                    LeaveImpactAnalyzer.analyzeForDate(leave, loaded.entries(), loaded.slotsById(), date);
            AffectedSession session = impact.affectedSessions().stream()
                    .filter(s -> sessionGroupId.equals(s.sessionGroupId()))
                    .findFirst()
                    .orElseThrow(() -> new ValidationException("No affected session for that group on the date."));
            return runFinder(c, leave, loaded, session);
        });
    }

    public List<Long> suggest(
            long leaveId,
            LocalDate date,
            String sessionGroupId,
            long substituteFacultyId,
            long academicTermId) {
        SessionGuard.requireAdministrator(sessionManager);
        return transactionManager.executeInTransaction(c -> {
            requireOperationalWritable(c, academicTermId);
            FacultyLeave leave = leaveDao.findById(c, leaveId)
                    .orElseThrow(() -> new ValidationException("Leave not found."));
            requireApprovedLeave(leave);
            validateDateInTerm(c, academicTermId, date);

            LoadedTimetable loaded = loadOperational(c, academicTermId);
            LeaveImpactReport impact =
                    LeaveImpactAnalyzer.analyzeForDate(leave, loaded.entries(), loaded.slotsById(), date);
            AffectedSession session = impact.affectedSessions().stream()
                    .filter(s -> sessionGroupId.equals(s.sessionGroupId()))
                    .findFirst()
                    .orElseThrow(() -> new ValidationException("No affected session for that group on the date."));

            SubstituteSearchResult search = runFinder(c, leave, loaded, session);
            boolean eligible = search.eligible().stream()
                    .anyMatch(e -> e.facultyId() == substituteFacultyId);
            if (!eligible) {
                throw new ValidationException("Substitute is not eligible for the full session group.");
            }

            java.util.ArrayList<Long> ids = new java.util.ArrayList<>();
            for (TimetableEntry entry : session.entries()) {
                Substitution sub = new Substitution();
                sub.setTimetableEntryId(entry.getId());
                sub.setTimeSlotId(entry.getTimeSlotId());
                sub.setFacultyLeaveId(leaveId);
                sub.setSubstituteFacultyId(substituteFacultyId);
                sub.setSubstitutionDate(date);
                sub.setStatus(SubstitutionStatus.SUGGESTED);
                ids.add(substitutionDao.insert(c, sub));
            }
            return List.copyOf(ids);
        });
    }

    public void accept(long substitutionId) {
        SessionGuard.requireAdministrator(sessionManager);
        transactionManager.executeInTransaction(c -> {
            Substitution anchor = substitutionDao.findById(c, substitutionId)
                    .orElseThrow(() -> new ValidationException("Substitution not found."));
            if (anchor.getStatus() != SubstitutionStatus.SUGGESTED) {
                throw new ValidationException("Only SUGGESTED substitutions can be accepted.");
            }
            if (anchor.getFacultyLeaveId() == null) {
                throw new ValidationException("Substitution is not linked to a leave.");
            }
            FacultyLeave leave = leaveDao.findById(c, anchor.getFacultyLeaveId())
                    .orElseThrow(() -> new ValidationException("Linked leave not found."));
            requireApprovedLeave(leave);

            TimetableEntry anchorEntry = entryById(c, anchor.getTimetableEntryId());
            long termId = anchorEntry.getAcademicTermId();
            requireOperationalWritable(c, termId);
            validateDateInTerm(c, termId, anchor.getSubstitutionDate());

            LoadedTimetable loaded = loadOperational(c, termId);
            String groupId = anchorEntry.getSessionGroupId();
            SubstituteSearchResult search = findSubstitutesInTx(
                    c, leave, loaded, anchor.getSubstitutionDate(), groupId);
            long subFacultyId = anchor.getSubstituteFacultyId();
            boolean stillEligible = search.eligible().stream().anyMatch(e -> e.facultyId() == subFacultyId);
            if (!stillEligible) {
                throw new ValidationException("Substitute no longer eligible — cannot accept.");
            }

            List<Substitution> groupRows = substitutionDao.findByLeaveId(c, leave.getId()).stream()
                    .filter(s -> s.getSubstitutionDate().equals(anchor.getSubstitutionDate()))
                    .filter(s -> s.getStatus() == SubstitutionStatus.SUGGESTED)
                    .filter(s -> s.getSubstituteFacultyId().equals(subFacultyId))
                    .filter(s -> matchesSessionGroup(c, s, groupId))
                    .toList();
            for (Substitution row : groupRows) {
                row.setStatus(SubstitutionStatus.ACCEPTED);
                substitutionDao.update(c, row);
            }
            return null;
        });
    }

    public void reject(long substitutionId) {
        transition(substitutionId, SubstitutionStatus.SUGGESTED, SubstitutionStatus.REJECTED);
    }

    public void cancel(long substitutionId) {
        SessionGuard.requireAdministrator(sessionManager);
        transactionManager.executeInTransaction(c -> {
            Substitution row = substitutionDao.findById(c, substitutionId)
                    .orElseThrow(() -> new ValidationException("Substitution not found."));
            if (row.getStatus() != SubstitutionStatus.SUGGESTED
                    && row.getStatus() != SubstitutionStatus.ACCEPTED) {
                throw new ValidationException("Only SUGGESTED or ACCEPTED substitutions can be cancelled.");
            }
            TimetableEntry entry = entryById(c, row.getTimetableEntryId());
            requireOperationalWritable(c, entry.getAcademicTermId());
            row.setStatus(SubstitutionStatus.CANCELLED);
            substitutionDao.update(c, row);
            return null;
        });
    }

    public List<Substitution> listByDate(LocalDate date) {
        SessionGuard.requireAdministrator(sessionManager);
        return transactionManager.executeInTransaction(
                (com.smartslot.db.TransactionCallback<java.util.List<Substitution>>)
                        c -> substitutionDao.findByDate(c, date));
    }

    /** Read-only listing of substitutions linked to a leave (no writes). */
    public List<Substitution> listByLeaveId(long facultyLeaveId) {
        SessionGuard.requireAdministrator(sessionManager);
        return transactionManager.executeInTransaction(
                (com.smartslot.db.TransactionCallback<java.util.List<Substitution>>)
                        c -> substitutionDao.findByLeaveId(c, facultyLeaveId));
    }

    public static String formatImpactSummary(LeaveImpactReport report) {
        if (report.affectedSessions().isEmpty()) {
            return "No timetable sessions affected in the selected scope.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(report.affectedSessions().size())
                .append(" session group(s), ")
                .append(report.totalAffectedPeriods())
                .append(" period(s) total.\n");
        for (AffectedSession s : report.affectedSessions()) {
            sb.append("  • ")
                    .append(s.calendarDate())
                    .append(" group ")
                    .append(s.sessionGroupId())
                    .append(" (")
                    .append(s.entries().size())
                    .append(" period")
                    .append(s.entries().size() == 1 ? "" : "s")
                    .append(")\n");
        }
        sb.append(
                "Partial-day labs: prefer one substitute for the full contiguous affected block; do not split across unrelated faculty.");
        return sb.toString();
    }

    private void transition(long id, SubstitutionStatus from, SubstitutionStatus to) {
        SessionGuard.requireAdministrator(sessionManager);
        transactionManager.executeInTransaction(c -> {
            Substitution row = substitutionDao.findById(c, id)
                    .orElseThrow(() -> new ValidationException("Substitution not found."));
            if (row.getStatus() != from) {
                throw new ValidationException("Substitution must be " + from + " to become " + to + ".");
            }
            TimetableEntry entry = entryById(c, row.getTimetableEntryId());
            requireOperationalWritable(c, entry.getAcademicTermId());
            row.setStatus(to);
            substitutionDao.update(c, row);
            return null;
        });
    }

    private SubstituteSearchResult findSubstitutesInTx(
            java.sql.Connection c,
            FacultyLeave leave,
            LoadedTimetable loaded,
            LocalDate date,
            String sessionGroupId) {
        LeaveImpactReport impact =
                LeaveImpactAnalyzer.analyzeForDate(leave, loaded.entries(), loaded.slotsById(), date);
        AffectedSession session = impact.affectedSessions().stream()
                .filter(s -> sessionGroupId.equals(s.sessionGroupId()))
                .findFirst()
                .orElseThrow(() -> new ValidationException("No affected session for that group on the date."));
        return runFinder(c, leave, loaded, session);
    }

    private SubstituteSearchResult runFinder(
            java.sql.Connection c, FacultyLeave leave, LoadedTimetable loaded, AffectedSession session) {
        Faculty absent = facultyDao.findById(c, leave.getFacultyId())
                .orElseThrow(() -> new ValidationException("Absent faculty not found."));
        List<Faculty> candidates = facultyDao.findActive(c);
        List<FacultySubject> qualifications = facultySubjectDao.findAll(c);
        List<FacultyAvailability> availability =
                availabilityDao.findByTermId(c, loaded.timetable().getAcademicTermId());
        List<Substitution> effective = substitutionDao.findEffectiveByDate(c, session.calendarDate());
        List<FacultyLeave> approvedLeaves = leaveDao.findAll(c).stream()
                .filter(l -> l.getStatus() == LeaveStatus.APPROVED)
                .collect(Collectors.toList());

        return SubstituteCandidateFinder.find(new SubstituteCandidateFinder.FinderInput(
                session,
                leave.getFacultyId(),
                absent.getDepartmentId(),
                candidates,
                qualifications,
                availability,
                loaded.entries(),
                effective,
                approvedLeaves,
                loaded.slotsById()));
    }

    private void requireOperationalWritable(java.sql.Connection c, long academicTermId) {
        if (timetableDao.findActiveByTermId(c, academicTermId).isEmpty()) {
            throw new ValidationException(
                    "Operational substitution changes require an ACTIVE timetable for the term. "
                            + "Use simulation mode to analyze without saving.");
        }
    }

    private void requireApprovedLeave(FacultyLeave leave) {
        if (leave.getStatus() != LeaveStatus.APPROVED) {
            throw new ValidationException("Substitutions require an APPROVED leave.");
        }
    }

    private void validateDateInTerm(java.sql.Connection c, long academicTermId, LocalDate date) {
        AcademicTerm term = academicTermDao.findById(c, academicTermId)
                .orElseThrow(() -> new ValidationException("Academic term not found."));
        if (term.getStartDate() == null || term.getEndDate() == null) {
            throw new ValidationException("Academic term dates are not configured.");
        }
        if (date.isBefore(term.getStartDate()) || date.isAfter(term.getEndDate())) {
            throw new ValidationException("Date must fall within the academic term.");
        }
    }

    private LoadedTimetable loadOperational(java.sql.Connection c, long academicTermId) {
        return loadTimetable(c, academicTermId, TimetableSource.OPERATIONAL_ACTIVE, null);
    }

    private LoadedTimetable loadTimetable(
            java.sql.Connection c, long academicTermId, TimetableSource source, Long draftTimetableId) {
        Timetable timetable;
        if (source == TimetableSource.SIMULATION_DRAFT) {
            if (draftTimetableId == null) {
                throw new ValidationException("Draft timetable id is required for simulation.");
            }
            timetable = timetableDao.findById(c, draftTimetableId)
                    .orElseThrow(() -> new ValidationException("Timetable not found."));
            if (timetable.getAcademicTermId() != academicTermId) {
                throw new ValidationException("Timetable does not belong to the selected term.");
            }
            if (timetable.getStatus() != TimetableStatus.DRAFT
                    && timetable.getStatus() != TimetableStatus.ARCHIVED) {
                throw new ValidationException("Simulation draft must be a DRAFT or ARCHIVED timetable.");
            }
        } else {
            Optional<Timetable> active = timetableDao.findActiveByTermId(c, academicTermId);
            if (active.isPresent()) {
                timetable = active.get();
            } else if (draftTimetableId != null) {
                timetable = timetableDao.findById(c, draftTimetableId)
                        .orElseThrow(() -> new ValidationException("Timetable not found."));
                if (timetable.getAcademicTermId() != academicTermId) {
                    throw new ValidationException("Timetable does not belong to the selected term.");
                }
            } else {
                throw new ValidationException(
                        "No ACTIVE timetable for the term. Select a draft timetable for simulation.");
            }
        }
        List<TimetableEntry> entries = entryDao.findByTimetableId(c, timetable.getId());
        Map<Long, TimeSlot> slotsById = new HashMap<>();
        for (TimeSlot slot : timeSlotDao.findAllOrdered(c)) {
            slotsById.put(slot.getId(), slot);
        }
        return new LoadedTimetable(timetable, entries, slotsById);
    }

    private TimetableEntry entryById(java.sql.Connection c, long entryId) {
        return entryDao.findById(c, entryId)
                .orElseThrow(() -> new ValidationException("Timetable entry not found."));
    }

    private boolean matchesSessionGroup(java.sql.Connection c, Substitution sub, String sessionGroupId) {
        TimetableEntry entry = entryById(c, sub.getTimetableEntryId());
        return sessionGroupId != null && sessionGroupId.equals(entry.getSessionGroupId());
    }

    private record LoadedTimetable(Timetable timetable, List<TimetableEntry> entries, Map<Long, TimeSlot> slotsById) {}
}