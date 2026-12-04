package com.smartslot.config;

import com.smartslot.security.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Persists non-secret database settings as JSON under the per-user SmartSlot directory
 * and stores the password via {@link SecureCredentialStore}.
 */
public final class LocalDatabaseConfigRepository {

    public static final String CREDENTIAL_KEY = "database-password";
    public static final String SETTINGS_FILE_NAME = "database-settings.json";

    private static final Logger log = LoggerFactory.getLogger(LocalDatabaseConfigRepository.class);
    private static final Pattern HOST = Pattern.compile("\"host\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern PORT = Pattern.compile("\"port\"\\s*:\\s*(\\d+)");
    private static final Pattern DATABASE = Pattern.compile("\"database\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern USERNAME = Pattern.compile("\"username\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern PASSWORD_STORED = Pattern.compile("\"passwordStored\"\\s*:\\s*(true|false)");

    private final Path configDirectory;
    private final SecureCredentialStore credentialStore;

    public LocalDatabaseConfigRepository(Path configDirectory, SecureCredentialStore credentialStore) {
        this.configDirectory = Objects.requireNonNull(configDirectory, "configDirectory");
        this.credentialStore = Objects.requireNonNull(credentialStore, "credentialStore");
    }

    public static Path defaultConfigDirectory() {
        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData != null && !localAppData.isBlank()) {
            return Path.of(localAppData, "SmartSlot");
        }
        return Path.of(System.getProperty("user.home"), "AppData", "Local", "SmartSlot");
    }

    public Path configDirectory() {
        return configDirectory;
    }

    public SecureCredentialStore credentialStore() {
        return credentialStore;
    }

    public boolean secureStoreAvailable() {
        return credentialStore.isAvailable();
    }

    public Optional<PersistedDatabaseConfig> load() {
        Path settingsFile = configDirectory.resolve(SETTINGS_FILE_NAME);
        if (!Files.isRegularFile(settingsFile)) {
            return Optional.empty();
        }
        try {
            String json = Files.readString(settingsFile, StandardCharsets.UTF_8);
            DatabaseConnectionSettings settings = parseSettings(json);
            boolean passwordStoredFlag = parseBoolean(PASSWORD_STORED, json, false);
            if (!passwordStoredFlag) {
                log.info("Local database settings found but passwordStored=false");
                return Optional.of(new PersistedDatabaseConfig(settings, Optional.empty()));
            }
            if (!credentialStore.isAvailable()) {
                log.warn("Local settings reference a stored password but secure store is unavailable");
                return Optional.of(new PersistedDatabaseConfig(settings, Optional.empty()));
            }
            Optional<char[]> secret = credentialStore.retrieve(CREDENTIAL_KEY);
            if (secret.isEmpty()) {
                log.warn("Local settings reference a stored password but credential retrieval returned empty");
                return Optional.of(new PersistedDatabaseConfig(settings, Optional.empty()));
            }
            char[] passwordChars = secret.get();
            try {
                String password = new String(passwordChars);
                return Optional.of(new PersistedDatabaseConfig(settings, Optional.of(password)));
            } finally {
                Arrays.fill(passwordChars, '\0');
            }
        } catch (SecureCredentialStore.CredentialStoreException | IOException ex) {
            log.warn("Failed to load local database configuration: {}", ex.toString());
            return Optional.empty();
        }
    }

    /**
     * Validates shape and persists settings + DPAPI-protected password.
     * Does not open a JDBC connection; callers must test connectivity first.
     */
    public void save(DatabaseConnectionSettings settings, char[] password)
            throws SecureCredentialStore.CredentialStoreException, IOException {
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(password, "password");
        if (!settings.isValidShape()) {
            throw new IllegalArgumentException("Database settings must target smartslot_db with a valid host/port/user.");
        }
        if (password.length == 0) {
            throw new IllegalArgumentException("Database password is required.");
        }
        if (!credentialStore.isAvailable()) {
            throw new SecureCredentialStore.CredentialStoreException(
                    "Secure credential storage is unavailable; cannot save the database password.");
        }
        Files.createDirectories(configDirectory);
        credentialStore.store(CREDENTIAL_KEY, password);
        String json = """
                {
                  "version": 1,
                  "host": %s,
                  "port": %d,
                  "database": %s,
                  "username": %s,
                  "passwordStored": true,
                  "credentialMechanism": %s
                }
                """.formatted(
                jsonString(settings.host()),
                settings.port(),
                jsonString(settings.database()),
                jsonString(settings.username()),
                jsonString(credentialStore.mechanismDescription()));
        Path settingsFile = configDirectory.resolve(SETTINGS_FILE_NAME);
        Files.writeString(settingsFile, json, StandardCharsets.UTF_8);
        log.info("Saved local database settings under {} (passwordStored=true, mechanism={})",
                configDirectory, credentialStore.mechanismDescription());
    }

    public void clear() throws SecureCredentialStore.CredentialStoreException, IOException {
        Files.deleteIfExists(configDirectory.resolve(SETTINGS_FILE_NAME));
        credentialStore.delete(CREDENTIAL_KEY);
        log.info("Cleared local SmartSlot database configuration");
    }

    /**
     * Returns true when the settings file contains no plaintext password field.
     */
    public boolean settingsFileContainsNoPlaintextPassword() throws IOException {
        Path settingsFile = configDirectory.resolve(SETTINGS_FILE_NAME);
        if (!Files.isRegularFile(settingsFile)) {
            return true;
        }
        String json = Files.readString(settingsFile, StandardCharsets.UTF_8).toLowerCase();
        return !json.contains("\"password\"")
                && !json.contains("\"db_password\"")
                && !json.contains("\"databasepassword\"");
    }

    private static DatabaseConnectionSettings parseSettings(String json) {
        String host = firstGroup(HOST, json).orElse(DatabaseConnectionSettings.DEFAULT_HOST);
        int port = firstGroup(PORT, json).map(Integer::parseInt)
                .orElse(DatabaseConnectionSettings.DEFAULT_PORT);
        String database = firstGroup(DATABASE, json).orElse(DatabaseConnectionSettings.DEFAULT_DATABASE);
        String username = firstGroup(USERNAME, json).orElse(DatabaseConnectionSettings.DEFAULT_USERNAME);
        return new DatabaseConnectionSettings(host, port, database, username);
    }

    private static Optional<String> firstGroup(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return Optional.ofNullable(matcher.group(1));
        }
        return Optional.empty();
    }

    private static boolean parseBoolean(Pattern pattern, String text, boolean defaultValue) {
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return Boolean.parseBoolean(matcher.group(1));
        }
        return defaultValue;
    }

    private static String jsonString(String value) {
        String escaped = value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
        return "\"" + escaped + "\"";
    }

    public record PersistedDatabaseConfig(
            DatabaseConnectionSettings settings,
            Optional<String> password
    ) {
        public boolean isComplete() {
            return settings != null
                    && settings.isValidShape()
                    && password.isPresent()
                    && !password.get().isEmpty();
        }

        public AppConfig toAppConfig() {
            return settings.toAppConfig(password.orElse(null));
        }
    }

    /** Clears a password char array; shared helper for callers. */
    public static void clearPassword(char[] password) {
        PasswordHasher.clear(password);
    }
}
