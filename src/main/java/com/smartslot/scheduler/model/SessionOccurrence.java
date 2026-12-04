package com.smartslot.scheduler.model;

import com.smartslot.model.enums.RoomType;

import java.util.Objects;

/** One weekly session instance expanded from a teaching requirement. */
public record SessionOccurrence(
        long requirementId,
        int occurrenceIndex,
        int periodsPerSession,
        long batchId,
        long subjectId,
        Long assignedFacultyId,
        RoomType requiredRoomType,
        int priority) {

    public SessionOccurrence {
        if (occurrenceIndex < 1) {
            throw new IllegalArgumentException("occurrenceIndex must be >= 1");
        }
        if (periodsPerSession < 1) {
            throw new IllegalArgumentException("periodsPerSession must be >= 1");
        }
        Objects.requireNonNull(requiredRoomType, "requiredRoomType");
    }

    public String identityKey() {
        return requirementId + "#" + occurrenceIndex;
    }

    public String sessionGroupId() {
        return "R" + requirementId + "-O" + occurrenceIndex;
    }
}
