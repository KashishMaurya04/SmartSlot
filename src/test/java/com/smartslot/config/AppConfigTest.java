package com.smartslot.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigTest {

    @Test
    void fromEnvironment_resolvesUrlAndUserDeterministically() {
        AppConfig config = AppConfig.fromEnvironment();
        String envUrl = System.getenv(AppConfig.ENV_DB_URL);
        String envUser = System.getenv(AppConfig.ENV_DB_USER);

        if (isBlank(envUrl)) {
            assertEquals(AppConfig.DEFAULT_DB_URL, config.getDatabaseUrl());
        } else {
            assertEquals(envUrl.trim(), config.getDatabaseUrl());
        }

        if (isBlank(envUser)) {
            assertEquals("smartslot_app", config.getDatabaseUser());
        } else {
            assertEquals(envUser.trim(), config.getDatabaseUser());
        }
        assertTrue(config.getDatabaseUrl().contains("smartslot_db"));
    }

    @Test
    void fromEnvironment_passwordPresenceMatchesEnvironmentWithoutExposingValue() {
        AppConfig config = AppConfig.fromEnvironment();
        String envPassword = System.getenv(AppConfig.ENV_DB_PASSWORD);
        boolean expectConfigured = envPassword != null && !envPassword.isBlank();
        assertEquals(expectConfigured, config.hasDatabasePassword());
        assertFalse(config.toString().toLowerCase().contains("password="));
        if (expectConfigured) {
            assertFalse(config.toString().contains(envPassword));
        }
    }

    @Test
    void fromEnvironment_doesNotThrowWhenEnvAbsentOrPresent() {
        AppConfig config = AppConfig.fromEnvironment();
        assertTrue(config.getDatabaseUrl().contains("smartslot_db"));
        assertFalse(config.getDatabaseUser().isBlank());
    }

    @Test
    void defaultUrl_targetsLocalSmartSlotDatabase() {
        assertTrue(AppConfig.DEFAULT_DB_URL.contains("127.0.0.1:3306"));
        assertTrue(AppConfig.DEFAULT_DB_URL.contains("smartslot_db"));
        assertTrue(AppConfig.DEFAULT_DB_URL.contains("serverTimezone=Asia/Kolkata"));
        assertTrue(AppConfig.DEFAULT_DB_URL.contains("characterEncoding=UTF-8"));
    }

    @Test
    void defaultUrl_doesNotDisableTlsOrEnablePublicKeyRetrieval() {
        String url = AppConfig.DEFAULT_DB_URL.toLowerCase();
        assertFalse(url.contains("usessl=false"));
        assertFalse(url.contains("allowpublickeyretrieval=true"));
    }

    @Test
    void applicationMetadata_isStableForPhase1() {
        assertEquals("SmartSlot", AppConfig.APP_NAME);
        assertEquals("Explainable Academic Scheduling Engine", AppConfig.APP_SUBTITLE);
        assertEquals("0.1.0-SNAPSHOT", AppConfig.APP_VERSION);
    }

    @Test
    void of_supportsDeterministicInjectedConfiguration() {
        AppConfig config = AppConfig.of(AppConfig.DEFAULT_DB_URL, "smartslot_app", null);
        assertFalse(config.hasDatabasePassword());
        assertFalse(config.isDatabaseConfigComplete());
        assertEquals(AppConfig.DEFAULT_DB_URL, config.getDatabaseUrl());
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
