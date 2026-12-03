package com.smartslot.service.support;

import com.smartslot.model.TimeSlot;

import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

/**
 * Half-open interval overlap: {@code [start, end)}. Adjacent slots that meet at an endpoint
 * do not overlap.
 */
public final class TimeSlotOverlap {

    private TimeSlotOverlap() {
    }

    public static boolean overlaps(LocalTime aStart, LocalTime aEnd, LocalTime bStart, LocalTime bEnd) {
        Objects.requireNonNull(aStart, "aStart");
        Objects.requireNonNull(aEnd, "aEnd");
        Objects.requireNonNull(bStart, "bStart");
        Objects.requireNonNull(bEnd, "bEnd");
        return aStart.isBefore(bEnd) && bStart.isBefore(aEnd);
    }

    public static boolean overlapsActiveSameWeekday(TimeSlot candidate, List<TimeSlot> existing) {
        for (TimeSlot other : existing) {
            if (!other.isActive()) {
                continue;
            }
            if (candidate.getId() != null && candidate.getId().equals(other.getId())) {
                continue;
            }
            if (other.getWeekday() != candidate.getWeekday()) {
                continue;
            }
            if (overlaps(candidate.getStartTime(), candidate.getEndTime(),
                    other.getStartTime(), other.getEndTime())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Multi-period adjacency for Phase 5: same weekday, consecutive period numbers,
     * previous end equals next start, both active teaching slots.
     */
    public static boolean areAdjacentTeaching(TimeSlot previous, TimeSlot next) {
        if (previous == null || next == null) {
            return false;
        }
        if (!previous.isActive() || !next.isActive()) {
            return false;
        }
        if (!previous.isTeachingSlot() || !next.isTeachingSlot()) {
            return false;
        }
        if (previous.getWeekday() != next.getWeekday()) {
            return false;
        }
        if (previous.getPeriodNumber() + 1 != next.getPeriodNumber()) {
            return false;
        }
        return Objects.equals(previous.getEndTime(), next.getStartTime());
    }
}
