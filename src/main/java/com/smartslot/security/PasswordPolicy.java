package com.smartslot.security;

/**
 * Password policy for SmartSlot's password-only authentication system.
 * Passwords are never trimmed or silently truncated.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 15;
    public static final int MAX_LENGTH = 128;

    private PasswordPolicy() {
    }

    public static void validate(char[] password) {
        if (password == null) {
            throw new IllegalArgumentException("Password is required.");
        }
        if (password.length < MIN_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must be at least " + MIN_LENGTH + " characters.");
        }
        if (password.length > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must be at most " + MAX_LENGTH + " characters.");
        }
        boolean allWhitespace = true;
        for (char c : password) {
            if (!Character.isWhitespace(c)) {
                allWhitespace = false;
                break;
            }
        }
        if (allWhitespace) {
            throw new IllegalArgumentException("Password must not be only whitespace.");
        }
    }

    public static void validateUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }
        String trimmed = username.trim();
        if (trimmed.length() < 3 || trimmed.length() > 64) {
            throw new IllegalArgumentException("Username must be 3–64 characters.");
        }
        if (!trimmed.matches("[A-Za-z0-9._-]+")) {
            throw new IllegalArgumentException(
                    "Username may contain letters, digits, '.', '_' and '-' only.");
        }
    }

    public static void validateDisplayName(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("Display name is required.");
        }
        if (displayName.length() > 128) {
            throw new IllegalArgumentException("Display name must be at most 128 characters.");
        }
    }
}
