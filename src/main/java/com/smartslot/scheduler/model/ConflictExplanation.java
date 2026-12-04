package com.smartslot.scheduler.model;

import java.util.List;
import java.util.Objects;

public record ConflictExplanation(
        ConstraintId constraintId,
        String severity,
        String summary,
        String detail,
        List<String> suggestedActions,
        String sessionIdentity) {

    public ConflictExplanation {
        Objects.requireNonNull(constraintId, "constraintId");
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(summary, "summary");
        Objects.requireNonNull(detail, "detail");
        suggestedActions = List.copyOf(suggestedActions == null ? List.of() : suggestedActions);
    }
}
