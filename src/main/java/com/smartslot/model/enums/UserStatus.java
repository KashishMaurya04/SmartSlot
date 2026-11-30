package com.smartslot.model.enums;

public enum UserStatus {
    ACTIVE,
    DISABLED;

    public static UserStatus fromDatabase(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("UserStatus value is required.");
        }
        return UserStatus.valueOf(value.trim());
    }
}
