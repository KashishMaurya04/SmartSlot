package com.smartslot.model.enums;

public enum LeaveType {
    FULL_DAY,
    PARTIAL_DAY;

    public static LeaveType fromDatabase(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("LeaveType value is required.");
        }
        return LeaveType.valueOf(value.trim());
    }
}
