package com.smartslot.it;

import com.smartslot.db.AcceptedBaselines;
import com.smartslot.db.DatabaseHealthCheck;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.it.support.DatasetModeContext;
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
    private static DatasetModeContext.Session session;
    private static Map<String, Integer> baselineCounts;
    private static Map<String, String> baselineFingerprints;

    @BeforeAll
    static void setUp() {
        IntegrationDbSupport.requireLiveItMode();
        factory = IntegrationDbSupport.factory();
        session = DatasetModeContext.ensureInitialized(factory);
        baselineCounts = Map.copyOf(session.expectedCounts());
        baselineFingerprints = session.mode() == DatasetModeContext.Mode.MANAGED
                ? Map.copyOf(session.managedSnapshot().fingerprints())
                : IntegrationDbSupport.academicFingerprints(factory);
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
    void schema_hasExactlySixteenTablesMatchingActiveModeBaseline() {
        assertEquals(16, baselineCounts.size());
        Map<String, Integer> live = IntegrationDbSupport.tableCounts(factory);
        assertEquals(baselineCounts, live);
        int total = IntegrationDbSupport.totalRecords(live);
        assertEquals(session.expectedTotal(), total);

        if (session.mode() == DatasetModeContext.Mode.REFERENCE_PHASE3) {
            assertEquals(IntegrationDbSupport.EXPECTED_BASELINE, baselineCounts);
            assertEquals(
                    IntegrationDbSupport.AcceptedBaseline.PHASE3_POST_BOOTSTRAP,
                    IntegrationDbSupport.resolveSupportedBaseline(baselineCounts));
            assertEquals(688, IntegrationDbSupport.EXPECTED_TOTAL_RECORDS);
        } else {
            assertEquals(DatasetModeContext.Mode.MANAGED, session.mode());
            // Strict constants remain documentation of the reference baseline.
            assertEquals(688, AcceptedBaselines.PHASE3_TOTAL);
            assertEquals(688, IntegrationDbSupport.EXPECTED_TOTAL_RECORDS);
        }
    }

    @Test
    @Order(3)
    void academicFingerprints_areStableAgainstPreTestCapture() {
        Map<String, String> again = IntegrationDbSupport.academicFingerprints(factory);
        assertEquals(16, again.size());
        assertEquals(baselineFingerprints, again);
        IntegrationDbSupport.assertBaselineUnchanged(factory);
    }

    static Map<String, Integer> capturedBaselineCounts() {
        return baselineCounts;
    }

    static Map<String, String> capturedFingerprints() {
        return baselineFingerprints;
    }
}
