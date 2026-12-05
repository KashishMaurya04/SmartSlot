package com.smartslot.service.report;

import com.smartslot.model.Faculty;
import com.smartslot.model.TimetableEntry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FacultyWorkloadCalculatorTest {

    @Test
    void countsTeachingPeriodsNotSessions() {
        Faculty f = faculty(1L, "F1", "Ada", 10);
        TimetableEntry e1 = entry(1L, 1L);
        TimetableEntry e2 = entry(1L, 1L);
        TimetableEntry e3 = entry(1L, 2L);
        List<FacultyWorkloadCalculator.WorkloadRow> rows =
                FacultyWorkloadCalculator.calculate(List.of(f), Map.of(9L, "CSE"), List.of(e1, e2, e3));
        assertEquals(1, rows.size());
        assertEquals(3, rows.getFirst().assignedPeriods());
        assertEquals(7, rows.getFirst().remainingCapacity());
        assertEquals("WITHIN", rows.getFirst().status());
    }

    @Test
    void missingLimitShowsDashSemantics() {
        Faculty f = faculty(2L, "F2", "Bob", null);
        List<FacultyWorkloadCalculator.WorkloadRow> rows =
                FacultyWorkloadCalculator.calculate(List.of(f), Map.of(), List.of(entry(2L, 1L)));
        assertNull(rows.getFirst().maxWeeklyPeriods());
        assertNull(rows.getFirst().remainingCapacity());
        assertNull(rows.getFirst().utilizationPercent());
        assertTrue(rows.getFirst().status().startsWith("NO_LIMIT"));
    }

    @Test
    void overCapacityStatus() {
        Faculty f = faculty(3L, "F3", "Cara", 2);
        List<FacultyWorkloadCalculator.WorkloadRow> rows = FacultyWorkloadCalculator.calculate(
                List.of(f), Map.of(), List.of(entry(3L, 1L), entry(3L, 2L), entry(3L, 3L)));
        assertEquals("OVER", rows.getFirst().status());
        assertEquals(0, rows.getFirst().remainingCapacity());
    }

    private static Faculty faculty(long id, String code, String name, Integer max) {
        Faculty f = new Faculty();
        f.setId(id);
        f.setFacultyCode(code);
        f.setFullName(name);
        f.setDepartmentId(9L);
        f.setMaxWeeklyPeriods(max);
        f.setActive(true);
        return f;
    }

    private static TimetableEntry entry(long facultyId, long slotId) {
        TimetableEntry e = new TimetableEntry();
        e.setFacultyId(facultyId);
        e.setTimeSlotId(slotId);
        e.setRoomId(1L);
        return e;
    }
}
