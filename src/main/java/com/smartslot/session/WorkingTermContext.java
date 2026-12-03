package com.smartslot.session;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Administrator-selected working academic term for the current desktop session.
 * Distinct from persisted {@code TermStatus} and from calendar dates.
 */
public final class WorkingTermContext {

    private final AtomicReference<Long> selectedTermId = new AtomicReference<>();

    public void clear() {
        selectedTermId.set(null);
    }

    public void select(Long termId) {
        selectedTermId.set(termId);
    }

    public Optional<Long> getSelectedTermId() {
        return Optional.ofNullable(selectedTermId.get());
    }
}
