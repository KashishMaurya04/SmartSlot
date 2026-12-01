package com.smartslot.dto;

import com.smartslot.model.enums.UserRole;

import java.time.Instant;
import java.util.Objects;

/** Safe authenticated principal — never includes password hashes. */
public final class AuthenticatedUser {

    private final long userId;
    private final String username;
    private final String displayName;
    private final UserRole role;
    private final Instant authenticatedAt;

    public AuthenticatedUser(
            long userId,
            String username,
            String displayName,
            UserRole role,
            Instant authenticatedAt) {
        this.userId = userId;
        this.username = Objects.requireNonNull(username, "username");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.role = Objects.requireNonNull(role, "role");
        this.authenticatedAt = Objects.requireNonNull(authenticatedAt, "authenticatedAt");
    }

    public long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public UserRole getRole() {
        return role;
    }

    public Instant getAuthenticatedAt() {
        return authenticatedAt;
    }

    @Override
    public String toString() {
        return "AuthenticatedUser{userId=" + userId
                + ", username='" + username + '\''
                + ", role=" + role
                + ", authenticatedAt=" + authenticatedAt
                + '}';
    }
}
