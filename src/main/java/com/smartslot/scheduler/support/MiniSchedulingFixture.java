package com.smartslot.scheduler.support;

import com.smartslot.dto.SchedulingSnapshot;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.Batch;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyAvailability;
import com.smartslot.model.FacultySubject;
import com.smartslot.model.Room;
import com.smartslot.model.Subject;
import com.smartslot.model.TeachingRequirement;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.enums.RoomType;
import com.smartslot.model.enums.SubjectClassification;
import com.smartslot.model.enums.TermStatus;
import com.smartslot.scheduler.input.SchedulingInputPreparer;
import com.smartslot.scheduler.model.SchedulingProblem;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Compact in-memory feasible dataset for offline solver tests. */
public final class MiniSchedulingFixture {

    private MiniSchedulingFixture() {
    }

    public static SchedulingProblem feasibleTwoSessionProblem() {
        return SchedulingInputPreparer.fromSnapshot(snapshot(false, false, false));
    }

    /** Same as {@link #feasibleTwoSessionProblem()} but with a second compatible classroom. */
    public static SchedulingProblem feasibleTwoSessionTwoRoomProblem() {
        return SchedulingInputPreparer.fromSnapshot(snapshot(false, true, false));
    }

    /**
     * Two batches, two rooms, two mandatory sessions — supports an isolated room clash
     * (same time, different batches, shared room) without batch collision.
     */
    public static SchedulingProblem feasibleTwoBatchTwoRoomProblem() {
        return SchedulingInputPreparer.fromSnapshot(snapshot(false, true, true));
    }

    /**
     * Greedy trap when MRV ordering is disabled: session A (identity first) has two slots and
     * greedily takes Mon-P1; session B only fits Mon-P1. Backtracking retries A on Tue-P1.
     */
    public static SchedulingProblem greedyTrapProblem() {
        return SchedulingInputPreparer.fromSnapshot(snapshot(true, false, false));
    }

    public static SchedulingSnapshot snapshotForFingerprint() {
        return snapshot(false, false, false);
    }

    public static SchedulingSnapshot snapshotWithFewerRequirements() {
        SchedulingSnapshot base = snapshot(false, false, false);
        return new SchedulingSnapshot(
                base.getAcademicTerm(),
                base.getActiveBatches(),
                base.getActiveSubjects(),
                base.getActiveFaculty(),
                base.getQualifications(),
                base.getActiveRooms(),
                base.getOrderedTeachingSlots(),
                base.getAvailability(),
                List.of(base.getActiveRequirements().getFirst()));
    }

    public static SchedulingProblem infeasibleNoFaculty() {
        SchedulingSnapshot base = snapshot(false, false, false);
        List<FacultySubject> none = List.of();
        return SchedulingInputPreparer.fromSnapshot(new SchedulingSnapshot(
                base.getAcademicTerm(),
                base.getActiveBatches(),
                base.getActiveSubjects(),
                base.getActiveFaculty(),
                none,
                base.getActiveRooms(),
                base.getOrderedTeachingSlots(),
                base.getAvailability(),
                base.getActiveRequirements()));
    }

    private static SchedulingSnapshot snapshot(boolean trap, boolean twoRooms, boolean twoBatches) {
        AcademicTerm term = new AcademicTerm();
        term.setId(1L);
        term.setAcademicYear("2026-2027");
        term.setTermName("Mini");
        term.setStartDate(LocalDate.of(2026, 7, 1));
        term.setEndDate(LocalDate.of(2026, 12, 5));
        term.setStatus(TermStatus.ACTIVE);

        Batch batch = batch(10L, "B1", 30);
        Batch batch2 = batch(11L, "B2", 30);
        Faculty fac1 = faculty(20L, "F1", 20);
        Faculty fac2 = faculty(21L, "F2", 20);
        Subject sub1 = subject(30L, "S1");
        Subject sub2 = subject(31L, "S2");
        Room room = room(40L, "R1", RoomType.CLASSROOM, 40);
        Room room2 = room(41L, "R2", RoomType.CLASSROOM, 40);

        List<TimeSlot> slots = new ArrayList<>();
        long sid = 100L;
        slots.add(slot(sid++, 1, 1, LocalTime.of(9, 0), LocalTime.of(10, 0)));
        if (!trap) {
            slots.add(slot(sid++, 1, 2, LocalTime.of(10, 0), LocalTime.of(11, 0)));
            slots.add(slot(sid++, 2, 1, LocalTime.of(9, 0), LocalTime.of(10, 0)));
            slots.add(slot(sid++, 2, 2, LocalTime.of(10, 0), LocalTime.of(11, 0)));
        } else {
            // Trap: only Mon-P1 and Tue-P1. FAC20 blocked on Tue ⇒ B has sole slot Mon-P1.
            slots.add(slot(sid++, 2, 1, LocalTime.of(9, 0), LocalTime.of(10, 0)));
        }

        List<FacultySubject> quals = List.of(
                qual(20L, 30L),
                qual(20L, 31L),
                qual(21L, 30L),
                qual(21L, 31L));

        List<FacultyAvailability> availability = new ArrayList<>();
        for (Faculty f : List.of(fac1, fac2)) {
            for (TimeSlot s : slots) {
                FacultyAvailability a = new FacultyAvailability();
                a.setFacultyId(f.getId());
                a.setTimeSlotId(s.getId());
                a.setAcademicTermId(1L);
                // Trap: FAC20 (fac1) unavailable on Tuesday so B's only feasible slot is Monday P1
                boolean blocked = trap && f.getId() == 20L && s.getWeekday() == 2;
                a.setAvailable(!blocked);
                availability.add(a);
            }
        }

        TeachingRequirement r1;
        TeachingRequirement r2;
        if (trap) {
            // A flexible (null faculty) sorts first by identity; greedy without MRV takes FAC20+MonP1,
            // blocking mandatory FAC20 session B. Backtracking reassigns A to FAC21.
            r1 = req(50L, batch.getId(), sub1.getId(), null, 1, 1);
            r2 = req(51L, batch.getId(), sub2.getId(), 20L, 1, 1);
        } else if (twoBatches) {
            r1 = req(50L, batch.getId(), sub1.getId(), 20L, 1, 1);
            r2 = req(51L, batch2.getId(), sub2.getId(), 21L, 1, 1);
        } else {
            r1 = req(50L, batch.getId(), sub1.getId(), 20L, 1, 1);
            r2 = req(51L, batch.getId(), sub2.getId(), 21L, 1, 1);
        }

        return new SchedulingSnapshot(
                term,
                twoBatches ? List.of(batch, batch2) : List.of(batch),
                List.of(sub1, sub2),
                List.of(fac1, fac2),
                quals,
                twoRooms ? List.of(room, room2) : List.of(room),
                slots,
                availability,
                List.of(r1, r2));
    }

    private static Batch batch(long id, String code, int strength) {
        Batch b = new Batch();
        b.setId(id);
        b.setCode(code);
        b.setName(code);
        b.setDepartmentId(1L);
        b.setProgramme("MCA");
        b.setSemester(1);
        b.setStudentStrength(strength);
        b.setActive(true);
        return b;
    }

    private static Faculty faculty(long id, String code, int max) {
        Faculty f = new Faculty();
        f.setId(id);
        f.setFacultyCode(code);
        f.setFullName(code);
        f.setDepartmentId(1L);
        f.setEmail(code + "@example.test");
        f.setMaxWeeklyPeriods(max);
        f.setActive(true);
        return f;
    }

    private static Subject subject(long id, String code) {
        Subject s = new Subject();
        s.setId(id);
        s.setCode(code);
        s.setName(code);
        s.setDepartmentId(1L);
        s.setClassification(SubjectClassification.THEORY);
        s.setActive(true);
        return s;
    }

    private static Room room(long id, String code, RoomType type, int cap) {
        Room r = new Room();
        r.setId(id);
        r.setCode(code);
        r.setName(code);
        r.setRoomType(type);
        r.setCapacity(cap);
        r.setActive(true);
        return r;
    }

    private static TimeSlot slot(long id, int day, int period, LocalTime start, LocalTime end) {
        TimeSlot s = new TimeSlot();
        s.setId(id);
        s.setWeekday(day);
        s.setPeriodNumber(period);
        s.setStartTime(start);
        s.setEndTime(end);
        s.setTeachingSlot(true);
        s.setActive(true);
        return s;
    }

    private static FacultySubject qual(long facultyId, long subjectId) {
        FacultySubject q = new FacultySubject();
        q.setFacultyId(facultyId);
        q.setSubjectId(subjectId);
        return q;
    }

    private static TeachingRequirement req(
            long id, long batchId, long subjectId, Long facultyId, int sessions, int periods) {
        TeachingRequirement r = new TeachingRequirement();
        r.setId(id);
        r.setAcademicTermId(1L);
        r.setBatchId(batchId);
        r.setSubjectId(subjectId);
        r.setAssignedFacultyId(facultyId);
        r.setSessionsPerWeek(sessions);
        r.setPeriodsPerSession(periods);
        r.setRequiredRoomType(RoomType.CLASSROOM);
        r.setPriority(1);
        r.setActive(true);
        return r;
    }
}
