package com.smartslot.security;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;

/**
 * PBKDF2-HMAC-SHA256 password hashing with versioned self-describing encodings.
 * <p>
 * Format: {@code pbkdf2-sha256$<version>$<iterations>$<saltB64>$<keyB64>}
 * <p>
 * Default production iterations: {@value #DEFAULT_ITERATIONS}. Tests may inject a lower count.
 * Does not claim all JVM password copies can be erased from memory.
 */
public final class PasswordHasher {

    public static final String ALGORITHM_ID = "pbkdf2-sha256";
    public static final int FORMAT_VERSION = 1;
    public static final int DEFAULT_ITERATIONS = 600_000;
    public static final int SALT_BYTES = 16;
    public static final int KEY_BYTES = 32;
    public static final int MIN_ITERATIONS = 10_000;
    public static final int MAX_ITERATIONS = 2_000_000;

    private final int iterations;
    private final SecureRandom secureRandom;
    private volatile String dummyEncodedHash;

    public PasswordHasher() {
        this(DEFAULT_ITERATIONS, new SecureRandom());
    }

    public PasswordHasher(int iterations) {
        this(iterations, new SecureRandom());
    }

    public PasswordHasher(int iterations, SecureRandom secureRandom) {
        if (iterations < MIN_ITERATIONS || iterations > MAX_ITERATIONS) {
            throw new IllegalArgumentException(
                    "iterations must be between " + MIN_ITERATIONS + " and " + MAX_ITERATIONS);
        }
        this.iterations = iterations;
        this.secureRandom = Objects.requireNonNull(secureRandom, "secureRandom");
    }

    public int getIterations() {
        return iterations;
    }

    public String hash(char[] password) {
        Objects.requireNonNull(password, "password");
        if (password.length == 0) {
            throw new IllegalArgumentException("password must not be empty");
        }
        byte[] salt = new byte[SALT_BYTES];
        secureRandom.nextBytes(salt);
        byte[] derived = derive(password, salt, iterations);
        try {
            return encode(FORMAT_VERSION, iterations, salt, derived);
        } finally {
            Arrays.fill(derived, (byte) 0);
            Arrays.fill(salt, (byte) 0);
        }
    }

    public boolean matches(char[] password, String encodedHash) {
        Objects.requireNonNull(password, "password");
        ParsedHash parsed = parse(encodedHash);
        byte[] actual = derive(password, parsed.salt(), parsed.iterations());
        try {
            return MessageDigest.isEqual(actual, parsed.derivedKey());
        } finally {
            Arrays.fill(actual, (byte) 0);
            Arrays.fill(parsed.salt(), (byte) 0);
            Arrays.fill(parsed.derivedKey(), (byte) 0);
        }
    }

    /**
     * Performs verification work against a disposable hash so missing-user paths
     * spend similar CPU to real verification. Result is always {@code false}.
     */
    public boolean matchesDummy(char[] password) {
        matches(password, dummyHash());
        return false;
    }

    private String dummyHash() {
        String existing = dummyEncodedHash;
        if (existing != null) {
            return existing;
        }
        synchronized (this) {
            if (dummyEncodedHash == null) {
                char[] seed = {'d', 'u', 'm', 'm', 'y', '-', 'c', 'a', 'l', 'i', 'b', 'r', 'a', 't', 'e'};
                try {
                    dummyEncodedHash = hash(seed);
                } finally {
                    clear(seed);
                }
            }
            return dummyEncodedHash;
        }
    }

    public static ParsedHash parse(String encodedHash) {
        if (encodedHash == null || encodedHash.isBlank()) {
            throw new IllegalArgumentException("password hash is required");
        }
        String[] parts = encodedHash.trim().split("\\$");
        if (parts.length != 5) {
            throw new IllegalArgumentException("malformed password hash encoding");
        }
        if (!ALGORITHM_ID.equalsIgnoreCase(parts[0])) {
            throw new IllegalArgumentException("unsupported password hash algorithm");
        }
        int version;
        int iters;
        try {
            version = Integer.parseInt(parts[1]);
            iters = Integer.parseInt(parts[2]);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("malformed password hash parameters", ex);
        }
        if (version != FORMAT_VERSION) {
            throw new IllegalArgumentException("unsupported password hash version: " + version);
        }
        if (iters < MIN_ITERATIONS || iters > MAX_ITERATIONS) {
            throw new IllegalArgumentException("password hash iteration count out of bounds");
        }
        byte[] salt;
        byte[] key;
        try {
            salt = Base64.getDecoder().decode(parts[3]);
            key = Base64.getDecoder().decode(parts[4]);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("malformed password hash binary fields", ex);
        }
        if (salt.length != SALT_BYTES || key.length != KEY_BYTES) {
            Arrays.fill(salt, (byte) 0);
            Arrays.fill(key, (byte) 0);
            throw new IllegalArgumentException("invalid password hash salt or key length");
        }
        return new ParsedHash(version, iters, salt, key);
    }

    private static String encode(int version, int iterations, byte[] salt, byte[] key) {
        return ALGORITHM_ID
                + "$" + version
                + "$" + iterations
                + "$" + Base64.getEncoder().withoutPadding().encodeToString(salt)
                + "$" + Base64.getEncoder().withoutPadding().encodeToString(key);
    }

    private static byte[] derive(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_BYTES * 8);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to derive password hash.", ex);
        } finally {
            spec.clearPassword();
        }
    }

    public record ParsedHash(int version, int iterations, byte[] salt, byte[] derivedKey) {
        @Override
        public String toString() {
            return "ParsedHash{version=" + version + ", iterations=" + iterations
                    + ", saltBytes=" + salt.length + ", keyBytes=" + derivedKey.length + "}";
        }
    }

    /** Clears a password char buffer in place when the caller no longer needs it. */
    public static void clear(char[] password) {
        if (password != null) {
            Arrays.fill(password, '\0');
        }
    }

    public static boolean looksLikeSupportedEncoding(String value) {
        if (value == null) {
            return false;
        }
        String lower = value.toLowerCase(Locale.ROOT);
        return lower.startsWith(ALGORITHM_ID + "$");
    }
}
