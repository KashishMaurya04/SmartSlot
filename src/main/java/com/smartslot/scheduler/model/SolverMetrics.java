package com.smartslot.scheduler.model;

/** Immutable snapshot of solver execution counters. */
public record SolverMetrics(
        String algorithmName,
        int requiredSessions,
        int scheduledSessions,
        int requiredPeriods,
        int scheduledPeriods,
        int unscheduledSessions,
        int hardViolations,
        Double qualityScore,
        long durationMs,
        long candidateEvaluations,
        long searchNodes,
        long backtracks,
        boolean timedOut,
        boolean cancelled) {
}
