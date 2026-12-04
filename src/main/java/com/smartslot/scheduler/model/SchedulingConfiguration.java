package com.smartslot.scheduler.model;

import java.util.Objects;

public final class SchedulingConfiguration {

    private final long greedyTimeoutMs;
    private final long backtrackingTimeoutMs;
    private final CancellationToken cancellationToken;
    private final QualityWeights qualityWeights;
    /** When true (default), greedy orders sessions by fewest static candidates first. */
    private final boolean mrvOrdering;
    /**
     * When true, among hard-feasible candidates prefer soft quality heuristics
     * (daily distribution / subject concentration). Baseline false preserves Phase 5 ordering.
     */
    private final boolean qualityAwareCandidateOrdering;

    public SchedulingConfiguration(
            long greedyTimeoutMs,
            long backtrackingTimeoutMs,
            CancellationToken cancellationToken,
            QualityWeights qualityWeights) {
        this(greedyTimeoutMs, backtrackingTimeoutMs, cancellationToken, qualityWeights, true, false);
    }

    public SchedulingConfiguration(
            long greedyTimeoutMs,
            long backtrackingTimeoutMs,
            CancellationToken cancellationToken,
            QualityWeights qualityWeights,
            boolean mrvOrdering) {
        this(greedyTimeoutMs, backtrackingTimeoutMs, cancellationToken, qualityWeights, mrvOrdering, false);
    }

    public SchedulingConfiguration(
            long greedyTimeoutMs,
            long backtrackingTimeoutMs,
            CancellationToken cancellationToken,
            QualityWeights qualityWeights,
            boolean mrvOrdering,
            boolean qualityAwareCandidateOrdering) {
        if (greedyTimeoutMs < 1 || backtrackingTimeoutMs < 1) {
            throw new IllegalArgumentException("timeouts must be positive");
        }
        this.greedyTimeoutMs = greedyTimeoutMs;
        this.backtrackingTimeoutMs = backtrackingTimeoutMs;
        this.cancellationToken = cancellationToken == null ? new CancellationToken() : cancellationToken;
        this.qualityWeights = qualityWeights == null ? QualityWeights.defaults() : qualityWeights;
        this.mrvOrdering = mrvOrdering;
        this.qualityAwareCandidateOrdering = qualityAwareCandidateOrdering;
    }

    public static SchedulingConfiguration defaults() {
        return new SchedulingConfiguration(
                10_000L, 30_000L, new CancellationToken(), QualityWeights.defaults(), true, false);
    }

    /** Baseline greedy/backtracking behaviour matching Phase 5 (MRV, first feasible candidate). */
    public static SchedulingConfiguration baseline() {
        return defaults();
    }

    /** Optional quality-aware candidate preference with MRV session ordering retained. */
    public static SchedulingConfiguration qualityAwareDefaults() {
        return new SchedulingConfiguration(
                10_000L, 30_000L, new CancellationToken(), QualityWeights.defaults(), true, true);
    }

    public long greedyTimeoutMs() {
        return greedyTimeoutMs;
    }

    public long backtrackingTimeoutMs() {
        return backtrackingTimeoutMs;
    }

    public CancellationToken cancellationToken() {
        return cancellationToken;
    }

    public QualityWeights qualityWeights() {
        return qualityWeights;
    }

    public boolean mrvOrdering() {
        return mrvOrdering;
    }

    public boolean qualityAwareCandidateOrdering() {
        return qualityAwareCandidateOrdering;
    }

    public SchedulingConfiguration withQualityAwareCandidateOrdering(boolean enabled) {
        return new SchedulingConfiguration(
                greedyTimeoutMs,
                backtrackingTimeoutMs,
                cancellationToken,
                qualityWeights,
                mrvOrdering,
                enabled);
    }

    public record QualityWeights(
            double studentGaps,
            double facultyGaps,
            double subjectSpread,
            double dailyBalance,
            double roomUtilization,
            double flexibleFacultyBalance) {

        public QualityWeights {
            validate(studentGaps);
            validate(facultyGaps);
            validate(subjectSpread);
            validate(dailyBalance);
            validate(roomUtilization);
            validate(flexibleFacultyBalance);
            double sum = studentGaps + facultyGaps + subjectSpread + dailyBalance
                    + roomUtilization + flexibleFacultyBalance;
            if (Math.abs(sum - 100.0) > 0.001) {
                throw new IllegalArgumentException("quality weights must sum to 100");
            }
        }

        private static void validate(double w) {
            if (Double.isNaN(w) || w < 0) {
                throw new IllegalArgumentException("weight must be >= 0");
            }
        }

        public static QualityWeights defaults() {
            return new QualityWeights(25, 20, 20, 15, 10, 10);
        }
    }
}
