package com.smartslot.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Optional;

/**
 * Deterministic database configuration resolution.
 * <p>
 * Precedence:
 * <ol>
 *   <li>If any {@code SMARTSLOT_DB_*} environment variable is present → environment only
 *       (no silent merge/fallback to the local store, even when incomplete/invalid).</li>
 *   <li>Else if a complete local persistent configuration exists → local store.</li>
 *   <li>Else → missing / incomplete.</li>
 * </ol>
 */
public final class AppConfigResolver {

    private static final Logger log = LoggerFactory.getLogger(AppConfigResolver.class);

    private final EnvironmentAccessor environment;
    private final LocalDatabaseConfigRepository localRepository;

    public AppConfigResolver(EnvironmentAccessor environment, LocalDatabaseConfigRepository localRepository) {
        this.environment = Objects.requireNonNull(environment, "environment");
        this.localRepository = Objects.requireNonNull(localRepository, "localRepository");
    }

    public static AppConfigResolver createDefault() {
        PathSecureStores stores = PathSecureStores.createDefault();
        return new AppConfigResolver(EnvironmentAccessor.system(), stores.repository());
    }

    public LocalDatabaseConfigRepository localRepository() {
        return localRepository;
    }

    public ResolvedAppConfig resolve() {
        boolean envUrl = isPresent(environment.get(AppConfig.ENV_DB_URL));
        boolean envUser = isPresent(environment.get(AppConfig.ENV_DB_USER));
        boolean envPassword = isPresent(environment.get(AppConfig.ENV_DB_PASSWORD));
        boolean explicitEnvironment = envUrl || envUser || envPassword;

        if (explicitEnvironment) {
            AppConfig fromEnv = AppConfig.of(
                    environment.get(AppConfig.ENV_DB_URL),
                    environment.get(AppConfig.ENV_DB_USER),
                    environment.get(AppConfig.ENV_DB_PASSWORD));
            log.info(
                    "Resolved database config from environment (urlSet={} userSet={} passwordSet={} complete={})",
                    envUrl,
                    envUser,
                    envPassword && fromEnv.hasDatabasePassword(),
                    fromEnv.isDatabaseConfigComplete());
            return new ResolvedAppConfig(
                    fromEnv,
                    ConfigSource.ENVIRONMENT,
                    "Loaded from SMARTSLOT_DB_* environment variables");
        }

        Optional<LocalDatabaseConfigRepository.PersistedDatabaseConfig> local = localRepository.load();
        if (local.isPresent() && local.get().isComplete()) {
            log.info("Resolved database config from local persistent store (passwordStored=true)");
            return new ResolvedAppConfig(
                    local.get().toAppConfig(),
                    ConfigSource.LOCAL_PERSISTENT,
                    "Loaded from " + localRepository.configDirectory());
        }

        if (local.isPresent()) {
            log.info("Local database settings found but incomplete (password missing or store unavailable)");
            return new ResolvedAppConfig(
                    local.get().toAppConfig(),
                    ConfigSource.LOCAL_PERSISTENT,
                    "Local settings incomplete — password missing or secure store unavailable");
        }

        log.info("No environment or local database configuration available");
        return ResolvedAppConfig.missing(
                "Database configuration is missing. Complete the one-time database setup.");
    }

    private static boolean isPresent(String value) {
        // Presence means the variable exists in the environment map.
        // Empty string still counts as explicit (do not fall back to local store).
        return value != null;
    }

    /**
     * Helper for constructing the default Windows-backed repository.
     */
    public record PathSecureStores(LocalDatabaseConfigRepository repository) {
        public static PathSecureStores createDefault() {
            var dir = LocalDatabaseConfigRepository.defaultConfigDirectory();
            SecureCredentialStore store = new WindowsDpapiCredentialStore(dir.resolve("secrets"));
            if (!store.isAvailable()) {
                store = new InMemoryCredentialStore(false);
            }
            return new PathSecureStores(new LocalDatabaseConfigRepository(dir, store));
        }
    }
}
