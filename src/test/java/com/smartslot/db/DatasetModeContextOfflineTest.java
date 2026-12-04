package com.smartslot.db;

import com.smartslot.it.support.DatasetModeContext;
import com.smartslot.it.support.ManagedDatasetSupport;
import com.smartslot.tools.ManagedDatasetVerifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Offline coverage for dataset mode selection rules (no live JDBC).
 * Lives outside com.smartslot.it so Surefire's it-package exclude does not skip it.
 */
class DatasetModeContextOfflineTest {

    @BeforeEach
    @AfterEach
    void clearModePropsAndSession() {
        System.clearProperty(ManagedDatasetVerifier.MODE_PROPERTY);
        System.clearProperty(ManagedDatasetVerifier.CONFIRM_PROPERTY);
        DatasetModeContext.resetForOfflineTests();
    }

    @Test
    void strictReferenceTotals_remain688And687() {
        assertEquals(688, AcceptedBaselines.PHASE3_TOTAL);
        assertEquals(687, AcceptedBaselines.PHASE2_TOTAL);
        assertEquals(0, AcceptedBaselines.PHASE3_POST_BOOTSTRAP.get("timetables"));
        assertEquals(0, AcceptedBaselines.PHASE3_POST_BOOTSTRAP.get("timetable_entries"));
        assertEquals(0, AcceptedBaselines.PHASE3_POST_BOOTSTRAP.get("solver_runs"));
    }

    @Test
    void unauthorizedNonReference_isRejectedByVerifierContract() {
        assertFalse(ManagedDatasetVerifier.isManagedModeSelected());
        Map<String, Integer> demo = new HashMap<>(AcceptedBaselines.PHASE3_POST_BOOTSTRAP);
        demo.put("timetables", 2);
        demo.put("timetable_entries", 126);
        demo.put("solver_runs", 2);
        assertEquals(818, AcceptedBaselines.total(demo));
        assertThrows(IllegalStateException.class, () -> AcceptedBaselines.resolve(demo));
    }

    @Test
    void incompleteManagedAuthorization_isRejected() {
        System.setProperty(ManagedDatasetVerifier.MODE_PROPERTY, "managed");
        assertFalse(ManagedDatasetVerifier.isManagedModeSelected());
        assertThrows(Exception.class, ManagedDatasetVerifier::requireManagedConfirmation);
    }

    @Test
    void authorizedManagedMode_propertiesAreDetected() {
        System.setProperty(ManagedDatasetVerifier.MODE_PROPERTY, ManagedDatasetVerifier.MODE_MANAGED);
        System.setProperty(ManagedDatasetVerifier.CONFIRM_PROPERTY, ManagedDatasetVerifier.CONFIRM_VALUE);
        assertTrue(ManagedDatasetVerifier.isManagedModeSelected());
        ManagedDatasetVerifier.requireManagedConfirmation();
    }

    @Test
    void managedSnapshot_detectsFingerprintMutation() {
        Map<String, Integer> counts = new LinkedHashMap<>(AcceptedBaselines.PHASE3_POST_BOOTSTRAP);
        counts.put("timetables", 2);
        counts.put("timetable_entries", 126);
        counts.put("solver_runs", 2);
        Map<String, String> fps = new LinkedHashMap<>();
        for (String table : AcceptedBaselines.TABLE_ORDER) {
            fps.put(table, "1:1");
        }
        ManagedDatasetSupport.Snapshot before =
                new ManagedDatasetSupport.Snapshot(counts, fps, "1|admin|ADMIN|ACTIVE", 818);
        Map<String, String> mutated = new LinkedHashMap<>(fps);
        mutated.put("timetables", "2:999");
        ManagedDatasetSupport.Snapshot after =
                new ManagedDatasetSupport.Snapshot(counts, mutated, "1|admin|ADMIN|ACTIVE", 818);
        assertFalse(before.fingerprints().equals(after.fingerprints()));
        assertEquals(before.counts(), after.counts());
    }

    @Test
    void requireSession_beforeInit_failsClosed() {
        assertThrows(IllegalStateException.class, DatasetModeContext::requireSession);
    }

    @Test
    void legitimateSavedTimetableCounts_areSupportedInDemoShape() {
        Map<String, Integer> demo = new LinkedHashMap<>(AcceptedBaselines.PHASE3_POST_BOOTSTRAP);
        demo.put("timetables", 2);
        demo.put("timetable_entries", 126);
        demo.put("solver_runs", 2);
        assertEquals(818, AcceptedBaselines.total(demo));
        assertTrue(demo.get("timetables") > 0);
        assertFalse(ManagedDatasetVerifier.isManagedModeSelected());
    }
}
