package com.smartslot.app;

import com.smartslot.session.SessionManager;
import com.smartslot.session.WorkingTermContext;
import com.smartslot.ui.support.UiWorkers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationLifecycleTest {

    @AfterEach
    void reset() {
        UiWorkers.resumeAccepting();
        UiWorkers.cancelAll();
    }

    @Test
    void prepareForReloginClearsSessionAndResumesWorkers() {
        SessionManager sessions = new SessionManager();
        WorkingTermContext terms = new WorkingTermContext();
        sessions.establish(new com.smartslot.dto.AuthenticatedUser(
                1L, "admin", "Admin", com.smartslot.model.enums.UserRole.ADMIN, java.time.Instant.now()));
        assertTrue(sessions.isAuthenticated());

        ApplicationLifecycle.prepareForRelogin(sessions, terms);

        assertFalse(sessions.isAuthenticated());
        assertTrue(UiWorkers.isAccepting());
    }
}
