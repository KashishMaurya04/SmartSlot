package com.smartslot.scheduler.model;

import java.util.Objects;

public record UnscheduledSession(SessionOccurrence occurrence, String reason, ConstraintId primaryConstraint) {
    public UnscheduledSession {
        Objects.requireNonNull(occurrence, "occurrence");
        Objects.requireNonNull(reason, "reason");
    }
}
