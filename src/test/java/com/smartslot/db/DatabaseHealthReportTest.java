package com.smartslot.db;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseHealthReportTest {

    @Test
    void isHealthy_requiresSmartSlotDatabaseAndRuntimeAccount() {
        assertTrue(new DatabaseHealthCheck.DatabaseHealthReport(
                true, "smartslot_db", "smartslot_app@localhost", "26.10.0").isHealthy());

        assertFalse(new DatabaseHealthCheck.DatabaseHealthReport(
                true, "mysql", "smartslot_app@localhost", "26.10.0").isHealthy());

        assertFalse(new DatabaseHealthCheck.DatabaseHealthReport(
                true, "smartslot_db", "root@localhost", "26.10.0").isHealthy());

        assertFalse(new DatabaseHealthCheck.DatabaseHealthReport(
                false, "smartslot_db", "smartslot_app@localhost", "26.10.0").isHealthy());
    }
}
