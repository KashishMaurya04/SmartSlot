package com.smartslot.service.substitution;

import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyAvailability;
import com.smartslot.model.FacultyLeave;
import com.smartslot.model.FacultySubject;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.TimetableEntry;
import com.smartslot.model.enums.LeaveStatus;
import com.smartslot.model.enums.LeaveType;
import com.smartslot.service.leave.AffectedSession;
import com.smartslot.service.leave.LeaveImpactAnalyzer;
import com.smartslot.service.leave.LeaveImpactReport;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Deterministic in-memory fixture: approved leave intersects a draft timetable session
 * and yields at least one ranked eligible substitute plus truthful rejections.
 */
class SubstitutionSimulationFixtureTest {

    private static final LocalDate LEAVE_DAY = LocalDate.of(2026, 8, 21); // Friday

    @Test
    void fixture_producesAffectedSession_andRanksEligibleSubstitute() {
        TimeSlot friP1 = slot(101L, 5, 1);
        TimeSlot friP2 = slot(102L, 5, 2);

        TimetableEntry taught = entry(1L, 20L, "sg-1", 30L, 10L, 40L, 101L);
        List<TimetableEntry> draftEntries = List.of(taught);
        Map<Long, TimeSlot> slots = Map.of(101L, friP1, 102L, friP2);

        FacultyLeave leave = new FacultyLeave();
        leave.setId(8L);
        leave.setFacultyId(20L);
        leave.setStatus(LeaveStatus.APPROVED);
        leave.setLeaveType(LeaveType.FULL_DAY);
        leave.setStartDate(LEAVE_DAY);
        leave.setEndDate(LEAVE_DAY);

        LeaveImpactReport impact = LeaveImpactAnalyzer.analyzeForDate(leave, draftEntries, slots, LEAVE_DAY);
        assertEquals(1, impact.affectedSessions().size());
        AffectedSession session = impact.affectedSessions().getFirst();
        assertEquals("sg-1", session.sessionGroupId());

        Faculty eligible = faculty(21L, "FAC021", 10L, 20);
        Faculty unqualified = faculty(22L, "FAC022", 10L, 20);
        Faculty clash = faculty(23L, "FAC023", 10L, 20);

        List<FacultyAvailability> availability = List.of(
                avail(21L, 101L),
                avail(22L, 101L),
                avail(23L, 101L));

        TimetableEntry clashEntry = entry(2L, 23L, "sg-other", 31L, 11L, 41L, 101L);

        SubstituteSearchResult result = SubstituteCandidateFinder.find(new SubstituteCandidateFinder.FinderInput(
                session,
                20L,
                10L,
                List.of(eligible, unqualified, clash),
                List.of(qual(21L, 30L), qual(23L, 30L)),
                availability,
                List.of(taught, clashEntry),
                List.of(),
                List.of(),
                slots));

        assertFalse(result.eligible().isEmpty(), "Expected at least one eligible substitute");
        assertEquals("FAC021", result.eligible().getFirst().facultyCode());
        assertTrue(result.rejected().stream().anyMatch(r -> r.reason().toLowerCase().contains("qualified")));
        assertTrue(result.rejected().stream().anyMatch(r -> r.reason().toLowerCase().contains("clash")));
    }

    private static Faculty faculty(long id, String code, long dept, int max) {
        Faculty f = new Faculty();
        f.setId(id);
        f.setFacultyCode(code);
        f.setFullName(code);
        f.setDepartmentId(dept);
        f.setMaxWeeklyPeriods(max);
        f.setActive(true);
        return f;
    }

    private static FacultySubject qual(long facultyId, long subjectId) {
        FacultySubject q = new FacultySubject();
        q.setFacultyId(facultyId);
        q.setSubjectId(subjectId);
        return q;
    }

    private static FacultyAvailability avail(long facultyId, long slotId) {
        FacultyAvailability a = new FacultyAvailability();
        a.setFacultyId(facultyId);
        a.setTimeSlotId(slotId);
        a.setAcademicTermId(1L);
        a.setAvailable(true);
        return a;
    }

    private static TimeSlot slot(long id, int weekday, int period) {
        TimeSlot s = new TimeSlot();
        s.setId(id);
        s.setWeekday(weekday);
        s.setPeriodNumber(period);
        s.setStartTime(LocalTime.of(9, 0));
        s.setEndTime(LocalTime.of(10, 0));
        s.setTeachingSlot(true);
        s.setActive(true);
        return s;
    }

    private static TimetableEntry entry(
            long id,
            long facultyId,
            String group,
            long subjectId,
            long batchId,
            long roomId,
            long slotId) {
        TimetableEntry e = new TimetableEntry();
        e.setId(id);
        e.setFacultyId(facultyId);
        e.setSessionGroupId(group);
        e.setSubjectId(subjectId);
        e.setBatchId(batchId);
        e.setRoomId(roomId);
        e.setTimeSlotId(slotId);
        e.setPeriodOffset(0);
        e.setTimetableId(184L);
        e.setAcademicTermId(1L);
        return e;
    }
}
