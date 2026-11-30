package com.smartslot.model.enums;

public enum TimetableStatus {
    DRAFT,
    ACTIVE,
    ARCHIVED;

    public static TimetableStatus fromDatabase(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("TimetableStatus value is required.");
        }
        return TimetableStatus.valueOf(value.trim());
    }
}
