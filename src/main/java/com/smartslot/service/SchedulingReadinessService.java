package com.smartslot.service;

import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcBatchDao;
import com.smartslot.dao.jdbc.JdbcFacultyAvailabilityDao;
import com.smartslot.dao.jdbc.JdbcFacultyDao;
import com.smartslot.dao.jdbc.JdbcFacultySubjectDao;
import com.smartslot.dao.jdbc.JdbcRoomDao;
import com.smartslot.dao.jdbc.JdbcSubjectDao;
import com.smartslot.dao.jdbc.JdbcTeachingRequirementDao;
import com.smartslot.dao.jdbc.JdbcTimeSlotDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.dto.ReadinessIssue;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.Batch;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyAvailability;
import com.smartslot.model.FacultySubject;
import com.smartslot.model.Room;
import com.smartslot.model.Subject;
import com.smartslot.model.TeachingRequirement;
import com.smartslot.model.TimeSlot;
import com.smartslot.service.support.TermEditPolicy;
import com.smartslot.service.support.TimeSlotOverlap;
import com.smartslot.util.AppClock;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Lightweight explainable readiness checks. Passing does not prove a feasible timetable.
 */
public final class SchedulingReadinessService {

    private final TransactionManager transactionManager;
    private final JdbcAcademicTermDao academicTermDao;
    private final JdbcTeachingRequirementDao requirementDao;
    private final JdbcBatchDao batchDao;
    private final JdbcSubjectDao subjectDao;
    private final JdbcFacultyDao facultyDao;
    private final JdbcFacultySubjectDao facultySubjectDao;
    private final JdbcRoomDao roomDao;
    private final JdbcTimeSlotDao timeSlotDao;
    private final JdbcFacultyAvailabilityDao availabilityDao;
    private final AppClock clock;

    public SchedulingReadinessService(
            TransactionManager transactionManager,
            JdbcAcademicTermDao academicTermDao,
            JdbcTeachingRequirementDao requirementDao,
            JdbcBatchDao batchDao,
            JdbcSubjectDao subjectDao,
            JdbcFacultyDao facultyDao,
            JdbcFacultySubjectDao facultySubjectDao,
            JdbcRoomDao roomDao,
            JdbcTimeSlotDao timeSlotDao,
            JdbcFacultyAvailabilityDao availabilityDao,
            AppClock clock) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.academicTermDao = Objects.requireNonNull(academicTermDao);
        this.requirementDao = Objects.requireNonNull(requirementDao);
        this.batchDao = Objects.requireNonNull(batchDao);
        this.subjectDao = Objects.requireNonNull(subjectDao);
        this.facultyDao = Objects.requireNonNull(facultyDao);
        this.facultySubjectDao = Objects.requireNonNull(facultySubjectDao);
        this.roomDao = Objects.requireNonNull(roomDao);
        this.timeSlotDao = Objects.requireNonNull(timeSlotDao);
        this.availabilityDao = Objects.requireNonNull(availabilityDao);
        this.clock = Objects.requireNonNull(clock);
    }

    public List<ReadinessIssue> analyzeTerm(long termId) {
        return transactionManager.executeInTransaction(c -> {
            List<ReadinessIssue> issues = new ArrayList<>();
            AcademicTerm term = academicTermDao.findById(c, termId).orElse(null);
            if (term == null) {
                issues.add(new ReadinessIssue(
                        ReadinessIssue.Severity.BLOCKING, "TERM_MISSING", "Academic term was not found."));
                return issues;
            }
            if (TermEditPolicy.isClosed(term)) {
                issues.add(new ReadinessIssue(
                        ReadinessIssue.Severity.BLOCKING,
                        "TERM_CLOSED",
                        "CLOSED terms are not eligible for scheduling configuration."));
            }
            if (TermEditPolicy.isCalendarEnded(term, clock)) {
                issues.add(new ReadinessIssue(
                        ReadinessIssue.Severity.WARNING,
                        "TERM_ENDED",
                        "Selected term calendar end date has passed. Treat simulations as planning context only."));
            }

            List<TimeSlot> teachingSlots = timeSlotDao.findActiveTeachingSlots(c);
            List<TeachingRequirement> requirements = requirementDao.findActiveByTerm(c, termId);
            int teachingCapacity = teachingSlots.size();

            Map<Long, Integer> batchDemand = requirements.stream()
                    .collect(Collectors.groupingBy(
                            TeachingRequirement::getBatchId,
                            Collectors.summingInt(TeachingRequirement::weeklyOccupiedPeriods)));

            for (Map.Entry<Long, Integer> entry : batchDemand.entrySet()) {
                if (entry.getValue() > teachingCapacity) {
                    Batch batch = batchDao.findById(c, entry.getKey()).orElse(null);
                    String code = batch == null ? String.valueOf(entry.getKey()) : batch.getCode();
                    issues.add(new ReadinessIssue(
                            ReadinessIssue.Severity.WARNING,
                            "BATCH_DEMAND",
                            "Batch " + code + " weekly demand (" + entry.getValue()
                                    + ") exceeds available teaching slots (" + teachingCapacity + ")."));
                }
            }

            for (TeachingRequirement requirement : requirements) {
                analyzeRequirement(c, termId, requirement, teachingSlots, issues);
            }
            return issues;
        });
    }

    private void analyzeRequirement(
            java.sql.Connection c,
            long termId,
            TeachingRequirement requirement,
            List<TimeSlot> teachingSlots,
            List<ReadinessIssue> issues) {
        Batch batch = batchDao.findById(c, requirement.getBatchId()).orElse(null);
        Subject subject = subjectDao.findById(c, requirement.getSubjectId()).orElse(null);
        String label = (batch == null ? "?" : batch.getCode()) + "/"
                + (subject == null ? "?" : subject.getCode());

        List<FacultySubject> quals = facultySubjectDao.findBySubjectId(c, requirement.getSubjectId());
        List<Faculty> qualifiedActive = quals.stream()
                .map(q -> facultyDao.findById(c, q.getFacultyId()).orElse(null))
                .filter(Objects::nonNull)
                .filter(Faculty::isActive)
                .toList();
        if (qualifiedActive.isEmpty()) {
            issues.add(new ReadinessIssue(
                    ReadinessIssue.Severity.WARNING,
                    "NO_QUALIFIED_FACULTY",
                    label + ": no active qualified faculty."));
        }

        if (requirement.getAssignedFacultyId() != null) {
            Faculty assigned = facultyDao.findById(c, requirement.getAssignedFacultyId()).orElse(null);
            if (assigned == null || !assigned.isActive()) {
                issues.add(new ReadinessIssue(
                        ReadinessIssue.Severity.BLOCKING,
                        "ASSIGNED_FACULTY_INVALID",
                        label + ": assigned faculty is missing or inactive."));
            } else {
                boolean ok = quals.stream().anyMatch(q -> Objects.equals(q.getFacultyId(), assigned.getId()));
                if (!ok) {
                    issues.add(new ReadinessIssue(
                            ReadinessIssue.Severity.BLOCKING,
                            "ASSIGNED_NOT_QUALIFIED",
                            label + ": assigned faculty is not qualified for the subject."));
                }
                List<FacultyAvailability> avail = availabilityDao.findAvailableByTermAndFaculty(
                        c, termId, assigned.getId());
                if (avail.isEmpty()) {
                    issues.add(new ReadinessIssue(
                            ReadinessIssue.Severity.WARNING,
                            "AVAILABILITY_MISSING",
                            label + ": assigned faculty has no explicit available slots"
                                    + " (missing availability means unavailable)."));
                } else if (avail.size() < requirement.weeklyOccupiedPeriods()) {
                    issues.add(new ReadinessIssue(
                            ReadinessIssue.Severity.WARNING,
                            "AVAILABILITY_SHORT",
                            label + ": assigned faculty available slots (" + avail.size()
                                    + ") are fewer than weekly periods ("
                                    + requirement.weeklyOccupiedPeriods() + ")."));
                }
                if (assigned.getMaxWeeklyPeriods() != null) {
                    int assignedLoad = requirementDao.findAssignedByTerm(c, termId).stream()
                            .filter(r -> Objects.equals(r.getAssignedFacultyId(), assigned.getId()) && r.isActive())
                            .mapToInt(TeachingRequirement::weeklyOccupiedPeriods)
                            .sum();
                    if (assignedLoad > assigned.getMaxWeeklyPeriods()) {
                        issues.add(new ReadinessIssue(
                                ReadinessIssue.Severity.WARNING,
                                "WORKLOAD",
                                label + ": mandatory faculty weekly load (" + assignedLoad
                                        + ") exceeds max (" + assigned.getMaxWeeklyPeriods() + ")."));
                    }
                }
            }
        }

        if (batch != null) {
            List<Room> rooms = roomDao.findActiveWithMinCapacity(
                    c, requirement.getRequiredRoomType(), batch.getStudentStrength());
            if (rooms.isEmpty()) {
                issues.add(new ReadinessIssue(
                        ReadinessIssue.Severity.WARNING,
                        "ROOM_CAPACITY",
                        label + ": no active " + requirement.getRequiredRoomType()
                                + " room fits batch strength " + batch.getStudentStrength() + "."));
            }
        }

        int periods = requirement.getPeriodsPerSession();
        if (periods > 1 && !hasContiguousSequence(teachingSlots, periods)) {
            issues.add(new ReadinessIssue(
                    ReadinessIssue.Severity.WARNING,
                    "CONTIGUOUS_SLOTS",
                    label + ": no contiguous teaching-slot sequence of length " + periods + "."));
        }
    }

    private static boolean hasContiguousSequence(List<TimeSlot> teachingSlots, int length) {
        Map<Integer, List<TimeSlot>> byDay = teachingSlots.stream()
                .collect(Collectors.groupingBy(TimeSlot::getWeekday));
        for (List<TimeSlot> daySlots : byDay.values()) {
            List<TimeSlot> ordered = daySlots.stream()
                    .sorted(Comparator.comparingInt(TimeSlot::getPeriodNumber))
                    .toList();
            for (int i = 0; i <= ordered.size() - length; i++) {
                boolean ok = true;
                for (int j = 0; j < length - 1; j++) {
                    if (!TimeSlotOverlap.areAdjacentTeaching(ordered.get(i + j), ordered.get(i + j + 1))) {
                        ok = false;
                        break;
                    }
                }
                if (ok) {
                    return true;
                }
            }
        }
        return false;
    }
}
