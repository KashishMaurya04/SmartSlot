package com.smartslot.model.enums;

public enum LeaveStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED;

    public static LeaveStatus fromDatabase(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("LeaveStatus value is required.");
        }
        return LeaveStatus.valueOf(value.trim());
    }
}
