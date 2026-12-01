package com.smartslot.db;

import com.smartslot.it.IntegrationDbSupport;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Offline regression for explicitly supported Phase 2 / Phase 3 database baselines.
 * Lives outside {@code com.smartslot.it} so Surefire includes it (IT package is excluded).
 * Does not connect to MySQL and must not derive expectations from live observations.
 */
class AcceptedBaselineDefinitionTest {

    @Test
    void phase2PreBootstrap_expects687WithZeroUsers() {
        Map<String, Integer> baseline = IntegrationDbSupport.PHASE2_PRE_BOOTSTRAP_BASELINE;
        assertEquals(0, baseline.get("users"));
        assertEquals(16, baseline.size());
        assertEquals(687, IntegrationDbSupport.PHASE2_PRE_BOOTSTRAP_TOTAL);
        assertEquals(687, IntegrationDbSupport.totalRecords(baseline));
        assertEquals(
                IntegrationDbSupport.AcceptedBaseline.PHASE2_PRE_BOOTSTRAP,
                IntegrationDbSupport.resolveSupportedBaseline(baseline));
    }

    @Test
    void phase3PostBootstrap_expects688WithOneUser() {
        Map<String, Integer> baseline = IntegrationDbSupport.PHASE3_POST_BOOTSTRAP_BASELINE;
        assertEquals(1, baseline.get("users"));
        assertEquals(16, baseline.size());
        assertEquals(688, IntegrationDbSupport.PHASE3_POST_BOOTSTRAP_TOTAL);
        assertEquals(688, IntegrationDbSupport.EXPECTED_TOTAL_RECORDS);
        assertEquals(IntegrationDbSupport.PHASE3_POST_BOOTSTRAP_BASELINE, IntegrationDbSupport.EXPECTED_BASELINE);
        assertEquals(
                IntegrationDbSupport.AcceptedBaseline.PHASE3_POST_BOOTSTRAP,
                IntegrationDbSupport.resolveSupportedBaseline(baseline));
    }

    @Test
    void academicSeedCounts_areIdenticalAcrossSupportedBaselines() {
        for (String table : IntegrationDbSupport.TABLE_ORDER) {
            if ("users".equals(table)) {
                continue;
            }
            assertEquals(
                    IntegrationDbSupport.PHASE2_PRE_BOOTSTRAP_BASELINE.get(table),
                    IntegrationDbSupport.PHASE3_POST_BOOTSTRAP_BASELINE.get(table),
                    table);
        }
    }

    @Test
    void unexpectedUserCount_isRejected() {
        Map<String, Integer> twoUsers = new HashMap<>(IntegrationDbSupport.PHASE3_POST_BOOTSTRAP_BASELINE);
        twoUsers.put("users", 2);
        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> IntegrationDbSupport.resolveSupportedBaseline(twoUsers));
        assertTrue(ex.getMessage().contains("Unsupported database baseline"));
    }

    @Test
    void unexpectedAcademicCount_isRejected() {
        Map<String, Integer> drifted = new HashMap<>(IntegrationDbSupport.PHASE3_POST_BOOTSTRAP_BASELINE);
        drifted.put("departments", 99);
        assertThrows(
                IllegalStateException.class,
                () -> IntegrationDbSupport.resolveSupportedBaseline(drifted));
    }

    @Test
    void leakedOperationalFixture_isRejected() {
        Map<String, Integer> leaked = new HashMap<>(IntegrationDbSupport.PHASE3_POST_BOOTSTRAP_BASELINE);
        leaked.put("timetables", 1);
        assertThrows(
                IllegalStateException.class,
                () -> IntegrationDbSupport.resolveSupportedBaseline(leaked));
    }

    @Test
    void arbitraryObservedTotal_isNotSilentlyAccepted() {
        Map<String, Integer> arbitrary = new HashMap<>(IntegrationDbSupport.PHASE2_PRE_BOOTSTRAP_BASELINE);
        arbitrary.put("faculty_leaves", 6); // total becomes 688 coincidentally if users stay 0
        assertEquals(688, IntegrationDbSupport.totalRecords(arbitrary));
        assertThrows(
                IllegalStateException.class,
                () -> IntegrationDbSupport.resolveSupportedBaseline(arbitrary));
    }

    @Test
    void leakedItUsernamePattern_isDetected() {
        assertTrue(IntegrationDbSupport.looksLikeLeakedItUsername("it_auth_ABCDEF"));
        assertTrue(IntegrationDbSupport.looksLikeLeakedItUsername("IT_dup_fixture"));
        assertFalse(IntegrationDbSupport.looksLikeLeakedItUsername("admin"));
        assertFalse(IntegrationDbSupport.looksLikeLeakedItUsername(null));
    }
}
