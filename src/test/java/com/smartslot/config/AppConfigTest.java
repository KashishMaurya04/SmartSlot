package com.smartslot.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigTest {

    @Test
    void fromEnvironment_usesDocumentedDefaultsWhenEnvMissing() {
        Assumptions.assumeTrue(isBlank(System.getenv(AppConfig.ENV_DB_URL)),
                "SMARTSLOT_DB_URL is set in this environment; default URL assertion skipped");
        Assumptions.assumeTrue(isBlank(System.getenv(AppConfig.ENV_DB_USER)),
                "SMARTSLOT_DB_USER is set in this environment; default user assertion skipped");

        AppConfig config = AppConfig.fromEnvironment();

        assertEquals(AppConfig.DEFAULT_DB_URL, config.getDatabaseUrl());
        assertEquals("smartslot_app", config.getDatabaseUser());
    }

    @Test
    void fromEnvironment_treatsBlankPasswordAsAbsent() {
        Assumptions.assumeTrue(isBlank(System.getenv(AppConfig.ENV_DB_PASSWORD)),
                "SMARTSLOT_DB_PASSWORD is set in this environment; blank-password assertion skipped");

        AppConfig config = AppConfig.fromEnvironment();

        assertFalse(config.hasDatabasePassword());
        assertFalse(config.isDatabaseConfigComplete());
    }

    @Test
    void fromEnvironment_doesNotThrowWhenEnvAbsent() {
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

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
