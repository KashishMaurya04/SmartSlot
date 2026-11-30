package com.smartslot.model.enums;

public enum SubstitutionStatus {
    SUGGESTED,
    ACCEPTED,
    REJECTED,
    CANCELLED;

    public static SubstitutionStatus fromDatabase(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("SubstitutionStatus value is required.");
        }
        return SubstitutionStatus.valueOf(value.trim());
    }
}
