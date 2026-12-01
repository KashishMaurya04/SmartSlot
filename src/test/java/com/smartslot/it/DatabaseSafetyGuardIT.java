package com.smartslot.it;

import com.smartslot.db.DatabaseHealthCheck;
import com.smartslot.db.PersistenceFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DatabaseSafetyGuardIT {

    private static PersistenceFactory factory;
    private static Map<String, Integer> baselineCounts;
    private static Map<String, String> baselineFingerprints;

    @BeforeAll
    static void setUp() {
        IntegrationDbSupport.requireLiveItMode();
        factory = IntegrationDbSupport.factory();
        IntegrationDbSupport.assertSafeDatabase(factory);
        baselineCounts = IntegrationDbSupport.tableCounts(factory);
        baselineFingerprints = IntegrationDbSupport.academicFingerprints(factory);
    }

    @Test
    @Order(1)
    void healthCheck_confirmsRuntimeIdentity() {
        DatabaseHealthCheck.DatabaseHealthReport health = factory.getHealthCheck().check();
        assertTrue(health.selectOneSucceeded());
        assertEquals("smartslot_db", health.databaseName());
        assertTrue(health.authenticatedAccount().startsWith("smartslot_app@"));
        assertTrue(health.serverVersion().startsWith("26."));
        assertTrue(health.isHealthy());
    }

    @Test
    @Order(2)
    void schema_hasExactlySixteenTablesMatchingBaseline() {
        assertEquals(16, baselineCounts.size());
        assertEquals(IntegrationDbSupport.EXPECTED_BASELINE, baselineCounts);
        assertEquals(
                IntegrationDbSupport.AcceptedBaseline.PHASE3_POST_BOOTSTRAP,
                IntegrationDbSupport.resolveSupportedBaseline(baselineCounts));
        int total = IntegrationDbSupport.totalRecords(baselineCounts);
        assertEquals(IntegrationDbSupport.EXPECTED_TOTAL_RECORDS, total);
        assertEquals(688, IntegrationDbSupport.EXPECTED_TOTAL_RECORDS);
    }

    @Test
    @Order(3)
    void academicFingerprints_areStable() {
        Map<String, String> again = IntegrationDbSupport.academicFingerprints(factory);
        assertEquals(baselineFingerprints, again);
    }

    static Map<String, Integer> capturedBaselineCounts() {
        return baselineCounts;
    }

    static Map<String, String> capturedFingerprints() {
        return baselineFingerprints;
    }
}
