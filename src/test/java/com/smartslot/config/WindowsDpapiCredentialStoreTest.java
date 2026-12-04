package com.smartslot.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@EnabledOnOs(OS.WINDOWS)
class WindowsDpapiCredentialStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void roundTrip_preservesExactPasswordBytes() throws Exception {
        WindowsDpapiCredentialStore store = new WindowsDpapiCredentialStore(tempDir);
        assumeTrue(store.isAvailable(), "DPAPI must be available on this Windows host");

        char[] password = "  dpapi-secret-value  ".toCharArray();
        store.store("database-password", password);

        Optional<char[]> loaded = store.retrieve("database-password");
        assertTrue(loaded.isPresent());
        assertEquals("  dpapi-secret-value  ", new String(loaded.get()));
        Arrays.fill(loaded.get(), '\0');
        Arrays.fill(password, '\0');
    }
}
