package com.smartslot.db;

import com.smartslot.it.IntegrationDbSupport;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Offline regression: managed-dataset mode must not silently activate from arbitrary counts.
 * Live Mode B capture/compare helpers are documented for Failsafe; this locks Mode A expectations.
 */
class ManagedDatasetModeTest {

    @Test
    void referenceMode_remainsStrictPhase3() {
        assertEquals(688, IntegrationDbSupport.EXPECTED_TOTAL_RECORDS);
        assertEquals(1, IntegrationDbSupport.EXPECTED_BASELINE.get("users"));
        assertEquals(
                IntegrationDbSupport.AcceptedBaseline.PHASE3_POST_BOOTSTRAP,
                IntegrationDbSupport.resolveSupportedBaseline(IntegrationDbSupport.EXPECTED_BASELINE));
    }

    @Test
    void equalTotalWithChangedAcademicRows_isRejected() {
        Map<String, Integer> spoof = new HashMap<>(IntegrationDbSupport.PHASE3_POST_BOOTSTRAP_BASELINE);
        spoof.put("departments", 4);
        spoof.put("batches", 4);
        assertEquals(688, IntegrationDbSupport.totalRecords(spoof));
        assertThrows(IllegalStateException.class, () -> IntegrationDbSupport.resolveSupportedBaseline(spoof));
    }

    @Test
    void phase2Baseline_stillSupportedExplicitly() {
        assertEquals(
                IntegrationDbSupport.AcceptedBaseline.PHASE2_PRE_BOOTSTRAP,
                IntegrationDbSupport.resolveSupportedBaseline(
                        IntegrationDbSupport.PHASE2_PRE_BOOTSTRAP_BASELINE));
    }
}
