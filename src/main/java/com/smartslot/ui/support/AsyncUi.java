package com.smartslot.ui.support;

import com.smartslot.session.SessionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.SwingWorker;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Background work helper that ignores stale session generations and registers workers for shutdown.
 * <p>
 * The busy flag is cleared <em>before</em> success/failure callbacks so a completion
 * handler may safely start another AsyncUi operation (e.g. reload after save).
 */
public final class AsyncUi {

    private static final Logger log = LoggerFactory.getLogger(AsyncUi.class);

    private AsyncUi() {
    }

    public static <T> void run(
            SessionManager sessions,
            AtomicLong busyFlag,
            Supplier<T> background,
            Consumer<T> onSuccess,
            Consumer<String> onFailure,
            Runnable onFinally) {
        Objects.requireNonNull(sessions, "sessions");
        Objects.requireNonNull(background, "background");
        if (!UiWorkers.isAccepting()) {
            if (onFailure != null) {
                onFailure.accept("The application is shutting down.");
            }
            return;
        }
        if (busyFlag != null && !busyFlag.compareAndSet(0L, 1L)) {
            if (onFailure != null) {
                onFailure.accept("Another operation is already in progress.");
            }
            return;
        }
        long generation = sessions.currentGeneration();
        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override
            protected T doInBackground() {
                return background.get();
            }

            @Override
            protected void done() {
                boolean stale = !sessions.isCurrentGeneration(generation) || isCancelled();
                if (busyFlag != null) {
                    busyFlag.set(0L);
                }
                try {
                    if (stale) {
                        return;
                    }
                    onSuccess.accept(get());
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    String message = cause.getMessage() == null
                            ? "The operation failed."
                            : cause.getMessage();
                    log.warn("Background UI operation failed: {}", message);
                    if (!stale && sessions.isCurrentGeneration(generation) && onFailure != null) {
                        onFailure.accept(message);
                    }
                } finally {
                    if (onFinally != null && sessions.isCurrentGeneration(generation)) {
                        onFinally.run();
                    }
                }
            }
        };
        if (!UiWorkers.trackAndExecute(worker)) {
            if (busyFlag != null) {
                busyFlag.set(0L);
            }
            if (onFailure != null) {
                onFailure.accept("The application is shutting down.");
            }
        }
    }
}
