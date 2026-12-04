package com.smartslot.scheduler.model;

import java.util.List;
import java.util.Objects;

public record SchedulingResult(
        SolverOutcome outcome,
        List<ScheduledAssignment> assignments,
        List<UnscheduledSession> unscheduled,
        List<ConstraintViolation> violations,
        QualityScore qualityScore,
        SolverMetrics metrics,
        List<ConflictExplanation> explanations) {

    public SchedulingResult {
        Objects.requireNonNull(outcome, "outcome");
        assignments = List.copyOf(Objects.requireNonNull(assignments, "assignments"));
        unscheduled = List.copyOf(Objects.requireNonNull(unscheduled, "unscheduled"));
        violations = List.copyOf(Objects.requireNonNull(violations, "violations"));
        explanations = List.copyOf(explanations == null ? List.of() : explanations);
        Objects.requireNonNull(metrics, "metrics");
    }

    public boolean isCompleteAndValid() {
        return outcome == SolverOutcome.COMPLETE && violations.isEmpty() && unscheduled.isEmpty();
    }
}
