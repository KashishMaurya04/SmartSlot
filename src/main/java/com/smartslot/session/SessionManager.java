package com.smartslot.session;

import com.smartslot.dto.AuthenticatedUser;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Local desktop application session state (not a server token).
 * Thread-safe for EDT + background worker coordination.
 */
public final class SessionManager {

    private final AtomicReference<AuthenticatedUser> current = new AtomicReference<>();
    private final AtomicLong generation = new AtomicLong(0L);

    public boolean isAuthenticated() {
        return current.get() != null;
    }

    public Optional<AuthenticatedUser> currentUser() {
        return Optional.ofNullable(current.get());
    }

    public AuthenticatedUser requireUser() {
        AuthenticatedUser user = current.get();
        if (user == null) {
            throw new IllegalStateException("No authenticated session.");
        }
        return user;
    }

    public long establish(AuthenticatedUser user) {
        Objects.requireNonNull(user, "user");
        current.set(user);
        return generation.incrementAndGet();
    }

    public long clear() {
        current.set(null);
        return generation.incrementAndGet();
    }

    /** Generation token used to ignore stale background callbacks after logout. */
    public long currentGeneration() {
        return generation.get();
    }

    public boolean isCurrentGeneration(long expected) {
        return generation.get() == expected;
    }
}
