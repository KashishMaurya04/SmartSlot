package com.smartslot.scheduler.repair;

import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepairPresentationTest {

    @Test
    void qualityNull_showsNotAvailable_andDeltaNA() {
        assertTrue(RepairPresentation.qualityText(null).equalsIgnoreCase("Not available")
                || RepairPresentation.qualityText(null).contains("Not"));
        assertEqualsNAish(RepairPresentation.qualityDeltaText(null, 93.5));
        assertEqualsNAish(RepairPresentation.qualityDeltaText(null, null));
    }

    @Test
    void typeLabels_areReadable() {
        assertTrue(RepairPresentation.typeLabel(RepairType.RELOCATE_SESSION).toLowerCase().contains("relocate"));
        assertTrue(RepairPresentation.typeLabel(RepairType.REASSIGN_ROOM).toLowerCase().contains("room"));
    }

    @Test
    void repairableDemo_detailIncludesDestinationWithoutNullQualityNoise() {
        ConflictDemoScenarios.DemoScenario demo = ConflictDemoScenarios.byId("REPAIRABLE_ROOM_CLASH");
        ConflictDiagnosis focus = ConflictDiagnoser.diagnose(demo.result()).getFirst();
        var recs = RankedRepairEngine.recommend(
                demo.problem(),
                demo.result(),
                focus,
                SchedulingConfiguration.defaults(),
                RepairSearchBudget.defaults());
        assertFalse(recs.isEmpty());
        RepairRecommendation best = recs.getFirst();
        String detail = RepairPresentation.detailText(best, demo.problem());
        assertFalse(detail.contains("null"));
        assertTrue(detail.toLowerCase().contains("original") || detail.toLowerCase().contains("proposed"));
        String list = RepairPresentation.listLabel(best, demo.problem());
        assertFalse(list.contains("RELOCATE_SESSION"));
        assertFalse(list.contains("REASSIGN_ROOM") && !list.toLowerCase().contains("room"));
        SchedulingResult after = best.candidateResult();
        assertTrue(after.violations().size() <= demo.result().violations().size());
    }

    private static void assertEqualsNAish(String text) {
        assertTrue("N/A".equalsIgnoreCase(text) || text.toUpperCase().contains("N/A"));
    }
}
