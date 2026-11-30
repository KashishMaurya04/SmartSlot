package com.smartslot.model.enums;

public enum TermStatus {
    PLANNED,
    ACTIVE,
    CLOSED;

    public static TermStatus fromDatabase(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("TermStatus value is required.");
        }
        return TermStatus.valueOf(value.trim());
    }
}
