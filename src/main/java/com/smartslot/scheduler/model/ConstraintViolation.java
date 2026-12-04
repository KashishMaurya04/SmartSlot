package com.smartslot.scheduler.model;

import java.util.Objects;

public record ConstraintViolation(
        ConstraintId constraintId,
        String message,
        String sessionGroupId,
        Long facultyId,
        Long batchId,
        Long roomId,
        Long timeSlotId) {

    public ConstraintViolation {
        Objects.requireNonNull(constraintId, "constraintId");
        Objects.requireNonNull(message, "message");
    }

    public static ConstraintViolation of(ConstraintId id, String message) {
        return new ConstraintViolation(id, message, null, null, null, null, null);
    }
}
