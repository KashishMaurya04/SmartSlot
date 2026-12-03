package com.smartslot.app;

import com.smartslot.session.SessionManager;
import com.smartslot.session.WorkingTermContext;
import com.smartslot.ui.support.UiWorkers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.SwingUtilities;
import java.awt.Window;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Idempotent desktop shutdown: stop workers, clear session, dispose windows, then exit the JVM.
 * Ordinary logout must call {@link #prepareForRelogin()} instead of {@link #shutdown(int)}.
 */
public final class ApplicationLifecycle {

    private static final Logger log = LoggerFactory.getLogger(ApplicationLifecycle.class);
    private static final AtomicBoolean shutDown = new AtomicBoolean(false);

    private ApplicationLifecycle() {
    }

    /** Cancel in-flight UI workers and allow new ones for the next login screen. */
    public static void prepareForRelogin(SessionManager sessions, WorkingTermContext workingTerm) {
        UiWorkers.stopAccepting();
        UiWorkers.cancelAll();
        if (sessions != null) {
            sessions.clear();
        }
        if (workingTerm != null) {
            workingTerm.clear();
        }
        UiWorkers.resumeAccepting();
    }

    /**
     * Full application exit. Safe to call multiple times. Runs window disposal on the EDT when needed.
     */
    public static void shutdown(ApplicationContext context, int status) {
        if (!shutDown.compareAndSet(false, true)) {
            return;
        }
        log.info("Shutting down SmartSlot (status={})", status);
        UiWorkers.stopAccepting();
        UiWorkers.cancelAll();
        if (context != null) {
            try {
                context.getSessionManager().clear();
            } catch (RuntimeException ignored) {
                // still exit
            }
            try {
                context.getWorkingTermContext().clear();
            } catch (RuntimeException ignored) {
                // still exit
            }
        }
        Runnable disposeAll = () -> {
            for (Window window : Window.getWindows()) {
                try {
                    window.setVisible(false);
                    window.dispose();
                } catch (RuntimeException ignored) {
                    // continue disposing others
                }
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            disposeAll.run();
            System.exit(status);
        } else {
            try {
                SwingUtilities.invokeAndWait(disposeAll);
            } catch (Exception ex) {
                log.warn("Window disposal during shutdown failed: {}", ex.toString());
            }
            System.exit(status);
        }
    }
}
