package com.smartslot.model.enums;

public enum UserRole {
    ADMIN;

    public static UserRole fromDatabase(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("UserRole value is required.");
        }
        return UserRole.valueOf(value.trim());
    }
}
