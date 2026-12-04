package com.smartslot.scheduler.model;

import java.util.Objects;

/**
 * Soft quality presentation. Completeness remains a separate metric.
 * Empty schedules must never appear as a perfect 100/100 timetable.
 */
public record QualityScore(
        QualityKind kind,
        Double total,
        QualityScoreBreakdown breakdown) {

    public enum QualityKind {
        /** No assignments — do not show a numeric score. */
        NOT_APPLICABLE,
        /** Non-empty but incomplete demand. */
        PROVISIONAL,
        /** Complete and independently valid. */
        FINAL,
        /** Hard constraint violations present. */
        INVALID
    }

    public QualityScore {
        Objects.requireNonNull(kind, "kind");
        switch (kind) {
            case NOT_APPLICABLE, INVALID -> {
                if (total != null) {
                    throw new IllegalArgumentException(kind + " must not carry a numeric total");
                }
            }
            case PROVISIONAL, FINAL -> {
                Objects.requireNonNull(total, "total");
                Objects.requireNonNull(breakdown, "breakdown");
                if (Double.isNaN(total) || total < 0 || total > 100) {
                    throw new IllegalArgumentException("total must be in [0,100]");
                }
            }
        }
    }

    public static QualityScore notApplicable() {
        return new QualityScore(QualityKind.NOT_APPLICABLE, null, null);
    }

    public static QualityScore invalid() {
        return new QualityScore(QualityKind.INVALID, null, null);
    }

    public static QualityScore provisional(double total, QualityScoreBreakdown breakdown) {
        return new QualityScore(QualityKind.PROVISIONAL, total, breakdown);
    }

    public static QualityScore finale(double total, QualityScoreBreakdown breakdown) {
        return new QualityScore(QualityKind.FINAL, total, breakdown);
    }

    /** Prefer {@link #kind()} == {@link QualityKind#PROVISIONAL}. */
    @Deprecated
    public boolean provisional() {
        return kind == QualityKind.PROVISIONAL;
    }

    public boolean isNumeric() {
        return total != null;
    }

    public String displayText() {
        return switch (kind) {
            case NOT_APPLICABLE -> "N/A — No scheduled sessions";
            case PROVISIONAL -> String.format("%.1f (provisional)", total);
            case FINAL -> String.format("%.1f", total);
            case INVALID -> "Invalid — hard constraint violations present";
        };
    }
}
