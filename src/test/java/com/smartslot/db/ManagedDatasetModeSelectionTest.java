package com.smartslot.db;

import com.smartslot.exception.ConfigurationException;
import com.smartslot.it.IntegrationDbSupport;
import com.smartslot.it.support.ManagedDatasetSupport;
import com.smartslot.tools.ManagedDatasetVerifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManagedDatasetModeSelectionTest {

    @AfterEach
    void clearProperties() {
        System.clearProperty(ManagedDatasetVerifier.MODE_PROPERTY);
        System.clearProperty(ManagedDatasetVerifier.CONFIRM_PROPERTY);
    }

    @Test
    void managedMode_requiresBothProperties() {
        assertFalse(ManagedDatasetVerifier.isManagedModeSelected());
        System.setProperty(ManagedDatasetVerifier.MODE_PROPERTY, "managed");
        assertFalse(ManagedDatasetVerifier.isManagedModeSelected());
        assertThrows(ConfigurationException.class, ManagedDatasetVerifier::requireManagedConfirmation);

        System.setProperty(ManagedDatasetVerifier.CONFIRM_PROPERTY, ManagedDatasetVerifier.CONFIRM_VALUE);
        assertTrue(ManagedDatasetVerifier.isManagedModeSelected());
        ManagedDatasetVerifier.requireManagedConfirmation();
    }

    @Test
    void unexpectedMode_isRejectedByVerifierMainContract() {
        System.setProperty(ManagedDatasetVerifier.MODE_PROPERTY, "anything-else");
        assertFalse(ManagedDatasetVerifier.isManagedModeSelected());
    }

    @Test
    void referenceBaseline_preserved() {
        assertEquals(688, IntegrationDbSupport.EXPECTED_TOTAL_RECORDS);
        assertEquals(
                IntegrationDbSupport.AcceptedBaseline.PHASE3_POST_BOOTSTRAP,
                IntegrationDbSupport.resolveSupportedBaseline(IntegrationDbSupport.EXPECTED_BASELINE));
    }

    @Test
    void sameCountsModifiedRows_rejectedByResolve() {
        Map<String, Integer> spoof = new HashMap<>(AcceptedBaselines.PHASE3_POST_BOOTSTRAP);
        spoof.put("rooms", 9);
        spoof.put("faculty_leaves", 4);
        assertEquals(688, AcceptedBaselines.total(spoof));
        assertThrows(IllegalStateException.class, () -> AcceptedBaselines.resolve(spoof));
    }

    @Test
    void managedSelection_notImpliedByNonReferenceCounts() {
        Map<String, Integer> observed = new HashMap<>(AcceptedBaselines.PHASE3_POST_BOOTSTRAP);
        observed.put("departments", 4);
        assertThrows(IllegalStateException.class, () -> AcceptedBaselines.resolve(observed));
        assertThrows(ConfigurationException.class,
                () -> ManagedDatasetSupport.assertNotSilentReferenceFallback(observed));
    }

    @Test
    void leakedItUsername_stillDetected() {
        assertTrue(IntegrationDbSupport.looksLikeLeakedItUsername("it_phase4_x"));
        assertFalse(IntegrationDbSupport.looksLikeLeakedItUsername("admin"));
    }
}
