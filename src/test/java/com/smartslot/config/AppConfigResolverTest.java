package com.smartslot.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigResolverTest {

    @TempDir
    Path tempDir;

    @Test
    void missingConfiguration_whenNoEnvAndNoLocalStore() {
        MapEnvironment env = new MapEnvironment();
        LocalDatabaseConfigRepository repo =
                new LocalDatabaseConfigRepository(tempDir, new InMemoryCredentialStore());
        AppConfigResolver resolver = new AppConfigResolver(env, repo);

        ResolvedAppConfig resolved = resolver.resolve();

        assertEquals(ConfigSource.MISSING, resolved.source());
        assertFalse(resolved.isComplete());
    }

    @Test
    void environmentOverridesLocalStore_evenWhenIncomplete() throws Exception {
        InMemoryCredentialStore store = new InMemoryCredentialStore();
        LocalDatabaseConfigRepository repo = new LocalDatabaseConfigRepository(tempDir, store);
        char[] password = "local-secret-value".toCharArray();
        repo.save(DatabaseConnectionSettings.defaults(), password);

        MapEnvironment env = new MapEnvironment();
        env.put(AppConfig.ENV_DB_URL, AppConfig.DEFAULT_DB_URL);
        // Password intentionally absent → incomplete environment mode; must NOT fall back.

        AppConfigResolver resolver = new AppConfigResolver(env, repo);
        ResolvedAppConfig resolved = resolver.resolve();

        assertEquals(ConfigSource.ENVIRONMENT, resolved.source());
        assertFalse(resolved.isComplete());
        assertFalse(resolved.config().hasDatabasePassword());
    }

    @Test
    void validEnvironmentConfiguration_isPreferred() {
        MapEnvironment env = new MapEnvironment();
        env.put(AppConfig.ENV_DB_URL, AppConfig.DEFAULT_DB_URL);
        env.put(AppConfig.ENV_DB_USER, "smartslot_app");
        env.put(AppConfig.ENV_DB_PASSWORD, "env-secret");

        LocalDatabaseConfigRepository repo =
                new LocalDatabaseConfigRepository(tempDir, new InMemoryCredentialStore());
        AppConfigResolver resolver = new AppConfigResolver(env, repo);

        ResolvedAppConfig resolved = resolver.resolve();
        assertEquals(ConfigSource.ENVIRONMENT, resolved.source());
        assertTrue(resolved.isComplete());
        assertEquals("env-secret", resolved.config().requireDatabasePassword());
    }

    @Test
    void persistentConfigurationLoadedWhenEnvAbsent() throws Exception {
        InMemoryCredentialStore store = new InMemoryCredentialStore();
        LocalDatabaseConfigRepository repo = new LocalDatabaseConfigRepository(tempDir, store);
        String exact = "  spaced-secret  ";
        repo.save(DatabaseConnectionSettings.defaults(), exact.toCharArray());

        AppConfigResolver resolver = new AppConfigResolver(new MapEnvironment(), repo);
        ResolvedAppConfig resolved = resolver.resolve();

        assertEquals(ConfigSource.LOCAL_PERSISTENT, resolved.source());
        assertTrue(resolved.isComplete());
        assertEquals(exact, resolved.config().requireDatabasePassword());
    }

    @Test
    void incompleteExplicitEmptyPassword_doesNotFallBack() throws Exception {
        InMemoryCredentialStore store = new InMemoryCredentialStore();
        LocalDatabaseConfigRepository repo = new LocalDatabaseConfigRepository(tempDir, store);
        repo.save(DatabaseConnectionSettings.defaults(), "local-only".toCharArray());

        MapEnvironment env = new MapEnvironment();
        env.put(AppConfig.ENV_DB_PASSWORD, "");

        ResolvedAppConfig resolved = new AppConfigResolver(env, repo).resolve();
        assertEquals(ConfigSource.ENVIRONMENT, resolved.source());
        assertFalse(resolved.isComplete());
    }

    private static final class MapEnvironment implements EnvironmentAccessor {
        private final Map<String, String> values = new HashMap<>();

        void put(String key, String value) {
            values.put(key, value);
        }

        @Override
        public String get(String name) {
            return values.get(name);
        }
    }
}
