package com.smartslot.model.enums;

public enum RoomType {
    CLASSROOM,
    LABORATORY;

    public static RoomType fromDatabase(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("RoomType value is required.");
        }
        return RoomType.valueOf(value.trim());
    }
}
