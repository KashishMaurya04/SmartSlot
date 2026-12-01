package com.smartslot.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    private PasswordHasher hasher;

    @BeforeEach
    void setUp() {
        hasher = new PasswordHasher(PasswordHasher.MIN_ITERATIONS, new SecureRandom());
    }

    @Test
    void hashAndMatches_roundTrip() {
        char[] password = "valid-pass-15chars".toCharArray();
        try {
            String encoded = hasher.hash(password);
            assertTrue(PasswordHasher.looksLikeSupportedEncoding(encoded));
            assertTrue(hasher.matches(password, encoded));
        } finally {
            PasswordHasher.clear(password);
        }
    }

    @Test
    void matches_rejectsWrongPassword() {
        char[] password = "valid-pass-15chars".toCharArray();
        char[] other = "other-pass-15chars".toCharArray();
        try {
            String encoded = hasher.hash(password);
            assertFalse(hasher.matches(other, encoded));
        } finally {
            PasswordHasher.clear(password);
            PasswordHasher.clear(other);
        }
    }

    @Test
    void hash_usesUniqueSalts() {
        char[] password = "valid-pass-15chars".toCharArray();
        try {
            String first = hasher.hash(password);
            String second = hasher.hash(password);
            assertNotEquals(first, second);
            assertTrue(hasher.matches(password, first));
            assertTrue(hasher.matches(password, second));
        } finally {
            PasswordHasher.clear(password);
        }
    }

    @Test
    void parse_extractsVersionAndIterations() {
        char[] password = "valid-pass-15chars".toCharArray();
        try {
            String encoded = hasher.hash(password);
            PasswordHasher.ParsedHash parsed = PasswordHasher.parse(encoded);
            assertEquals(PasswordHasher.FORMAT_VERSION, parsed.version());
            assertEquals(PasswordHasher.MIN_ITERATIONS, parsed.iterations());
            assertEquals(PasswordHasher.SALT_BYTES, parsed.salt().length);
            assertEquals(PasswordHasher.KEY_BYTES, parsed.derivedKey().length);
        } finally {
            PasswordHasher.clear(password);
        }
    }

    @Test
    void parse_rejectsMalformedEncoding() {
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.parse("not-a-hash"));
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.parse(""));
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.parse(null));
    }

    @Test
    void parse_rejectsUnsupportedAlgorithm() {
        assertThrows(IllegalArgumentException.class, () ->
                PasswordHasher.parse("bcrypt$1$10000$salt$hash"));
    }

    @Test
    void parse_rejectsUnsupportedVersion() {
        String blob = PasswordHasher.ALGORITHM_ID + "$99$10000$AAAAAAAAAAAAAAAAAAAAAA$AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.parse(blob));
    }

    @Test
    void parse_rejectsIterationCountBelowMinimum() {
        String blob = PasswordHasher.ALGORITHM_ID + "$1$999$salt$hash";
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.parse(blob));
    }

    @Test
    void matches_preservesWhitespaceInPassword() {
        char[] spaced = "  secret-pass-15+ ".toCharArray();
        try {
            String encoded = hasher.hash(spaced);
            assertTrue(hasher.matches(spaced, encoded));
            char[] trimmed = "secret-pass-15+".toCharArray();
            try {
                assertFalse(hasher.matches(trimmed, encoded));
            } finally {
                PasswordHasher.clear(trimmed);
            }
        } finally {
            PasswordHasher.clear(spaced);
        }
    }

    @Test
    void hash_acceptsSixtyFourCharacterPassphrase() {
        char[] longPass = ("x".repeat(64)).toCharArray();
        try {
            String encoded = hasher.hash(longPass);
            assertTrue(hasher.matches(longPass, encoded));
        } finally {
            PasswordHasher.clear(longPass);
        }
    }

    @Test
    void matchesDummy_alwaysFalseYetRunsWork() {
        char[] password = "valid-pass-15chars".toCharArray();
        try {
            assertFalse(hasher.matchesDummy(password));
        } finally {
            PasswordHasher.clear(password);
        }
    }

    @Test
    void clear_zeroesBuffer() {
        char[] password = "valid-pass-15chars".toCharArray();
        PasswordHasher.clear(password);
        assertTrue(Arrays.equals(password, new char[password.length]));
    }

    @Test
    void constructor_rejectsIterationsBelowMinimum() {
        assertThrows(IllegalArgumentException.class, () -> new PasswordHasher(9_999));
    }
}