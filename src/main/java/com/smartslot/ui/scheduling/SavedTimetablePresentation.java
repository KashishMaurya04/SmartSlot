package com.smartslot.ui.scheduling;

import com.smartslot.service.TimetableSchedulingService.SavedTimetableSummary;
import com.smartslot.service.support.TimetableLabelFormatter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Pure formatting helpers for Saved Timetables (unit-testable without Swing). */
public final class SavedTimetablePresentation {

    private static final DateTimeFormatter CREATED =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private SavedTimetablePresentation() {
    }

    /** Preferred shape: {@code Draft v3 · DRAFT · ID 212} (no duplicated version token). */
    public static String formatSummaryLabel(SavedTimetableSummary summary) {
        return TimetableLabelFormatter.formatSummary(summary);
    }

    public static String algorithmLabel(String stored) {
        if (stored == null || stored.isBlank()) {
            return "—";
        }
        return switch (stored.trim().toUpperCase()) {
            case "GREEDY" -> "Greedy";
            case "BACKTRACKING" -> "Backtracking";
            default -> stored;
        };
    }

    public static String formatCreated(LocalDateTime createdAt) {
        if (createdAt == null) {
            return "—";
        }
        return CREATED.format(createdAt);
    }

    public static String createdTooltip(LocalDateTime createdAt) {
        if (createdAt == null) {
            return null;
        }
        return createdAt.toString();
    }
}
