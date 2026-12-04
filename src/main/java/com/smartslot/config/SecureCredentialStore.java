package com.smartslot.config;

import java.util.Optional;

/**
 * OS-backed secret storage for the database password.
 * Implementations must never log or expose plaintext credentials.
 */
public interface SecureCredentialStore {

    /** Whether this store can persist and retrieve secrets on the current platform. */
    boolean isAvailable();

    /** Human-readable description of the protection mechanism (for UI/docs). */
    String mechanismDescription();

    /**
     * Stores the password exactly as supplied (including whitespace).
     * Replaces any previously stored secret for the given logical key.
     */
    void store(String logicalKey, char[] password) throws CredentialStoreException;

    /**
     * Retrieves the stored password for the logical key.
     * Caller must clear the returned char array when finished.
     */
    Optional<char[]> retrieve(String logicalKey) throws CredentialStoreException;

    /** Removes the secret if present. */
    void delete(String logicalKey) throws CredentialStoreException;

    final class CredentialStoreException extends Exception {
        public CredentialStoreException(String message) {
            super(message);
        }

        public CredentialStoreException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
