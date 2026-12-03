package com.smartslot.ui.management;

import com.smartslot.dto.AvailabilityCell;
import com.smartslot.dto.AvailabilityMatrix;
import com.smartslot.model.Faculty;
import com.smartslot.model.TimeSlot;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class AvailabilityGridSupportTest {

    @Test
    void buildsFiveBySevenMatrixFromTeachingSlots() {
        List<TimeSlot> slots = referenceTeachingSlots();
        Map<Long, AvailabilityCell> cells = new LinkedHashMap<>();
        // FAC001-style sample: mix of available, unavailable, and missing
        cells.put(1L, AvailabilityCell.AVAILABLE);
        cells.put(2L, AvailabilityCell.UNAVAILABLE);
        // slot 3 intentionally missing from map → MISSING

        AvailabilityGridSupport.GridBlueprint grid =
                AvailabilityGridSupport.fromSlots(slots, cells);

        assertEquals(7, grid.periodCount());
        assertEquals(8, grid.columnCount());
        assertEquals(35, grid.slotKeyToId().size());
        assertEquals("P1 09:00–09:50", grid.periodColumns().get(0).header());
        assertEquals("P7 15:00–15:50", grid.periodColumns().get(6).header());

        assertEquals(1L, grid.slotIdAt(1, 1));
        assertEquals(8L, grid.slotIdAt(2, 1));
        assertEquals(35L, grid.slotIdAt(5, 7));

        assertSame(AvailabilityCell.AVAILABLE, grid.cellAt(1, 1));
        assertSame(AvailabilityCell.UNAVAILABLE, grid.cellAt(1, 2));
        assertSame(AvailabilityCell.MISSING, grid.cellAt(1, 3));
        assertSame(AvailabilityCell.NOT_APPLICABLE, grid.cellAt(1, 99));
    }

    @Test
    void mapsMatrixCellsAndDistinguishesNonexistentSlots() {
        Faculty faculty = new Faculty();
        faculty.setId(10L);
        faculty.setFacultyCode("FAC001");
        faculty.setFullName("Asha Kulkarni");

        List<TimeSlot> slots = List.of(
                slot(101L, 1, 1, LocalTime.of(9, 0), LocalTime.of(9, 50)),
                slot(102L, 1, 2, LocalTime.of(10, 0), LocalTime.of(10, 50)),
                slot(103L, 2, 1, LocalTime.of(9, 0), LocalTime.of(9, 50)));

        Map<Long, AvailabilityCell> cells = Map.of(
                101L, AvailabilityCell.AVAILABLE,
                103L, AvailabilityCell.UNAVAILABLE);

        AvailabilityMatrix matrix = new AvailabilityMatrix(1L, faculty, slots, cells);
        AvailabilityGridSupport.GridBlueprint grid = AvailabilityGridSupport.fromMatrix(matrix);

        assertEquals(2, grid.periodCount());
        assertEquals(101L, grid.slotIdAt(1, 1));
        assertEquals(102L, grid.slotIdAt(1, 2));
        assertEquals(103L, grid.slotIdAt(2, 1));
        assertNull(grid.slotIdAt(2, 2)); // no teaching slot for Tue P2
        assertSame(AvailabilityCell.AVAILABLE, grid.cellAt(1, 1));
        assertSame(AvailabilityCell.MISSING, grid.cellAt(1, 2));
        assertSame(AvailabilityCell.UNAVAILABLE, grid.cellAt(2, 1));
        assertSame(AvailabilityCell.NOT_APPLICABLE, grid.cellAt(2, 2));
    }

    @Test
    void formatHeaderUsesActualTimeRanges() {
        assertEquals(
                "P3 11:00–11:50",
                AvailabilityGridSupport.formatHeader(3, LocalTime.of(11, 0), LocalTime.of(11, 50)));
    }

    private static List<TimeSlot> referenceTeachingSlots() {
        LocalTime[] starts = {
            LocalTime.of(9, 0),
            LocalTime.of(10, 0),
            LocalTime.of(11, 0),
            LocalTime.of(12, 0),
            LocalTime.of(13, 0),
            LocalTime.of(14, 0),
            LocalTime.of(15, 0)
        };
        List<TimeSlot> slots = new ArrayList<>();
        long id = 1L;
        for (int day = 1; day <= 5; day++) {
            for (int period = 1; period <= 7; period++) {
                LocalTime start = starts[period - 1];
                slots.add(slot(id++, day, period, start, start.plusMinutes(50)));
            }
        }
        return slots;
    }

    private static TimeSlot slot(long id, int weekday, int period, LocalTime start, LocalTime end) {
        TimeSlot slot = new TimeSlot();
        slot.setId(id);
        slot.setWeekday(weekday);
        slot.setPeriodNumber(period);
        slot.setStartTime(start);
        slot.setEndTime(end);
        slot.setTeachingSlot(true);
        slot.setActive(true);
        return slot;
    }
}
