package com.smartslot.service.support;

import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.exception.AuthorizationException;
import com.smartslot.model.enums.UserRole;
import com.smartslot.session.SessionManager;

import java.util.Objects;

public final class SessionGuard {

    private SessionGuard() {
    }

    public static AuthenticatedUser requireAdministrator(SessionManager sessions) {
        Objects.requireNonNull(sessions, "sessions");
        AuthenticatedUser user = sessions.currentUser()
                .orElseThrow(() -> new AuthorizationException("Sign in as an administrator to continue."));
        if (user.getRole() != UserRole.ADMIN) {
            throw new AuthorizationException("Administrator privileges are required.");
        }
        return user;
    }
}
