package com.smartslot.service.report;

import com.smartslot.model.Room;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.TimetableEntry;
import com.smartslot.model.enums.RoomType;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RoomUtilizationCalculatorTest {

    @Test
    void excludesNonTeachingSlotsFromDenominatorAndOccupancy() {
        Room room = room(1L, "R1");
        TimeSlot teach1 = slot(10L, 1, 1, true);
        TimeSlot lunch = slot(11L, 1, 2, false);
        TimeSlot teach2 = slot(12L, 1, 3, true);
        TimetableEntry occupied = entry(1L, 10L);
        TimetableEntry lunchish = entry(1L, 11L); // should be ignored

        List<RoomUtilizationCalculator.UtilizationRow> rows = RoomUtilizationCalculator.calculate(
                List.of(room), List.of(occupied, lunchish), List.of(teach1, lunch, teach2));

        assertEquals(1, rows.size());
        assertEquals(2, rows.getFirst().eligibleTeachingSlots());
        assertEquals(1, rows.getFirst().occupiedPeriods());
        assertEquals(1, rows.getFirst().availablePeriods());
        assertEquals(50.0, rows.getFirst().utilizationPercent(), 0.001);
    }

    @Test
    void emptyRoomsStillListedWithZeroOccupancy() {
        Room room = room(5L, "EMPTY");
        TimeSlot teach = slot(1L, 1, 1, true);
        var rows = RoomUtilizationCalculator.calculate(List.of(room), List.of(), List.of(teach));
        assertEquals(0, rows.getFirst().occupiedPeriods());
        assertEquals(100.0, rows.getFirst().availablePeriods() * 100.0 / rows.getFirst().eligibleTeachingSlots(), 0.01);
    }

    private static Room room(long id, String code) {
        Room r = new Room();
        r.setId(id);
        r.setCode(code);
        r.setName(code);
        r.setRoomType(RoomType.CLASSROOM);
        r.setCapacity(40);
        r.setActive(true);
        return r;
    }

    private static TimeSlot slot(long id, int day, int period, boolean teaching) {
        TimeSlot s = new TimeSlot();
        s.setId(id);
        s.setWeekday(day);
        s.setPeriodNumber(period);
        s.setStartTime(LocalTime.of(9, 0));
        s.setEndTime(LocalTime.of(10, 0));
        s.setTeachingSlot(teaching);
        s.setActive(true);
        return s;
    }

    private static TimetableEntry entry(long roomId, long slotId) {
        TimetableEntry e = new TimetableEntry();
        e.setRoomId(roomId);
        e.setTimeSlotId(slotId);
        return e;
    }
}
