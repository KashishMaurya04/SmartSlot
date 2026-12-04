package com.smartslot.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalDatabaseConfigRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void saveAndLoad_preservesExactPasswordWhitespace() throws Exception {
        InMemoryCredentialStore store = new InMemoryCredentialStore();
        LocalDatabaseConfigRepository repo = new LocalDatabaseConfigRepository(tempDir, store);
        String exact = "  keep-spaces  ";
        repo.save(DatabaseConnectionSettings.defaults(), exact.toCharArray());

        Optional<LocalDatabaseConfigRepository.PersistedDatabaseConfig> loaded = repo.load();
        assertTrue(loaded.isPresent());
        assertTrue(loaded.get().isComplete());
        assertEquals(exact, loaded.get().password().orElseThrow());
        assertTrue(repo.settingsFileContainsNoPlaintextPassword());
        String json = Files.readString(tempDir.resolve(LocalDatabaseConfigRepository.SETTINGS_FILE_NAME));
        assertFalse(json.contains(exact.trim()));
        assertFalse(json.toLowerCase().contains("\"password\":"));
    }

    @Test
    void save_rejectedWhenSecureStoreUnavailable() {
        LocalDatabaseConfigRepository repo =
                new LocalDatabaseConfigRepository(tempDir, new InMemoryCredentialStore(false));
        assertThrows(SecureCredentialStore.CredentialStoreException.class,
                () -> repo.save(DatabaseConnectionSettings.defaults(), "x".toCharArray()));
    }

    @Test
    void retrieveFailure_returnsIncompleteRatherThanThrowing() throws Exception {
        SecureCredentialStore failing = new SecureCredentialStore() {
            @Override
            public boolean isAvailable() {
                return true;
            }

            @Override
            public String mechanismDescription() {
                return "failing";
            }

            @Override
            public void store(String logicalKey, char[] password) {
            }

            @Override
            public Optional<char[]> retrieve(String logicalKey) throws CredentialStoreException {
                throw new CredentialStoreException("retrieval failed");
            }

            @Override
            public void delete(String logicalKey) {
            }
        };
        LocalDatabaseConfigRepository repo = new LocalDatabaseConfigRepository(tempDir, failing);
        // Seed settings file without going through failing store retrieve path on save:
        InMemoryCredentialStore ok = new InMemoryCredentialStore();
        LocalDatabaseConfigRepository seed = new LocalDatabaseConfigRepository(tempDir, ok);
        seed.save(DatabaseConnectionSettings.defaults(), "seed".toCharArray());

        Optional<LocalDatabaseConfigRepository.PersistedDatabaseConfig> loaded = repo.load();
        assertTrue(loaded.isEmpty() || !loaded.get().isComplete());
    }

    @Test
    void jdbcUrl_targetsApprovedDatabase() {
        DatabaseConnectionSettings settings = DatabaseConnectionSettings.defaults();
        assertTrue(settings.toJdbcUrl().contains("smartslot_db"));
        assertTrue(settings.toJdbcUrl().contains("127.0.0.1:3306"));
        assertFalse(settings.toJdbcUrl().toLowerCase().contains("usessl=false"));
    }
}
