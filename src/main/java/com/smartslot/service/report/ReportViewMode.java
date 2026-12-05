package com.smartslot.service.report;

/** Timetable report resource perspective. */
public enum ReportViewMode {
    BATCH("By batch"),
    FACULTY("By faculty"),
    ROOM("By room");

    private final String label;

    ReportViewMode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
