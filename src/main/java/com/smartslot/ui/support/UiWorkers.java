package com.smartslot.ui.support;

import javax.swing.SwingWorker;
import java.beans.PropertyChangeListener;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tracks application-owned {@link SwingWorker} instances for cancellation on logout/shutdown.
 * Does not replace Swing's shared worker pool; it only cancels work this app started.
 */
public final class UiWorkers {

    private static final Set<SwingWorker<?, ?>> ACTIVE = ConcurrentHashMap.newKeySet();
    private static final AtomicBoolean accepting = new AtomicBoolean(true);

    private UiWorkers() {
    }

    public static void resumeAccepting() {
        accepting.set(true);
    }

    public static void stopAccepting() {
        accepting.set(false);
    }

    public static boolean isAccepting() {
        return accepting.get();
    }

    /**
     * Registers a worker and executes it when the app is accepting work.
     * @return {@code true} if executed, {@code false} if rejected because shutdown/logout stopped accepting
     */
    public static boolean trackAndExecute(SwingWorker<?, ?> worker) {
        Objects.requireNonNull(worker, "worker");
        if (!accepting.get()) {
            worker.cancel(true);
            return false;
        }
        PropertyChangeListener listener = evt -> {
            if ("state".equals(evt.getPropertyName())
                    && SwingWorker.StateValue.DONE.equals(evt.getNewValue())) {
                ACTIVE.remove(worker);
            }
        };
        worker.addPropertyChangeListener(listener);
        ACTIVE.add(worker);
        if (!accepting.get()) {
            ACTIVE.remove(worker);
            worker.removePropertyChangeListener(listener);
            worker.cancel(true);
            return false;
        }
        worker.execute();
        return true;
    }

    public static void cancelAll() {
        for (SwingWorker<?, ?> worker : ACTIVE) {
            worker.cancel(true);
        }
        ACTIVE.clear();
    }

    /** Test seam: number of tracked in-flight workers. */
    static int trackedCount() {
        return ACTIVE.size();
    }
}
