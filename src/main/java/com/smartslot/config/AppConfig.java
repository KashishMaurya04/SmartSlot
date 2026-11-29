package com.smartslot.config;

import java.util.Objects;
import java.util.Optional;

/**
 * Immutable application configuration loaded from environment variables.
 * <p>
 * Phase 1 does not connect to MySQL at startup. Database settings are exposed
 * for later phases and for validation of configuration contracts.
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
     * Loads configuration from environment variables with safe defaults.
     * Missing password is allowed in Phase 1 because no JDBC connection is opened.
     */
    public static AppConfig fromEnvironment() {
        String url = firstNonBlank(System.getenv(ENV_DB_URL), DEFAULT_DB_URL);
        String user = firstNonBlank(System.getenv(ENV_DB_USER), "smartslot_app");
        String password = System.getenv(ENV_DB_PASSWORD);
        Optional<String> passwordOpt = (password == null || password.isBlank())
                ? Optional.empty()
                : Optional.of(password);
        return new AppConfig(url, user, passwordOpt);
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
     * Returns true when Phase 2+ connectivity prerequisites appear complete.
     * Presence of credentials does not imply a live connection was tested.
     */
    public boolean isDatabaseConfigComplete() {
        return !databaseUrl.isBlank()
                && !databaseUser.isBlank()
                && databasePassword.isPresent();
    }

    private static String firstNonBlank(String primary, String fallback) {
        if (primary == null || primary.isBlank()) {
            return fallback;
        }
        return primary.trim();
    }
}
