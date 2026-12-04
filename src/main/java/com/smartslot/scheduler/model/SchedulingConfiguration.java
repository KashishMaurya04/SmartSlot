package com.smartslot.scheduler.model;

import java.util.Objects;

public final class SchedulingConfiguration {

    private final long greedyTimeoutMs;
    private final long backtrackingTimeoutMs;
    private final CancellationToken cancellationToken;
    private final QualityWeights qualityWeights;
    /** When true (default), greedy orders sessions by fewest static candidates first. */
    private final boolean mrvOrdering;

    public SchedulingConfiguration(
            long greedyTimeoutMs,
            long backtrackingTimeoutMs,
            CancellationToken cancellationToken,
            QualityWeights qualityWeights) {
        this(greedyTimeoutMs, backtrackingTimeoutMs, cancellationToken, qualityWeights, true);
    }

    public SchedulingConfiguration(
            long greedyTimeoutMs,
            long backtrackingTimeoutMs,
            CancellationToken cancellationToken,
            QualityWeights qualityWeights,
            boolean mrvOrdering) {
        if (greedyTimeoutMs < 1 || backtrackingTimeoutMs < 1) {
            throw new IllegalArgumentException("timeouts must be positive");
        }
        this.greedyTimeoutMs = greedyTimeoutMs;
        this.backtrackingTimeoutMs = backtrackingTimeoutMs;
        this.cancellationToken = cancellationToken == null ? new CancellationToken() : cancellationToken;
        this.qualityWeights = qualityWeights == null ? QualityWeights.defaults() : qualityWeights;
        this.mrvOrdering = mrvOrdering;
    }

    public static SchedulingConfiguration defaults() {
        return new SchedulingConfiguration(10_000L, 30_000L, new CancellationToken(), QualityWeights.defaults(), true);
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
