package com.smartslot.scheduler.repair;

import com.smartslot.scheduler.model.CancellationToken;

/** Bounded budgets for repair search. */
public record RepairSearchBudget(
        int maxRecommendations,
        int maxCandidatesPerConflict,
        long timeoutMs,
        CancellationToken cancellationToken) {

    public RepairSearchBudget {
        if (maxRecommendations < 1) {
            throw new IllegalArgumentException("maxRecommendations must be >= 1");
        }
        if (maxCandidatesPerConflict < 1) {
            throw new IllegalArgumentException("maxCandidatesPerConflict must be >= 1");
        }
        if (timeoutMs < 1) {
            throw new IllegalArgumentException("timeoutMs must be positive");
        }
        cancellationToken = cancellationToken == null ? new CancellationToken() : cancellationToken;
    }

    public static RepairSearchBudget defaults() {
        return new RepairSearchBudget(8, 40, 5_000L, new CancellationToken());
    }
}
