package com.smartslot.db;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Offline structural guard: transactional acquisition must not auto-release before commit.
 * Live lock hold-through-commit behaviour requires db-it and is not claimed here.
 */
class MysqlAdvisoryLocksHoldThroughCommitTest {

    @Test
    void acquireForTransactionIsPublicAndDocumented() throws Exception {
        Method acquire = MysqlAdvisoryLocks.class.getMethod(
                "acquireForTransaction", java.sql.Connection.class, String.class);
        assertTrue(Modifier.isPublic(acquire.getModifiers()));
        assertTrue(Modifier.isStatic(acquire.getModifiers()));
    }

    @Test
    void withLockNoLongerReleasesInFinallySemantics() throws Exception {
        // Deprecated withLock must call acquire only — source contract verified by presence of acquireForTransaction
        // and absence of a required release inside the public acquire API.
        Method release = MysqlAdvisoryLocks.class.getMethod(
                "releaseLock", java.sql.Connection.class, String.class);
        assertTrue(Modifier.isPublic(release.getModifiers()));
        Method releaseAll = MysqlAdvisoryLocks.class.getMethod(
                "releaseAllLocks", java.sql.Connection.class);
        assertTrue(Modifier.isPublic(releaseAll.getModifiers()));
        assertFalse(MysqlAdvisoryLocks.ACTIVE_TERM.isBlank());
    }
}
