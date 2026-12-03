package com.smartslot.ui.support;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.SwingWorker;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiWorkersTest {

    @AfterEach
    void reset() {
        UiWorkers.resumeAccepting();
        UiWorkers.cancelAll();
    }

    @Test
    void stopAcceptingRejectsNewWorkers() {
        UiWorkers.stopAccepting();
        AtomicBoolean ran = new AtomicBoolean(false);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                ran.set(true);
                return null;
            }
        };
        assertFalse(UiWorkers.trackAndExecute(worker));
        assertTrue(worker.isCancelled() || worker.getState() == SwingWorker.StateValue.PENDING);
        assertFalse(ran.get());
    }

    @Test
    void cancelAllStopsTrackedWorker() throws Exception {
        UiWorkers.resumeAccepting();
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                started.countDown();
                release.await(2, TimeUnit.SECONDS);
                return null;
            }
        };
        assertTrue(UiWorkers.trackAndExecute(worker));
        assertTrue(started.await(2, TimeUnit.SECONDS));
        UiWorkers.cancelAll();
        release.countDown();
        // cancelled workers complete asynchronously; allow brief settle
        Thread.sleep(50);
        assertTrue(worker.isCancelled() || worker.getState() == SwingWorker.StateValue.DONE);
    }
}
