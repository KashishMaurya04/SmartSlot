package com.smartslot.service.report;

import com.smartslot.app.AcademicServices;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.Batch;
import com.smartslot.model.Department;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyLeave;
import com.smartslot.model.Room;
import com.smartslot.model.SolverRun;
import com.smartslot.model.Subject;
import com.smartslot.model.Substitution;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.TimetableEntry;
import com.smartslot.model.enums.TimetableStatus;
import com.smartslot.scheduler.input.SchedulingInputPreparer;
import com.smartslot.scheduler.model.ConstraintViolation;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.repair.ConflictDiagnoser;
import com.smartslot.scheduler.repair.ConflictDiagnosis;
import com.smartslot.scheduler.repair.ScheduleRebuild;
import com.smartslot.scheduler.scoring.QualityScorer;
import com.smartslot.scheduler.validation.IndependentScheduleValidator;
import com.smartslot.service.TimetableSchedulingService;
import com.smartslot.service.TimetableSchedulingService.SavedTimetableDetail;
import com.smartslot.service.TimetableSchedulingService.SavedTimetableSummary;
import com.smartslot.service.support.SessionGuard;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Read-only reporting orchestration. Never mutates academic records.
 */
public final class ReportingService {

    private static final DateTimeFormatter DISPLAY_TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AcademicServices academicServices;
    private final TimetableSchedulingService schedulingService;

    public ReportingService(
            AcademicServices academicServices,
            TimetableSchedulingService schedulingService) {
        this.academicServices = Objects.requireNonNull(academicServices);
        this.schedulingService = Objects.requireNonNull(schedulingService);
    }

    public ReportDocument generate(ReportRequest request) {
        SessionGuard.requireAdministrator(academicServices.sessionManager());
        Objects.requireNonNull(request, "request");
        AcademicTerm term = requireTerm(request.academicTermId());
        LocalDateTime generatedAt = LocalDateTime.now();
        return switch (request.type()) {
            case TIMETABLE -> timetableReport(request, term, generatedAt);
            case FACULTY_WORKLOAD -> facultyWorkloadReport(request, term, generatedAt);
            case ROOM_UTILIZATION -> roomUtilizationReport(request, term, generatedAt);
            case ALGORITHM_PERFORMANCE -> algorithmReport(request, term, generatedAt);
            case CONFLICT_QUALITY -> conflictQualityReport(request, term, generatedAt);
            case LEAVE_SUBSTITUTION -> leaveSubstitutionReport(request, term, generatedAt);
        };
    }

    private ReportDocument timetableReport(ReportRequest request, AcademicTerm term, LocalDateTime at) {
        SavedTimetableDetail detail = requireTimetable(request);
        boolean draft = detail.summary().status() == TimetableStatus.DRAFT;
        List<String> meta = baseMeta(term, detail.summary());
        meta.add("View: " + request.timetableViewMode().label());
        request.optionalBatchId().ifPresent(id -> meta.add("Batch filter id=" + id));
        request.optionalFacultyId().ifPresent(id -> meta.add("Faculty filter id=" + id));
        request.optionalRoomId().ifPresent(id -> meta.add("Room filter id=" + id));

        Map<Long, Batch> batches = indexBatches();
        Map<Long, Faculty> faculty = indexFaculty();
        Map<Long, Subject> subjects = indexSubjects();
        Map<Long, Room> rooms = indexRooms();
        Map<Long, TimeSlot> slots = indexSlots();
        List<TimeSlot> allSlots = academicServices.timeSlots().listAllOrdered();

        List<String> headers = List.of(
                "Day", "Period", "Start", "End", "Subject", "Classification",
                "Faculty", "Batch", "Room", "Session group", "Marker");
        List<List<String>> rows = new ArrayList<>();

        List<TimetableEntry> filtered = detail.entries().stream()
                .filter(e -> request.optionalBatchId().map(id -> id.equals(e.getBatchId())).orElse(true))
                .filter(e -> request.optionalFacultyId().map(id -> id.equals(e.getFacultyId())).orElse(true))
                .filter(e -> request.optionalRoomId().map(id -> id.equals(e.getRoomId())).orElse(true))
                .sorted(entryOrder(slots))
                .toList();

        Integer lastDay = null;
        Integer lastPeriod = null;
        for (TimetableEntry e : filtered) {
            TimeSlot slot = slots.get(e.getTimeSlotId());
            if (slot == null) {
                continue;
            }
            if (lastDay != null && lastDay == slot.getWeekday() && lastPeriod != null
                    && slot.getPeriodNumber() > lastPeriod + 1) {
                insertLunchMarkers(rows, lastDay, lastPeriod, slot.getPeriodNumber(), allSlots);
            } else if (lastDay != null && lastDay == slot.getWeekday() && lastPeriod != null
                    && slot.getPeriodNumber() == lastPeriod + 1) {
                // check non-teaching between by clock gap
                TimeSlot prev = findSlot(allSlots, lastDay, lastPeriod);
                if (prev != null && !prev.getEndTime().equals(slot.getStartTime())) {
                    rows.add(List.of(
                            weekdayLabel(slot.getWeekday()),
                            String.valueOf(lastPeriod) + "→" + slot.getPeriodNumber(),
                            String.valueOf(prev.getEndTime()),
                            String.valueOf(slot.getStartTime()),
                            "", "", "", "", "", "", "LUNCH / BREAK GAP"));
                }
            }
            Subject subject = subjects.get(e.getSubjectId());
            Faculty fac = faculty.get(e.getFacultyId());
            Batch batch = batches.get(e.getBatchId());
            Room room = rooms.get(e.getRoomId());
            rows.add(List.of(
                    weekdayLabel(slot.getWeekday()),
                    String.valueOf(slot.getPeriodNumber()),
                    String.valueOf(slot.getStartTime()),
                    String.valueOf(slot.getEndTime()),
                    subject == null ? "" : nullToEmpty(subject.getCode()) + " " + nullToEmpty(subject.getName()),
                    subject == null || subject.getClassification() == null
                            ? ""
                            : subject.getClassification().name(),
                    fac == null ? "" : nullToEmpty(fac.getFacultyCode()) + " " + nullToEmpty(fac.getFullName()),
                    batch == null ? "" : nullToEmpty(batch.getCode()) + " " + nullToEmpty(batch.getName()),
                    room == null ? "" : nullToEmpty(room.getCode()) + " " + nullToEmpty(room.getName()),
                    nullToEmpty(e.getSessionGroupId()),
                    "TEACHING"));
            lastDay = slot.getWeekday();
            lastPeriod = slot.getPeriodNumber();
        }

        long teachingPeriods = rows.stream().filter(r -> "TEACHING".equals(r.get(10))).count();
        long markerRows = rows.size() - teachingPeriods;
        List<String> summary = List.of(
                "Teaching periods: " + teachingPeriods,
                "Total preview rows: " + rows.size()
                        + (markerRows > 0 ? " (includes " + markerRows + " lunch/break marker row(s))" : ""),
                "Draft status: " + (draft ? "DRAFT — not an approved operational timetable"
                        : String.valueOf(detail.summary().status())));
        if (rows.isEmpty()) {
            return ReportDocument.empty(
                    ReportType.TIMETABLE,
                    ReportType.TIMETABLE.displayName(),
                    termLabel(term),
                    meta,
                    "No timetable periods match the selected filters.",
                    at,
                    draft);
        }
        return new ReportDocument(
                ReportType.TIMETABLE,
                ReportType.TIMETABLE.displayName(),
                termLabel(term) + " · "
                        + com.smartslot.service.support.TimetableLabelFormatter.formatSummary(detail.summary()),
                meta,
                summary,
                headers,
                rows,
                at,
                draft,
                false,
                "");
    }

    private ReportDocument facultyWorkloadReport(ReportRequest request, AcademicTerm term, LocalDateTime at) {
        SavedTimetableDetail detail = requireTimetable(request);
        boolean draft = detail.summary().status() == TimetableStatus.DRAFT;
        Map<Long, String> deptNames = academicServices.departments().listAll().stream()
                .collect(Collectors.toMap(Department::getId, d -> nullToEmpty(d.getCode()) + " " + nullToEmpty(d.getName()), (a, b) -> a));
        List<Faculty> faculty = academicServices.faculty().listAll();
        if (request.optionalDepartmentId().isPresent()) {
            long deptId = request.optionalDepartmentId().get();
            faculty = faculty.stream().filter(f -> f.getDepartmentId() != null && f.getDepartmentId() == deptId).toList();
        }
        if (request.optionalFacultyId().isPresent()) {
            long fid = request.optionalFacultyId().get();
            faculty = faculty.stream().filter(f -> f.getId() != null && f.getId() == fid).toList();
        }
        List<FacultyWorkloadCalculator.WorkloadRow> calc =
                FacultyWorkloadCalculator.calculate(faculty, deptNames, detail.entries());
        List<String> headers = List.of(
                "Faculty code", "Faculty name", "Department", "Assigned periods",
                "Max weekly periods", "Remaining", "Utilization %", "Status");
        List<List<String>> rows = new ArrayList<>();
        for (FacultyWorkloadCalculator.WorkloadRow r : calc) {
            rows.add(List.of(
                    r.facultyCode(),
                    r.facultyName(),
                    r.departmentName(),
                    String.valueOf(r.assignedPeriods()),
                    r.maxWeeklyPeriods() == null ? "—" : String.valueOf(r.maxWeeklyPeriods()),
                    r.remainingCapacity() == null ? "—" : String.valueOf(r.remainingCapacity()),
                    r.utilizationPercent() == null ? "—" : pct(r.utilizationPercent()),
                    r.status()));
        }
        List<String> meta = baseMeta(term, detail.summary());
        meta.add("Assigned periods counted from timetable entry rows (teaching periods), not session groups.");
        int totalAssigned = calc.stream().mapToInt(FacultyWorkloadCalculator.WorkloadRow::assignedPeriods).sum();
        long overload = calc.stream().filter(r -> "OVER".equals(r.status())).count();
        List<String> summary = List.of(
                "Faculty count: " + rows.size(),
                "Total assigned periods: " + totalAssigned,
                "Overload count: " + overload);
        return new ReportDocument(
                ReportType.FACULTY_WORKLOAD,
                ReportType.FACULTY_WORKLOAD.displayName(),
                termLabel(term),
                meta,
                summary,
                headers,
                rows,
                at,
                draft,
                rows.isEmpty(),
                rows.isEmpty() ? "No faculty rows for the selected filters." : "");
    }

    private ReportDocument roomUtilizationReport(ReportRequest request, AcademicTerm term, LocalDateTime at) {
        SavedTimetableDetail detail = requireTimetable(request);
        boolean draft = detail.summary().status() == TimetableStatus.DRAFT;
        List<Room> rooms = academicServices.rooms().listAll();
        if (request.optionalRoomId().isPresent()) {
            long rid = request.optionalRoomId().get();
            rooms = rooms.stream().filter(r -> r.getId() != null && r.getId() == rid).toList();
        }
        List<TimeSlot> slots = academicServices.timeSlots().listAllOrdered();
        List<RoomUtilizationCalculator.UtilizationRow> calc =
                RoomUtilizationCalculator.calculate(rooms, detail.entries(), slots);
        int denom = RoomUtilizationCalculator.countEligibleTeachingSlots(slots);
        List<String> headers = List.of(
                "Room code", "Room name", "Type", "Capacity", "Occupied periods",
                "Eligible teaching slots", "Available", "Utilization %");
        List<List<String>> rows = new ArrayList<>();
        for (RoomUtilizationCalculator.UtilizationRow r : calc) {
            rows.add(List.of(
                    r.roomCode(),
                    r.roomName(),
                    r.roomType(),
                    String.valueOf(r.capacity()),
                    String.valueOf(r.occupiedPeriods()),
                    String.valueOf(r.eligibleTeachingSlots()),
                    String.valueOf(r.availablePeriods()),
                    pct(r.utilizationPercent())));
        }
        List<String> meta = baseMeta(term, detail.summary());
        meta.add("Utilization % = occupied teaching periods / eligible teaching slots × 100");
        meta.add("Eligible teaching slots (denominator) = " + denom + " (active is_teaching_slot=true; lunch excluded)");
        meta.add("Measures timetable-slot usage, not student occupancy.");
        int occupiedTotal = calc.stream().mapToInt(RoomUtilizationCalculator.UtilizationRow::occupiedPeriods).sum();
        List<String> summary = List.of(
                "Room count: " + rows.size(),
                "Eligible teaching slots: " + denom,
                "Occupied periods (sum across rooms): " + occupiedTotal);
        return new ReportDocument(
                ReportType.ROOM_UTILIZATION,
                ReportType.ROOM_UTILIZATION.displayName(),
                termLabel(term),
                meta,
                summary,
                headers,
                rows,
                at,
                draft,
                rows.isEmpty(),
                rows.isEmpty() ? "No rooms for the selected filters." : "");
    }

    private ReportDocument algorithmReport(ReportRequest request, AcademicTerm term, LocalDateTime at) {
        List<SolverRun> runs = schedulingService.listSolverRuns(term.getId());
        Map<Long, SavedTimetableSummary> byId = schedulingService.listSavedTimetables(term.getId()).stream()
                .collect(Collectors.toMap(SavedTimetableSummary::timetableId, s -> s, (a, b) -> a));
        if (request.optionalTimetableId().isPresent()) {
            long tid = request.optionalTimetableId().get();
            runs = runs.stream().filter(r -> r.getTimetableId() != null && r.getTimetableId() == tid).toList();
        }
        runs = new ArrayList<>(runs);
        runs.sort(Comparator.comparing(SolverRun::getId, Comparator.nullsLast(Long::compareTo)).reversed());
        List<String> headers = List.of(
                "Solver run ID", "Timetable", "Algorithm", "Status", "Duration ms",
                "Scheduled sessions", "Required sessions", "Hard conflicts", "Quality", "Finished at");
        List<List<String>> rows = new ArrayList<>();
        for (SolverRun r : runs) {
            SavedTimetableSummary tt = r.getTimetableId() == null ? null : byId.get(r.getTimetableId());
            String ttLabel = tt == null
                    ? (r.getTimetableId() == null ? "—" : "id=" + r.getTimetableId())
                    : com.smartslot.service.support.TimetableLabelFormatter.formatSummary(tt);
            rows.add(List.of(
                    String.valueOf(r.getId()),
                    ttLabel,
                    nullToEmpty(r.getAlgorithmName()),
                    r.getStatus() == null ? "" : r.getStatus().name(),
                    r.getDurationMs() == null ? "—" : String.valueOf(r.getDurationMs()),
                    r.getScheduledSessionCount() == null ? "—" : String.valueOf(r.getScheduledSessionCount()),
                    r.getRequiredSessionCount() == null ? "—" : String.valueOf(r.getRequiredSessionCount()),
                    r.getHardConflictCount() == null ? "—" : String.valueOf(r.getHardConflictCount()),
                    formatQuality(r.getQualityScore()),
                    formatTimestamp(r.getFinishedAt() == null ? r.getCreatedAt() : r.getFinishedAt())));
        }
        List<String> meta = List.of(
                termLabel(term),
                "Source: persisted solver_runs (historical). Not a live re-validation.",
                "Candidate/node/rollback metrics are not claimed unless persisted (they are not).");
        int scheduledSum = runs.stream()
                .mapToInt(r -> r.getScheduledSessionCount() == null ? 0 : r.getScheduledSessionCount())
                .sum();
        int hardSum = runs.stream()
                .mapToInt(r -> r.getHardConflictCount() == null ? 0 : r.getHardConflictCount())
                .sum();
        List<String> summary = List.of(
                "Historical solver runs: " + rows.size(),
                "Scheduled sessions (sum of stored counts): " + scheduledSum,
                "Stored hard conflicts (sum): " + hardSum,
                "These figures are historical solver metrics, not current Conflict and Quality validation.");
        return new ReportDocument(
                ReportType.ALGORITHM_PERFORMANCE,
                ReportType.ALGORITHM_PERFORMANCE.displayName(),
                termLabel(term),
                meta,
                summary,
                headers,
                rows,
                at,
                false,
                rows.isEmpty(),
                rows.isEmpty() ? "No solver runs recorded for this term." : "");
    }

    private ReportDocument conflictQualityReport(ReportRequest request, AcademicTerm term, LocalDateTime at) {
        SavedTimetableDetail detail = requireTimetable(request);
        boolean draft = detail.summary().status() == TimetableStatus.DRAFT;
        SchedulingProblem problem = SchedulingInputPreparer.fromSnapshot(detail.snapshot());
        Map<Long, TimeSlot> slots = new HashMap<>();
        for (TimeSlot s : detail.snapshot().getOrderedTeachingSlots()) {
            slots.put(s.getId(), s);
        }
        // Include any slots referenced by entries that might be non-teaching
        for (TimeSlot s : academicServices.timeSlots().listAllOrdered()) {
            slots.putIfAbsent(s.getId(), s);
        }
        List<ScheduledAssignment> assignments =
                TimetableEntryAssignmentMapper.toAssignments(detail.entries(), slots, problem);
        IndependentScheduleValidator.ValidationReport validation =
                IndependentScheduleValidator.validate(problem, assignments);
        SchedulingResult result = ScheduleRebuild.toResult(
                problem, assignments, SchedulingConfiguration.defaults(), "SAVED_TIMETABLE_VALIDATION", 0L);
        List<ConflictDiagnosis> diagnoses = ConflictDiagnoser.diagnose(result);
        var quality = QualityScorer.score(
                problem, assignments, SchedulingConfiguration.defaults().qualityWeights(), validation);

        // Unique hard-constraint ids for summary (validation rows are authoritative).
        java.util.LinkedHashSet<String> uniqueHard = new java.util.LinkedHashSet<>();
        for (ConstraintViolation v : validation.violations()) {
            uniqueHard.add((v.constraintId() == null ? "?" : v.constraintId().name())
                    + "|" + nullToEmpty(v.message())
                    + "|" + nullToEmpty(v.sessionGroupId()));
        }

        List<String> headers = List.of(
                "Kind", "Category", "Severity", "Constraint", "Explanation", "Evidence");
        List<List<String>> rows = new ArrayList<>();
        for (ConstraintViolation v : validation.violations()) {
            rows.add(List.of(
                    "HARD_VIOLATION",
                    "VALIDATION",
                    "ERROR",
                    v.constraintId() == null ? "" : v.constraintId().name(),
                    nullToEmpty(v.message()),
                    nullToEmpty(v.sessionGroupId())));
        }
        // HARD_VIOLATION diagnoses restate IndependentScheduleValidator rows — omit duplicates.
        for (ConflictDiagnosis d : diagnoses) {
            if (d.category() == ConflictDiagnosis.ConflictCategory.HARD_VIOLATION) {
                continue;
            }
            rows.add(List.of(
                    "DIAGNOSIS",
                    d.category() == null ? "" : d.category().name(),
                    d.severity() == null ? "" : d.severity().name(),
                    d.constraintId() == null ? "" : d.constraintId().name(),
                    nullToEmpty(d.summary()),
                    d.evidence() == null ? "" : String.join("; ", d.evidence())));
        }
        if (validation.missingOccurrences() > 0) {
            rows.add(List.of(
                    "UNSCHEDULED",
                    "DEMAND",
                    "WARNING",
                    "HC11_TEACHING_DEMAND",
                    "Missing session occurrences: " + validation.missingOccurrences(),
                    ""));
        }

        List<String> meta = baseMeta(term, detail.summary());
        meta.add("Analysis mode: current independent validation of the saved timetable"
                + " (not the historical solver_run metrics).");
        meta.add("Historical solver quality/conflict counts remain on the Algorithm Performance report.");
        List<String> summary = new ArrayList<>();
        summary.add("Current validation status: "
                + (validation.isCompleteAndValid() ? "complete-and-valid" : "incomplete-or-invalid"));
        summary.add("Unique hard violations: " + uniqueHard.size());
        summary.add("Missing occurrences: " + validation.missingOccurrences());
        summary.add("Quality score available: " + (quality.isNumeric() ? "yes (" + pct(quality.total()) + ")" : "no"));
        if (rows.isEmpty()) {
            rows.add(List.of(
                    "OK",
                    "NONE",
                    "INFO",
                    "",
                    "No hard conflicts detected by independent validation for this timetable.",
                    ""));
        }
        return new ReportDocument(
                ReportType.CONFLICT_QUALITY,
                ReportType.CONFLICT_QUALITY.displayName(),
                termLabel(term),
                meta,
                summary,
                headers,
                rows,
                at,
                draft,
                false,
                "");
    }

    private ReportDocument leaveSubstitutionReport(ReportRequest request, AcademicTerm term, LocalDateTime at) {
        List<FacultyLeave> leaves = academicServices.facultyLeaves().listAll();
        Map<Long, Faculty> faculty = indexFaculty();
        LocalDate from = request.leaveFrom();
        LocalDate to = request.leaveTo();
        if (request.optionalFacultyId().isPresent()) {
            long fid = request.optionalFacultyId().get();
            leaves = leaves.stream().filter(l -> l.getFacultyId() != null && l.getFacultyId() == fid).toList();
        }
        if (from != null || to != null) {
            leaves = leaves.stream().filter(l -> overlaps(l, from, to)).toList();
        }
        List<String> headers = List.of(
                "Faculty", "Leave start", "Leave end", "Leave type", "Leave status",
                "Substitution date", "Substitute faculty", "Substitution status");
        List<List<String>> rows = new ArrayList<>();
        int subCount = 0;
        for (FacultyLeave leave : leaves) {
            Faculty f = faculty.get(leave.getFacultyId());
            String facultyLabel = f == null
                    ? "id=" + leave.getFacultyId()
                    : nullToEmpty(f.getFacultyCode()) + " " + nullToEmpty(f.getFullName());
            List<Substitution> subs = academicServices.substitutions().listByLeaveId(leave.getId());
            if (subs.isEmpty()) {
                rows.add(List.of(
                        facultyLabel,
                        String.valueOf(leave.getStartDate()),
                        String.valueOf(leave.getEndDate()),
                        leave.getLeaveType() == null ? "" : leave.getLeaveType().name(),
                        leave.getStatus() == null ? "" : leave.getStatus().name(),
                        "—",
                        "—",
                        "—"));
            } else {
                for (Substitution s : subs) {
                    subCount++;
                    Faculty sub = faculty.get(s.getSubstituteFacultyId());
                    rows.add(List.of(
                            facultyLabel,
                            String.valueOf(leave.getStartDate()),
                            String.valueOf(leave.getEndDate()),
                            leave.getLeaveType() == null ? "" : leave.getLeaveType().name(),
                            leave.getStatus() == null ? "" : leave.getStatus().name(),
                            String.valueOf(s.getSubstitutionDate()),
                            sub == null ? "id=" + s.getSubstituteFacultyId()
                                    : nullToEmpty(sub.getFacultyCode()) + " " + nullToEmpty(sub.getFullName()),
                            s.getStatus() == null ? "" : s.getStatus().name()));
                }
            }
        }
        List<String> meta = List.of(
                termLabel(term) + " (leave filters are date/faculty scoped; leaves are global records)",
                "Operational substitution persistence is not claimed as certified by automated live integration tests.",
                "Demonstration fixtures are excluded from operational reporting.");
        String emptyMessage = subCount == 0 && leaves.isEmpty()
                ? "No leave records match the selected filters."
                : (subCount == 0
                        ? "No operational substitution records found."
                        : "");
        List<String> summary = List.of(
                "Leave count: " + leaves.size(),
                "Persisted substitution count: " + subCount,
                subCount == 0 ? "No operational substitution records found." : "Substitution rows present.");
        boolean empty = rows.isEmpty();
        if (!empty && subCount == 0) {
            // still show leave rows; emptyMessage used only when no rows
        }
        return new ReportDocument(
                ReportType.LEAVE_SUBSTITUTION,
                ReportType.LEAVE_SUBSTITUTION.displayName(),
                termLabel(term),
                meta,
                summary,
                headers,
                rows,
                at,
                false,
                empty,
                empty ? emptyMessage : "");
    }

    private SavedTimetableDetail requireTimetable(ReportRequest request) {
        Long id = request.timetableId();
        if (id == null || id <= 0) {
            throw new ValidationException("Select a saved timetable for this report.");
        }
        SavedTimetableDetail detail = schedulingService.loadSavedTimetable(id);
        if (detail.summary().academicTermId() != request.academicTermId()) {
            throw new ValidationException("Selected timetable does not belong to the chosen academic term.");
        }
        return detail;
    }

    private AcademicTerm requireTerm(long termId) {
        return academicServices.academicTerms().listAll().stream()
                .filter(t -> t.getId() != null && t.getId() == termId)
                .findFirst()
                .orElseThrow(() -> new ValidationException("Academic term was not found."));
    }

    private List<String> baseMeta(AcademicTerm term, SavedTimetableSummary summary) {
        List<String> meta = new ArrayList<>();
        meta.add(termLabel(term));
        meta.add("Timetable: " + com.smartslot.service.support.TimetableLabelFormatter.formatSummary(summary));
        if (summary.status() == TimetableStatus.DRAFT) {
            meta.add("DRAFT timetable — not an approved operational timetable.");
        }
        if (summary.qualityScore() != null) {
            meta.add("Stored quality score: " + formatQuality(summary.qualityScore()));
        }
        return meta;
    }

    private static String termLabel(AcademicTerm term) {
        return "Term: " + nullToEmpty(term.getAcademicYear()) + " / " + nullToEmpty(term.getTermName())
                + " (id=" + term.getId() + ")";
    }

    private Map<Long, Batch> indexBatches() {
        Map<Long, Batch> map = new HashMap<>();
        for (Batch b : academicServices.batches().listAll()) {
            map.put(b.getId(), b);
        }
        return map;
    }

    private Map<Long, Faculty> indexFaculty() {
        Map<Long, Faculty> map = new HashMap<>();
        for (Faculty f : academicServices.faculty().listAll()) {
            map.put(f.getId(), f);
        }
        return map;
    }

    private Map<Long, Subject> indexSubjects() {
        Map<Long, Subject> map = new HashMap<>();
        for (Subject s : academicServices.subjects().listAll()) {
            map.put(s.getId(), s);
        }
        return map;
    }

    private Map<Long, Room> indexRooms() {
        Map<Long, Room> map = new HashMap<>();
        for (Room r : academicServices.rooms().listAll()) {
            map.put(r.getId(), r);
        }
        return map;
    }

    private Map<Long, TimeSlot> indexSlots() {
        Map<Long, TimeSlot> map = new HashMap<>();
        for (TimeSlot s : academicServices.timeSlots().listAllOrdered()) {
            map.put(s.getId(), s);
        }
        return map;
    }

    private static Comparator<TimetableEntry> entryOrder(Map<Long, TimeSlot> slots) {
        return Comparator
                .comparingInt((TimetableEntry e) -> {
                    TimeSlot s = slots.get(e.getTimeSlotId());
                    return s == null ? 99 : s.getWeekday();
                })
                .thenComparingInt(e -> {
                    TimeSlot s = slots.get(e.getTimeSlotId());
                    return s == null ? 99 : s.getPeriodNumber();
                })
                .thenComparing(e -> e.getSessionGroupId() == null ? "" : e.getSessionGroupId())
                .thenComparingInt(TimetableEntry::getPeriodOffset);
    }

    private static void insertLunchMarkers(
            List<List<String>> rows, int day, int fromPeriod, int toPeriod, List<TimeSlot> allSlots) {
        for (int p = fromPeriod + 1; p < toPeriod; p++) {
            TimeSlot mid = findSlot(allSlots, day, p);
            if (mid != null && !mid.isTeachingSlot()) {
                rows.add(List.of(
                        weekdayLabel(day),
                        String.valueOf(p),
                        String.valueOf(mid.getStartTime()),
                        String.valueOf(mid.getEndTime()),
                        "", "", "", "", "", "", "LUNCH / NON-TEACHING"));
            }
        }
    }

    private static TimeSlot findSlot(List<TimeSlot> slots, int day, int period) {
        for (TimeSlot s : slots) {
            if (s.getWeekday() == day && s.getPeriodNumber() == period) {
                return s;
            }
        }
        return null;
    }

    private static boolean overlaps(FacultyLeave leave, LocalDate from, LocalDate to) {
        LocalDate start = leave.getStartDate();
        LocalDate end = leave.getEndDate();
        if (start == null || end == null) {
            return false;
        }
        if (from != null && end.isBefore(from)) {
            return false;
        }
        if (to != null && start.isAfter(to)) {
            return false;
        }
        return true;
    }

    private static String weekdayLabel(int weekday) {
        return switch (weekday) {
            case 1 -> "Mon";
            case 2 -> "Tue";
            case 3 -> "Wed";
            case 4 -> "Thu";
            case 5 -> "Fri";
            case 6 -> "Sat";
            case 7 -> "Sun";
            default -> "D" + weekday;
        };
    }

    private static String formatTimestamp(LocalDateTime value) {
        if (value == null) {
            return "—";
        }
        return value.withNano(0).format(DISPLAY_TS);
    }

    private static String formatQuality(BigDecimal q) {
        if (q == null) {
            return "—";
        }
        return q.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String pct(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
