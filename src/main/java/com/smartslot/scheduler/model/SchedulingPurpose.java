package com.smartslot.scheduler.model;

/** Explicit reason a timetable is being generated. */
public enum SchedulingPurpose {
    CURRENT_DRAFT,
    FUTURE_PLANNING,
    EXPIRED_TERM_DEMONSTRATION;

    /** Human-readable label for Swing combo boxes and reports. */
    public String displayLabel() {
        return switch (this) {
            case CURRENT_DRAFT -> "Current term draft";
            case FUTURE_PLANNING -> "Future planning";
            case EXPIRED_TERM_DEMONSTRATION -> "Expired-term demonstration";
        };
    }
}
