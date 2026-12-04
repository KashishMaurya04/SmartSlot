package com.smartslot.scheduler.model;

/** Cooperative cancellation flag checked inside solver loops. */
public final class CancellationToken {

    private volatile boolean cancelled;

    public void cancel() {
        cancelled = true;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void throwIfCancelled() {
        if (cancelled) {
            throw new CancellationException();
        }
    }

    public static final class CancellationException extends RuntimeException {
        public CancellationException() {
            super("Scheduling cancelled.");
        }
    }
}
