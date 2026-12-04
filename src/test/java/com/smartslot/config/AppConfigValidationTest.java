package com.smartslot.config;

import com.smartslot.exception.ConfigurationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigValidationTest {

    @Test
    void of_acceptsCompleteConfiguration() {
        AppConfig config = AppConfig.of(AppConfig.DEFAULT_DB_URL, "smartslot_app", "secret-value");
        assertTrue(config.isDatabaseConfigComplete());
        assertDoesNotThrow(config::requireCompleteDatabaseConfig);
        assertEquals("secret-value", config.requireDatabasePassword());
    }

    @Test
    void requireComplete_failsWhenPasswordMissing() {
        AppConfig config = AppConfig.of(AppConfig.DEFAULT_DB_URL, "smartslot_app", null);
        ConfigurationException ex = assertThrows(ConfigurationException.class, config::requireCompleteDatabaseConfig);
        assertTrue(ex.getMessage().toLowerCase().contains("password"));
        assertFalse(ex.getMessage().toLowerCase().contains("secret"));
    }

    @Test
    void requireComplete_rejectsWrongDatabaseName() {
        AppConfig config = AppConfig.of(
                "jdbc:mysql://127.0.0.1:3306/other_db", "smartslot_app", "x");
        ConfigurationException ex = assertThrows(ConfigurationException.class, config::requireCompleteDatabaseConfig);
        assertTrue(ex.getMessage().contains("smartslot_db"));
    }

    @Test
    void requireComplete_rejectsTlsBypassFlags() {
        AppConfig disableTls = AppConfig.of(
                "jdbc:mysql://127.0.0.1:3306/smartslot_db?useSSL=false", "smartslot_app", "x");
        assertThrows(ConfigurationException.class, disableTls::requireCompleteDatabaseConfig);

        AppConfig publicKey = AppConfig.of(
                "jdbc:mysql://127.0.0.1:3306/smartslot_db?allowPublicKeyRetrieval=true",
                "smartslot_app",
                "x");
        assertThrows(ConfigurationException.class, publicKey::requireCompleteDatabaseConfig);
    }

    @Test
    void toString_neverExposesPassword() {
        AppConfig config = AppConfig.of(AppConfig.DEFAULT_DB_URL, "smartslot_app", "super-secret-password");
        String text = config.toString();
        assertFalse(text.contains("super-secret-password"));
        assertTrue(text.contains("databasePasswordConfigured=true"));
    }

    @Test
    void of_preservesExactPasswordIncludingWhitespace() {
        String exactPassword = "  secret-value  ";
        AppConfig config = AppConfig.of(AppConfig.DEFAULT_DB_URL, "smartslot_app", exactPassword);
        assertEquals(exactPassword, config.requireDatabasePassword());
    }
}
