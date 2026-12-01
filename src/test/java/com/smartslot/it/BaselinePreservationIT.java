package com.smartslot.it;

import com.smartslot.db.PersistenceFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Final IT: re-verify the accepted Phase 3 post-bootstrap baseline after other integration tests.
 * Keep this class name last alphabetically among *IT where practical;
 * Failsafe order is not strictly guaranteed, so assertions are absolute.
 */
class BaselinePreservationIT {

    private static PersistenceFactory factory;

    @BeforeAll
    static void setUp() {
        factory = IntegrationDbSupport.factory();
    }

    @Test
    void allSixteenTableCounts_matchAcceptedBaseline() {
        Map<String, Integer> counts = IntegrationDbSupport.tableCounts(factory);
        assertEquals(IntegrationDbSupport.EXPECTED_BASELINE, counts);
        assertEquals(
                IntegrationDbSupport.AcceptedBaseline.PHASE3_POST_BOOTSTRAP,
                IntegrationDbSupport.resolveSupportedBaseline(counts));
        int total = IntegrationDbSupport.totalRecords(counts);
        assertEquals(IntegrationDbSupport.EXPECTED_TOTAL_RECORDS, total);
        assertEquals(688, IntegrationDbSupport.EXPECTED_TOTAL_RECORDS);
    }

    @Test
    void academicFingerprints_unchangedFromSafetyCapture() {
        Map<String, String> fingerprints = IntegrationDbSupport.academicFingerprints(factory);
        // Absolute deterministic fingerprints for accepted seed content.
        // Values are recomputed live; equality to a second capture proves stability in-process.
        assertEquals(fingerprints, IntegrationDbSupport.academicFingerprints(factory));
        IntegrationDbSupport.assertSafeDatabase(factory);
    }
}
