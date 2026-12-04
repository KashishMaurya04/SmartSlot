package com.smartslot.config;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Test double for {@link SecureCredentialStore}. Not for production use.
 */
public final class InMemoryCredentialStore implements SecureCredentialStore {

    private final Map<String, char[]> secrets = new ConcurrentHashMap<>();
    private final boolean available;

    public InMemoryCredentialStore() {
        this(true);
    }

    public InMemoryCredentialStore(boolean available) {
        this.available = available;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    @Override
    public String mechanismDescription() {
        return available ? "In-memory test store" : "Unavailable test store";
    }

    @Override
    public void store(String logicalKey, char[] password) throws CredentialStoreException {
        if (!available) {
            throw new CredentialStoreException("Credential store unavailable");
        }
        char[] copy = Arrays.copyOf(password, password.length);
        char[] previous = secrets.put(logicalKey, copy);
        if (previous != null) {
            Arrays.fill(previous, '\0');
        }
    }

    @Override
    public Optional<char[]> retrieve(String logicalKey) throws CredentialStoreException {
        if (!available) {
            throw new CredentialStoreException("Credential store unavailable");
        }
        char[] stored = secrets.get(logicalKey);
        if (stored == null) {
            return Optional.empty();
        }
        return Optional.of(Arrays.copyOf(stored, stored.length));
    }

    @Override
    public void delete(String logicalKey) {
        char[] removed = secrets.remove(logicalKey);
        if (removed != null) {
            Arrays.fill(removed, '\0');
        }
    }
}
