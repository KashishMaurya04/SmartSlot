package com.smartslot.service.report;

import com.smartslot.model.Batch;
import com.smartslot.model.Faculty;
import com.smartslot.model.Room;
import com.smartslot.model.Subject;
import com.smartslot.model.TeachingRequirement;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.TimetableEntry;
import com.smartslot.model.enums.RoomType;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SessionOccurrence;
import com.smartslot.scheduler.validation.IndependentScheduleValidator;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimetableEntryAssignmentMapperTest {

    @Test
    void groupsMultiPeriodClassroomSessions() {
        TimeSlot s1 = slot(1L, 1);
        TimeSlot s2 = slot(2L, 2);
        TimetableEntry e1 = entry("R10-O1", 10L, 5L, 1L, 0, 100L);
        TimetableEntry e2 = entry("R10-O1", 10L, 5L, 2L, 1, 100L);
        TeachingRequirement req = requirement(10L, RoomType.CLASSROOM, 2);
        List<ScheduledAssignment> assignments = TimetableEntryAssignmentMapper.toAssignments(
                List.of(e1, e2), Map.of(1L, s1, 2L, s2), Map.of(10L, req));
        assertEquals(1, assignments.size());
        assertEquals(2, assignments.getFirst().occupiedPeriods());
        assertEquals(10L, assignments.getFirst().occurrence().requirementId());
        assertEquals(RoomType.CLASSROOM, assignments.getFirst().occurrence().requiredRoomType());
    }

    @Test
    void reconstructsLaboratoryRequirementForMultiPeriodSession() {
        TimeSlot s1 = slot(1L, 1);
        TimeSlot s2 = slot(2L, 2);
        TimetableEntry e1 = entry("R22-O1", 22L, 5L, 1L, 0, 200L);
        TimetableEntry e2 = entry("R22-O1", 22L, 5L, 2L, 1, 200L);
        TeachingRequirement req = requirement(22L, RoomType.LABORATORY, 2);
        List<ScheduledAssignment> assignments = TimetableEntryAssignmentMapper.toAssignments(
                List.of(e1, e2), Map.of(1L, s1, 2L, s2), Map.of(22L, req));
        assertEquals(RoomType.LABORATORY, assignments.getFirst().occurrence().requiredRoomType());
        assertEquals(2, assignments.getFirst().occurrence().periodsPerSession());
    }

    @Test
    void usesSchedulingProblemOccurrenceRoomType() {
        TimeSlot s1 = slot(1L, 1);
        SessionOccurrence occ = new SessionOccurrence(30L, 1, 1, 1L, 1L, 5L, RoomType.LABORATORY, 1);
        SchedulingProblem problem = problem(List.of(occ), List.of(s1));
        TimetableEntry e1 = entry("R30-O1", 30L, 5L, 1L, 0, 200L);
        List<ScheduledAssignment> assignments = TimetableEntryAssignmentMapper.toAssignments(
                List.of(e1), Map.of(1L, s1), problem);
        assertEquals(RoomType.LABORATORY, assignments.getFirst().occurrence().requiredRoomType());
    }

    @Test
    void buggyClassroomHardcodeProducesHc07WhileFixedReconstructionDoesNot() {
        TimeSlot s1 = slot(1L, 1);
        SessionOccurrence labOcc = new SessionOccurrence(88L, 1, 1, 1L, 1L, 5L, RoomType.LABORATORY, 1);
        SchedulingProblem problem = problem(List.of(labOcc), List.of(s1));

        SessionOccurrence wrong = new SessionOccurrence(88L, 1, 1, 1L, 1L, 5L, RoomType.CLASSROOM, 1);
        ScheduledAssignment buggy = new ScheduledAssignment(wrong, 5L, 200L, List.of(s1), "R88-O1");
        assertTrue(IndependentScheduleValidator.validate(problem, List.of(buggy)).violations().stream()
                .anyMatch(v -> v.constraintId().name().contains("HC07")));

        TimetableEntry entry = entry("R88-O1", 88L, 5L, 1L, 0, 200L);
        List<ScheduledAssignment> fixed = TimetableEntryAssignmentMapper.toAssignments(
                List.of(entry), Map.of(1L, s1), problem);
        assertTrue(IndependentScheduleValidator.validate(problem, fixed).violations().stream()
                .noneMatch(v -> v.constraintId().name().contains("HC07")));
    }

    @Test
    void genuinelyIncompatibleClassroomAgainstLaboratoryRequirementFailsHc07() {
        TimeSlot s1 = slot(1L, 1);
        SessionOccurrence labOcc = new SessionOccurrence(70L, 1, 1, 1L, 1L, 5L, RoomType.LABORATORY, 1);
        SchedulingProblem problem = problem(List.of(labOcc), List.of(s1));
        TimetableEntry entry = entry("R70-O1", 70L, 5L, 1L, 0, 100L); // classroom 100
        List<ScheduledAssignment> assignments = TimetableEntryAssignmentMapper.toAssignments(
                List.of(entry), Map.of(1L, s1), problem);
        assertTrue(IndependentScheduleValidator.validate(problem, assignments).violations().stream()
                .anyMatch(v -> v.constraintId().name().contains("HC07")));
    }

    private static SchedulingProblem problem(List<SessionOccurrence> occurrences, List<TimeSlot> slots) {
        Faculty faculty = new Faculty();
        faculty.setId(5L);
        faculty.setFacultyCode("F1");
        faculty.setFullName("Faculty One");
        faculty.setActive(true);
        faculty.setMaxWeeklyPeriods(40);

        Batch batch = new Batch();
        batch.setId(1L);
        batch.setCode("B1");
        batch.setName("Batch");
        batch.setStudentStrength(30);
        batch.setActive(true);

        Subject subject = new Subject();
        subject.setId(1L);
        subject.setCode("S1");
        subject.setName("Subject");
        subject.setActive(true);

        Room classroom = new Room();
        classroom.setId(100L);
        classroom.setCode("C1");
        classroom.setName("Classroom");
        classroom.setRoomType(RoomType.CLASSROOM);
        classroom.setCapacity(40);
        classroom.setActive(true);

        Room lab = new Room();
        lab.setId(200L);
        lab.setCode("L1");
        lab.setName("Laboratory");
        lab.setRoomType(RoomType.LABORATORY);
        lab.setCapacity(40);
        lab.setActive(true);

        Map<Long, TimeSlot> slotsById = Map.of(slots.getFirst().getId(), slots.getFirst());
        if (slots.size() > 1) {
            slotsById = Map.of(slots.get(0).getId(), slots.get(0), slots.get(1).getId(), slots.get(1));
        }

        Set<Long> available = new HashSet<>();
        Set<Long> qualified = new HashSet<>();
        for (TimeSlot s : slots) {
            available.add(SchedulingProblem.pack(5L, s.getId()));
        }
        qualified.add(SchedulingProblem.pack(5L, 1L));

        Map<Integer, List<List<TimeSlot>>> windows = Map.of(1, List.of(slots.subList(0, 1)));
        if (slots.size() >= 2) {
            windows = Map.of(
                    1, List.of(List.of(slots.get(0)), List.of(slots.get(1))),
                    2, List.of(List.of(slots.get(0), slots.get(1))));
        }

        return new SchedulingProblem(
                4L,
                occurrences,
                Map.of(5L, faculty),
                Map.of(1L, batch),
                Map.of(1L, subject),
                Map.of(100L, classroom, 200L, lab),
                slotsById,
                slots,
                available,
                qualified,
                windows);
    }

    private static TeachingRequirement requirement(long id, RoomType type, int periods) {
        TeachingRequirement r = new TeachingRequirement();
        r.setId(id);
        r.setBatchId(1L);
        r.setSubjectId(1L);
        r.setAssignedFacultyId(5L);
        r.setRequiredRoomType(type);
        r.setPeriodsPerSession(periods);
        r.setSessionsPerWeek(1);
        r.setPriority(1);
        r.setActive(true);
        return r;
    }

    private static TimeSlot slot(long id, int period) {
        TimeSlot s = new TimeSlot();
        s.setId(id);
        s.setWeekday(1);
        s.setPeriodNumber(period);
        s.setStartTime(LocalTime.of(9, 0).plusHours(period - 1L));
        s.setEndTime(LocalTime.of(10, 0).plusHours(period - 1L));
        s.setTeachingSlot(true);
        s.setActive(true);
        return s;
    }

    private static TimetableEntry entry(
            String group, long req, long faculty, long slot, int offset, long roomId) {
        TimetableEntry e = new TimetableEntry();
        e.setSessionGroupId(group);
        e.setTeachingRequirementId(req);
        e.setFacultyId(faculty);
        e.setBatchId(1L);
        e.setSubjectId(1L);
        e.setRoomId(roomId);
        e.setTimeSlotId(slot);
        e.setPeriodOffset(offset);
        return e;
    }
}
