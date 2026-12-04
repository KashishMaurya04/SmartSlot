package com.smartslot.scheduler.model;

import com.smartslot.model.TimeSlot;

import java.util.List;
import java.util.Objects;

/** Immutable assignment of one session occurrence to faculty, room, and contiguous slots. */
public record ScheduledAssignment(
        SessionOccurrence occurrence,
        long facultyId,
        long roomId,
        List<TimeSlot> slots,
        String sessionGroupId) {

    public ScheduledAssignment {
        Objects.requireNonNull(occurrence, "occurrence");
        Objects.requireNonNull(sessionGroupId, "sessionGroupId");
        slots = List.copyOf(Objects.requireNonNull(slots, "slots"));
        if (slots.isEmpty()) {
            throw new IllegalArgumentException("slots must not be empty");
        }
        if (slots.size() != occurrence.periodsPerSession()) {
            throw new IllegalArgumentException("slot count must equal periodsPerSession");
        }
    }

    public int occupiedPeriods() {
        return slots.size();
    }
}
