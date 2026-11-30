package com.smartslot.config;

import com.smartslot.exception.ConfigurationException;

import java.util.Objects;
import java.util.Optional;

/**
 * Immutable application configuration loaded from environment variables.
 * <p>
 * Application startup must remain possible when database credentials are absent.
 * Database access requires {@link #requireCompleteDatabaseConfig()}.
 */
public final class AppConfig {

    public static final String ENV_DB_URL = "SMARTSLOT_DB_URL";
    public static final String ENV_DB_USER = "SMARTSLOT_DB_USER";
    public static final String ENV_DB_PASSWORD = "SMARTSLOT_DB_PASSWORD";

    public static final String APP_NAME = "SmartSlot";
    public static final String APP_SUBTITLE = "Explainable Academic Scheduling Engine";
    public static final String APP_VERSION = "0.1.0-SNAPSHOT";

    public static final String DEFAULT_DB_URL =
            "jdbc:mysql://127.0.0.1:3306/smartslot_db"
                    + "?serverTimezone=Asia/Kolkata"
                    + "&characterEncoding=UTF-8";

    private final String databaseUrl;
    private final String databaseUser;
    private final Optional<String> databasePassword;

    private AppConfig(String databaseUrl, String databaseUser, Optional<String> databasePassword) {
        this.databaseUrl = Objects.requireNonNull(databaseUrl, "databaseUrl");
        this.databaseUser = Objects.requireNonNull(databaseUser, "databaseUser");
        this.databasePassword = Objects.requireNonNull(databasePassword, "databasePassword");
    }

    /**
     * Explicit factory for tests and programmatic wiring. Password may be empty.
     */
    public static AppConfig of(String databaseUrl, String databaseUser, String databasePassword) {
        // Preserve the password exactly as supplied, including leading/trailing whitespace.
        Optional<String> passwordOpt = (databasePassword == null || databasePassword.isBlank())
                ? Optional.empty()
                : Optional.of(databasePassword);
        return new AppConfig(
                firstNonBlank(databaseUrl, DEFAULT_DB_URL),
                firstNonBlank(databaseUser, "smartslot_app"),
                passwordOpt);
    }

    /**
     * Loads configuration from environment variables with safe defaults.
     * Missing password is allowed because no JDBC connection is opened at startup.
     */
    public static AppConfig fromEnvironment() {
        String url = firstNonBlank(System.getenv(ENV_DB_URL), DEFAULT_DB_URL);
        String user = firstNonBlank(System.getenv(ENV_DB_USER), "smartslot_app");
        String password = System.getenv(ENV_DB_PASSWORD);
        return of(url, user, password);
    }

    public String getDatabaseUrl() {
        return databaseUrl;
    }

    public String getDatabaseUser() {
        return databaseUser;
    }

    /**
     * Returns whether a database password is present without exposing its value.
     */
    public boolean hasDatabasePassword() {
        return databasePassword.isPresent();
    }

    /**
     * Returns true when connectivity prerequisites appear complete.
     * Presence of credentials does not imply a live connection was tested.
     */
    public boolean isDatabaseConfigComplete() {
        return !databaseUrl.isBlank()
                && !databaseUser.isBlank()
                && databasePassword.isPresent();
    }

    /**
     * Validates that database configuration is complete for JDBC access.
     */
    public AppConfig requireCompleteDatabaseConfig() {
        if (databaseUrl.isBlank()) {
            throw new ConfigurationException("SMARTSLOT_DB_URL is missing or blank.");
        }
        if (databaseUser.isBlank()) {
            throw new ConfigurationException("SMARTSLOT_DB_USER is missing or blank.");
        }
        if (databasePassword.isEmpty()) {
            throw new ConfigurationException(
                    "SMARTSLOT_DB_PASSWORD is missing. Configure it in the local environment; do not paste it into chat.");
        }
        if (!databaseUrl.contains("smartslot_db")) {
            throw new ConfigurationException("SMARTSLOT_DB_URL must target smartslot_db.");
        }
        String lower = databaseUrl.toLowerCase();
        if (lower.contains("usessl=false") || lower.contains("allowpublickeyretrieval=true")) {
            throw new ConfigurationException(
                    "SMARTSLOT_DB_URL must not disable TLS or enable allowPublicKeyRetrieval.");
        }
        return this;
    }

    /**
     * Password accessor for DataSource construction only. Never log the return value.
     */
    public String requireDatabasePassword() {
        return requireCompleteDatabaseConfig().databasePassword.orElseThrow();
    }

    @Override
    public String toString() {
        return "AppConfig{databaseUrl='" + databaseUrl
                + "', databaseUser='" + databaseUser
                + "', databasePasswordConfigured=" + databasePassword.isPresent()
                + "}";
    }

    private static String firstNonBlank(String primary, String fallback) {
        if (primary == null || primary.isBlank()) {
            return fallback;
        }
        return primary.trim();
    }
}
