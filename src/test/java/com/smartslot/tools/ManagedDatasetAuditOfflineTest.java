package com.smartslot.tools;

import com.smartslot.db.AcceptedBaselines;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManagedDatasetAuditOfflineTest {

    @Test
    void strictReference_andHistorical818_remainDefined() {
        assertEquals(688, AcceptedBaselines.PHASE3_TOTAL);
        assertEquals(16, ManagedDatasetAudit.DEMO_818_COUNTS.size());
        assertEquals(818, ManagedDatasetAudit.DEMO_818_TOTAL);
        assertEquals(2, ManagedDatasetAudit.DEMO_818_COUNTS.get("timetables"));
        assertEquals(126, ManagedDatasetAudit.DEMO_818_COUNTS.get("timetable_entries"));
        assertEquals(2, ManagedDatasetAudit.DEMO_818_COUNTS.get("solver_runs"));
    }

    @Test
    void currentDemo883_totalAndTableCounts_areExact() {
        assertEquals(16, ManagedDatasetAudit.DEMO_883_COUNTS.size());
        assertEquals(16, AcceptedBaselines.TABLE_ORDER.size());
        assertEquals(883, ManagedDatasetAudit.DEMO_883_TOTAL);
        assertEquals(883, ManagedDatasetAudit.CURRENT_DEMO_TOTAL);
        assertEquals(ManagedDatasetAudit.DEMO_883_COUNTS, ManagedDatasetAudit.CURRENT_DEMO_COUNTS);
        assertEquals(3, ManagedDatasetAudit.DEMO_883_COUNTS.get("timetables"));
        assertEquals(189, ManagedDatasetAudit.DEMO_883_COUNTS.get("timetable_entries"));
        assertEquals(3, ManagedDatasetAudit.DEMO_883_COUNTS.get("solver_runs"));
        assertNotEquals(ManagedDatasetAudit.DEMO_818_COUNTS, ManagedDatasetAudit.DEMO_883_COUNTS);
        for (String table : AcceptedBaselines.TABLE_ORDER) {
            assertTrue(ManagedDatasetAudit.DEMO_883_COUNTS.containsKey(table), table);
        }
        assertEquals(688, AcceptedBaselines.PHASE3_TOTAL);
    }

    @Test
    void expectedDraftsAndSolvers_coverFinalDemonstrationSet() {
        assertEquals(3, ManagedDatasetAudit.EXPECTED_DRAFT_IDS.size());
        assertEquals(3, ManagedDatasetAudit.EXPECTED_SOLVER_IDS.size());
        assertTrue(ManagedDatasetAudit.EXPECTED_DRAFT_IDS.contains(184L));
        assertTrue(ManagedDatasetAudit.EXPECTED_DRAFT_IDS.contains(185L));
        assertTrue(ManagedDatasetAudit.EXPECTED_DRAFT_IDS.contains(212L));
        assertTrue(ManagedDatasetAudit.EXPECTED_SOLVER_IDS.contains(109L));
        assertTrue(ManagedDatasetAudit.EXPECTED_SOLVER_IDS.contains(110L));
        assertTrue(ManagedDatasetAudit.EXPECTED_SOLVER_IDS.contains(155L));
    }

    @Test
    void snapshot_roundTrip_preservesCountsFingerprintsAndDraftEvidence() {
        Map<String, Integer> counts = new LinkedHashMap<>(ManagedDatasetAudit.DEMO_883_COUNTS);
        Map<String, String> fps = new LinkedHashMap<>();
        for (String table : AcceptedBaselines.TABLE_ORDER) {
            fps.put(table, counts.get(table) + ":1");
        }
        ManagedDatasetAudit.Snapshot original = new ManagedDatasetAudit.Snapshot(
                "2026-12-04T05:00:00Z",
                counts,
                fps,
                "62|admin|ADMIN|ACTIVE",
                "184|…|v1|DRAFT|q70.14|entries=63 || 185|…|v2|DRAFT|q70.14|entries=63 || 212|…|v3|DRAFT|q74.67|entries=63",
                "109|…|BACKTRACKING|… || 110|…|BACKTRACKING|… || 155|…|GREEDY|…",
                883);
        String text = ManagedDatasetAudit.formatSnapshot(original);
        ManagedDatasetAudit.Snapshot parsed = ManagedDatasetAudit.parseSnapshot(text);
        assertTrue(ManagedDatasetAudit.compareSnapshots(original, parsed, false));
        assertEquals(883, parsed.total());
        assertEquals(16, parsed.fingerprints().size());
        assertTrue(parsed.draftEvidence().contains("212"));
        assertTrue(parsed.solverEvidence().contains("155"));
        assertTrue(text.contains("schema=ManagedDatasetAudit/v2"));
    }

    @Test
    void compareSnapshots_detectsFingerprintDrift() {
        Map<String, Integer> counts = new LinkedHashMap<>(ManagedDatasetAudit.DEMO_883_COUNTS);
        Map<String, String> fpsA = new LinkedHashMap<>();
        Map<String, String> fpsB = new LinkedHashMap<>();
        for (String table : AcceptedBaselines.TABLE_ORDER) {
            fpsA.put(table, "1:1");
            fpsB.put(table, "1:1");
        }
        fpsB.put("timetables", "3:999");
        ManagedDatasetAudit.Snapshot before = new ManagedDatasetAudit.Snapshot(
                "t0", counts, fpsA, "admin", "drafts", "solvers", 883);
        ManagedDatasetAudit.Snapshot after = new ManagedDatasetAudit.Snapshot(
                "t1", counts, fpsB, "admin", "drafts", "solvers", 883);
        assertFalse(ManagedDatasetAudit.compareSnapshots(before, after, false));
    }

    @Test
    void evidenceRoot_isOutsideMavenTarget() {
        assertEquals("_evidence", ManagedDatasetAudit.EVIDENCE_ROOT);
        assertFalse(ManagedDatasetAudit.EVIDENCE_ROOT.contains("target"));
    }
}
