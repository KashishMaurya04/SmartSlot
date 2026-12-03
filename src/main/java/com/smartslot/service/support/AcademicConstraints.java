package com.smartslot.service.support;

import com.smartslot.exception.ValidationException;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Schema-aligned length and format checks for Phase 4 academic fields.
 */
public final class AcademicConstraints {

    public static final int YEAR_MAX = 16;
    public static final int TERM_NAME_MAX = 64;
    public static final int CODE_MAX = 32;
    public static final int NAME_MAX = 128;
    public static final int PROGRAMME_MAX = 128;
    public static final int EMAIL_MAX = 255;

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private AcademicConstraints() {
    }

    public static String requireText(String value, String field, int maxLen) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " is required.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLen) {
            throw new ValidationException(field + " must be at most " + maxLen + " characters.");
        }
        return trimmed;
    }

    public static String optionalText(String value, String field, int maxLen) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLen) {
            throw new ValidationException(field + " must be at most " + maxLen + " characters.");
        }
        return trimmed;
    }

    public static String optionalEmail(String value) {
        String email = optionalText(value, "Email", EMAIL_MAX);
        if (email != null && !EMAIL.matcher(email).matches()) {
            throw new ValidationException("Email format is invalid.");
        }
        return email;
    }

    public static String normalizeCode(String value, String field) {
        String code = requireText(value, field, CODE_MAX);
        return code.toUpperCase();
    }

    public static int requirePositive(Integer value, String field) {
        if (value == null || value <= 0) {
            throw new ValidationException(field + " must be a positive number.");
        }
        return value;
    }

    public static Integer optionalPositive(Integer value, String field) {
        if (value == null) {
            return null;
        }
        if (value <= 0) {
            throw new ValidationException(field + " must be positive when supplied.");
        }
        return value;
    }

    public static int requireRange(int value, int min, int max, String field) {
        if (value < min || value > max) {
            throw new ValidationException(field + " must be between " + min + " and " + max + ".");
        }
        return value;
    }

    public static <T> T requireNonNull(T value, String field) {
        return Objects.requireNonNull(value, field + " is required.");
    }
}
