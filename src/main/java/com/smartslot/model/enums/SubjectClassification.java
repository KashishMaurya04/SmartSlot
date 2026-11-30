package com.smartslot.model.enums;

public enum SubjectClassification {
    THEORY,
    PRACTICAL;

    public static SubjectClassification fromDatabase(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("SubjectClassification value is required.");
        }
        return SubjectClassification.valueOf(value.trim());
    }
}
