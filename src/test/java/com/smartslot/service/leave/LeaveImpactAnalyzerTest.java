package com.smartslot.service.leave;

import com.smartslot.model.FacultyLeave;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.TimetableEntry;
import com.smartslot.model.enums.LeaveStatus;
import com.smartslot.model.enums.LeaveType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeaveImpactAnalyzerTest {

    @Test
    void fullDay_affectsAllSessionsOnMatchingWeekdaysInRange() {
        TimeSlot monP1 = slot(1L, 1, 1);
        TimeSlot monP2 = slot(2L, 1, 2);
        TimetableEntry e1 = entry(10L, 100L, "g1", 1L, 0);
        TimetableEntry e2 = entry(11L, 100L, "g2", 2L, 0);
        FacultyLeave leave = leave(100L, LeaveType.FULL_DAY, LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 12));

        LeaveImpactReport report = LeaveImpactAnalyzer.analyzeRange(
                leave,
                List.of(e1, e2),
                Map.of(1L, monP1, 2L, monP2),
                LocalDate.of(2026, 1, 5),
                LocalDate.of(2026, 1, 12));

        assertEquals(4, report.affectedSessions().size());
        assertEquals(4, report.totalAffectedPeriods());
    }

    @Test
    void partialDay_onlyOverlappingPeriodsOnSingleDay() {
        TimeSlot monP1 = slot(1L, 1, 1);
        TimeSlot monP2 = slot(2L, 1, 2);
        TimeSlot monP3 = slot(3L, 1, 3);
        TimetableEntry e1 = entry(10L, 200L, "lab", 1L, 0);
        TimetableEntry e2 = entry(11L, 200L, "lab", 2L, 1);
        TimetableEntry e3 = entry(12L, 200L, "other", 3L, 0);
        FacultyLeave leave = partial(200L, LocalDate.of(2026, 1, 5), 1L, 2L);

        LeaveImpactReport report = LeaveImpactAnalyzer.analyzeForDate(
                leave,
                List.of(e1, e2, e3),
                Map.of(1L, monP1, 2L, monP2, 3L, monP3),
                LocalDate.of(2026, 1, 5));

        assertEquals(1, report.affectedSessions().size());
        assertEquals(2, report.affectedSessions().getFirst().entries().size());
    }

    @Test
    void weekdayMismatch_excludesEntries() {
        TimeSlot tueP1 = slot(5L, 2, 1);
        TimetableEntry e1 = entry(20L, 300L, "g1", 5L, 0);
        FacultyLeave leave = leave(300L, LeaveType.FULL_DAY, LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 5));

        LeaveImpactReport report = LeaveImpactAnalyzer.analyzeForDate(
                leave, List.of(e1), Map.of(5L, tueP1), LocalDate.of(2026, 1, 5));

        assertTrue(report.affectedSessions().isEmpty());
    }

    private static FacultyLeave leave(long facultyId, LeaveType type, LocalDate start, LocalDate end) {
        FacultyLeave leave = new FacultyLeave();
        leave.setFacultyId(facultyId);
        leave.setLeaveType(type);
        leave.setStartDate(start);
        leave.setEndDate(end);
        leave.setStatus(LeaveStatus.APPROVED);
        return leave;
    }

    private static FacultyLeave partial(long facultyId, LocalDate day, long startSlot, long endSlot) {
        FacultyLeave leave = leave(facultyId, LeaveType.PARTIAL_DAY, day, day);
        leave.setStartTimeSlotId(startSlot);
        leave.setEndTimeSlotId(endSlot);
        return leave;
    }

    private static TimeSlot slot(long id, int weekday, int period) {
        TimeSlot slot = new TimeSlot();
        slot.setId(id);
        slot.setWeekday(weekday);
        slot.setPeriodNumber(period);
        slot.setTeachingSlot(true);
        slot.setActive(true);
        return slot;
    }

    private static TimetableEntry entry(long id, long facultyId, String group, long slotId, int offset) {
        TimetableEntry e = new TimetableEntry();
        e.setId(id);
        e.setFacultyId(facultyId);
        e.setSessionGroupId(group);
        e.setTimeSlotId(slotId);
        e.setSubjectId(1L);
        e.setBatchId(1L);
        e.setPeriodOffset(offset);
        return e;
    }
}