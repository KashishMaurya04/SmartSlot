package com.smartslot.it;

import com.smartslot.db.AcceptedBaselines;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.it.support.DatasetModeContext;
import com.smartslot.it.support.ManagedDatasetSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Final IT: re-verify the active dataset baseline after other integration tests.
 * Failsafe order is not guaranteed; assertions compare against {@link DatasetModeContext}'s
 * immutable pre-test capture (reference 688 map, or managed captured counts/fingerprints).
 */
class BaselinePreservationIT {

    private static PersistenceFactory factory;
    private static DatasetModeContext.Session session;

    @BeforeAll
    static void setUp() {
        factory = IntegrationDbSupport.factory();
        session = DatasetModeContext.ensureInitialized(factory);
    }

    @Test
    void allSixteenTableCounts_matchAcceptedBaseline() {
        Map<String, Integer> counts = IntegrationDbSupport.tableCounts(factory);
        assertEquals(16, counts.size());
        assertEquals(session.expectedCounts(), counts);
        assertEquals(session.expectedTotal(), IntegrationDbSupport.totalRecords(counts));

        if (session.mode() == DatasetModeContext.Mode.REFERENCE_PHASE3) {
            assertEquals(IntegrationDbSupport.EXPECTED_BASELINE, counts);
            assertEquals(
                    IntegrationDbSupport.AcceptedBaseline.PHASE3_POST_BOOTSTRAP,
                    IntegrationDbSupport.resolveSupportedBaseline(counts));
            assertEquals(688, IntegrationDbSupport.EXPECTED_TOTAL_RECORDS);
            assertEquals(0, counts.get("timetables"));
            assertEquals(0, counts.get("timetable_entries"));
            assertEquals(0, counts.get("solver_runs"));
        } else {
            assertEquals(DatasetModeContext.Mode.MANAGED, session.mode());
            // Legitimate persisted schedules are allowed; exact totals come from captured baseline.
            assertTrue(counts.get("timetables") >= 0);
            assertTrue(counts.get("timetable_entries") >= 0);
            assertTrue(counts.get("solver_runs") >= 0);
            assertEquals(1, counts.get("users"));
            // Strict reference constants remain 688 even when managed total differs.
            assertEquals(688, AcceptedBaselines.PHASE3_TOTAL);
        }
    }

    @Test
    void academicFingerprints_matchImmutablePreTestCapture() {
        Map<String, String> fingerprints = IntegrationDbSupport.academicFingerprints(factory);
        assertEquals(16, fingerprints.size());
        if (session.mode() == DatasetModeContext.Mode.REFERENCE_PHASE3) {
            assertEquals(fingerprints, IntegrationDbSupport.academicFingerprints(factory));
            IntegrationDbSupport.assertBaselineUnchanged(factory);
        } else {
            ManagedDatasetSupport.Snapshot snap = session.managedSnapshot();
            assertNotNull(snap);
            assertEquals(snap.fingerprints(), fingerprints);
            ManagedDatasetSupport.assertUnchanged(snap, factory);
        }
    }

    @Test
    void managedOrReference_usersAndScheduleIntegrity_withoutSensitiveFields() {
        IntegrationDbSupport.assertLegitimateAdministratorPresent(factory);
        Map<String, Integer> counts = IntegrationDbSupport.tableCounts(factory);
        assertEquals(session.expectedCounts().get("users"), counts.get("users"));
        assertEquals(session.expectedCounts().get("timetables"), counts.get("timetables"));
        assertEquals(session.expectedCounts().get("timetable_entries"), counts.get("timetable_entries"));
        assertEquals(session.expectedCounts().get("solver_runs"), counts.get("solver_runs"));
        IntegrationDbSupport.assertBaselineUnchanged(factory);
    }
}
