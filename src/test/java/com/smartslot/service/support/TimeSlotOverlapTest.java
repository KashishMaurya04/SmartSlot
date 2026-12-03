package com.smartslot.service.support;

import com.smartslot.model.TimeSlot;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimeSlotOverlapTest {

    @Test
    void adjacentIntervals_doNotOverlap() {
        assertFalse(TimeSlotOverlap.overlaps(
                LocalTime.of(9, 0), LocalTime.of(10, 0),
                LocalTime.of(10, 0), LocalTime.of(11, 0)));
    }

    @Test
    void partialOverlap_isDetected() {
        assertTrue(TimeSlotOverlap.overlaps(
                LocalTime.of(9, 0), LocalTime.of(10, 30),
                LocalTime.of(10, 0), LocalTime.of(11, 0)));
    }

    @Test
    void inactiveSlots_ignoredForOverlap() {
        TimeSlot candidate = slot(1, 1, "09:00", "10:00", true);
        TimeSlot inactive = slot(1, 2, "09:30", "10:30", false);
        assertFalse(TimeSlotOverlap.overlapsActiveSameWeekday(candidate, List.of(inactive)));
    }

    @Test
    void adjacencyRequiresClockContinuity() {
        TimeSlot p4 = slot(1, 4, "12:00", "13:00", true);
        TimeSlot p5 = slot(1, 5, "14:00", "15:00", true);
        assertFalse(TimeSlotOverlap.areAdjacentTeaching(p4, p5));

        TimeSlot contiguous = slot(1, 5, "13:00", "14:00", true);
        assertTrue(TimeSlotOverlap.areAdjacentTeaching(p4, contiguous));
    }

    private static TimeSlot slot(int day, int period, String start, String end, boolean active) {
        TimeSlot slot = new TimeSlot();
        slot.setId((long) (day * 100 + period));
        slot.setWeekday(day);
        slot.setPeriodNumber(period);
        slot.setStartTime(LocalTime.parse(start));
        slot.setEndTime(LocalTime.parse(end));
        slot.setTeachingSlot(true);
        slot.setActive(active);
        return slot;
    }
}
