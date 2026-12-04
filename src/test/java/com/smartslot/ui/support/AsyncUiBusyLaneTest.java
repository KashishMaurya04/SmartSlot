package com.smartslot.ui.support;

import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.model.enums.UserRole;
import com.smartslot.session.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AsyncUiBusyLaneTest {

    @AfterEach
    void cleanup() {
        UiWorkers.cancelAll();
        UiWorkers.resumeAccepting();
    }

    @Test
    void separateLanes_allowParallelOperations() throws Exception {
        SessionManager sessions = new SessionManager();
        sessions.establish(new AuthenticatedUser(
                1L, "admin", "Administrator", UserRole.ADMIN, Instant.now()));
        UiWorkers.resumeAccepting();

        AtomicLong laneA = new AtomicLong(0L);
        AtomicLong laneB = new AtomicLong(0L);
        CountDownLatch started = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(2);
        AtomicBoolean collision = new AtomicBoolean(false);

        AsyncUi.run(sessions, laneA, () -> awaitAndReturn(started, release, "a"),
                v -> done.countDown(), msg -> {
                    collision.set(true);
                    done.countDown();
                }, null);

        AsyncUi.run(sessions, laneB, () -> awaitAndReturn(started, release, "b"),
                v -> done.countDown(), msg -> {
                    collision.set(true);
                    done.countDown();
                }, null);

        assertTrue(started.await(3, TimeUnit.SECONDS), "both lanes should start");
        release.countDown();
        assertTrue(done.await(3, TimeUnit.SECONDS));
        assertFalse(collision.get());
        assertEquals(0L, laneA.get());
        assertEquals(0L, laneB.get());
    }

    @Test
    void sameLane_rejectsDuplicateAndReleasesBusy() throws Exception {
        SessionManager sessions = new SessionManager();
        sessions.establish(new AuthenticatedUser(
                1L, "admin", "Administrator", UserRole.ADMIN, Instant.now()));
        UiWorkers.resumeAccepting();

        AtomicLong busy = new AtomicLong(0L);
        CountDownLatch hold = new CountDownLatch(1);
        CountDownLatch firstStarted = new CountDownLatch(1);
        CountDownLatch firstDone = new CountDownLatch(1);
        AtomicReference<String> rejected = new AtomicReference<>();

        AsyncUi.run(sessions, busy, () -> awaitAndReturn(firstStarted, hold, "ok"),
                v -> firstDone.countDown(), msg -> firstDone.countDown(), null);

        assertTrue(firstStarted.await(3, TimeUnit.SECONDS));
        AsyncUi.run(sessions, busy, () -> "nope",
                v -> {
                },
                rejected::set,
                null);
        assertEquals("Another operation is already in progress.", rejected.get());

        hold.countDown();
        assertTrue(firstDone.await(3, TimeUnit.SECONDS));
        assertEquals(0L, busy.get(), "busy flag must release after completion");
    }

    private static String awaitAndReturn(CountDownLatch started, CountDownLatch gate, String value) {
        started.countDown();
        try {
            if (!gate.await(3, TimeUnit.SECONDS)) {
                throw new IllegalStateException("gate timeout");
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
        return value;
    }
}
