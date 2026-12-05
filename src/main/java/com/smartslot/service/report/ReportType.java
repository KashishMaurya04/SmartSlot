package com.smartslot.service.report;

/** Supported read-only report kinds for the Reports workspace. */
public enum ReportType {
    TIMETABLE("Timetable report"),
    FACULTY_WORKLOAD("Faculty workload report"),
    ROOM_UTILIZATION("Room utilization report"),
    ALGORITHM_PERFORMANCE("Algorithm performance report"),
    CONFLICT_QUALITY("Conflict and quality report"),
    LEAVE_SUBSTITUTION("Leave and substitution report");

    private final String displayName;

    ReportType(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
