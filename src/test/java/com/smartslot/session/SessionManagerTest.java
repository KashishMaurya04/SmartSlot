package com.smartslot.session;

import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.model.enums.UserRole;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionManagerTest {

  @Test
  void initiallyUnauthenticated() {
    SessionManager sessions = new SessionManager();
    assertFalse(sessions.isAuthenticated());
    assertTrue(sessions.currentUser().isEmpty());
    assertEquals(0L, sessions.currentGeneration());
  }

  @Test
  void establish_setsUserAndIncrementsGeneration() {
    SessionManager sessions = new SessionManager();
    AuthenticatedUser user = sampleUser();
    long generation = sessions.establish(user);
    assertTrue(sessions.isAuthenticated());
    assertEquals(user, sessions.currentUser().orElseThrow());
    assertEquals(generation, sessions.currentGeneration());
    assertTrue(sessions.isCurrentGeneration(generation));
    assertEquals(1L, generation);
  }

  @Test
  void requireUser_failsWhenLoggedOut() {
    SessionManager sessions = new SessionManager();
    assertThrows(IllegalStateException.class, sessions::requireUser);
  }

  @Test
  void clear_logsOutAndBumpsGeneration() {
    SessionManager sessions = new SessionManager();
    long afterLogin = sessions.establish(sampleUser());
    long afterLogout = sessions.clear();
    assertFalse(sessions.isAuthenticated());
    assertEquals(afterLogin + 1, afterLogout);
    assertFalse(sessions.isCurrentGeneration(afterLogin));
    assertTrue(sessions.isCurrentGeneration(afterLogout));
  }

  private static AuthenticatedUser sampleUser() {
    return new AuthenticatedUser(1L, "admin", "Administrator", UserRole.ADMIN, Instant.parse("2026-01-01T00:00:00Z"));
  }
}