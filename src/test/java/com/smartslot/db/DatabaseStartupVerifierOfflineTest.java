package com.smartslot.db;

import com.smartslot.config.AppConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class DatabaseStartupVerifierOfflineTest {

    @Test
    void incompleteConfig_failsWithoutOpeningConnection() {
        AppConfig config = AppConfig.of(AppConfig.DEFAULT_DB_URL, "smartslot_app", null);
        DatabaseStartupVerifier.StartupVerificationResult result = DatabaseStartupVerifier.verify(config);
        assertFalse(result.healthy());
        assertEquals(
                DatabaseStartupVerifier.StartupFailureKind.CONFIGURATION_INCOMPLETE,
                result.failureKind());
        assertNull(result.health());
    }

    @Test
    void requiredBaseTables_matchApprovedSchemaCount() {
        assertEquals(16, DatabaseStartupVerifier.REQUIRED_BASE_TABLES.size());
    }
}
