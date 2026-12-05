package com.smartslot.service.support;

import com.smartslot.model.enums.TimetableStatus;
import com.smartslot.service.TimetableSchedulingService.SavedTimetableSummary;

import java.util.Locale;
import java.util.Objects;

/**
 * Presentation labels for saved timetables that avoid duplicating an embedded version token
 * (e.g. name already {@code Draft v3}).
 */
public final class TimetableLabelFormatter {

    private TimetableLabelFormatter() {
    }

    public static String formatSummary(SavedTimetableSummary summary) {
        Objects.requireNonNull(summary, "summary");
        return format(summary.name(), summary.versionNumber(), summary.status(), summary.timetableId());
    }

    public static String format(String name, int versionNumber, TimetableStatus status, long timetableId) {
        String base = name == null || name.isBlank() ? "Timetable" : name.trim();
        String verToken = "v" + versionNumber;
        String titled = containsVersionToken(base, verToken) ? base : (base + " " + verToken);
        String statusLabel = status == null ? "UNKNOWN" : status.name();
        return titled + " · " + statusLabel + " · ID " + timetableId;
    }

    public static boolean containsVersionToken(String name, String verToken) {
        if (name == null || verToken == null) {
            return false;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        String token = verToken.toLowerCase(Locale.ROOT);
        int idx = lower.indexOf(token);
        while (idx >= 0) {
            boolean startOk = idx == 0 || !Character.isLetterOrDigit(lower.charAt(idx - 1));
            int end = idx + token.length();
            boolean endOk = end >= lower.length() || !Character.isLetterOrDigit(lower.charAt(end));
            if (startOk && endOk) {
                return true;
            }
            idx = lower.indexOf(token, idx + 1);
        }
        return false;
    }
}
