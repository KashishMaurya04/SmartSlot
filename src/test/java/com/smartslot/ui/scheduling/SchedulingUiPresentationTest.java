package com.smartslot.ui.scheduling;

import com.smartslot.scheduler.algorithm.GreedyScheduler;
import com.smartslot.scheduler.model.QualityScore;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingPurpose;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.support.MiniSchedulingFixture;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchedulingUiPresentationTest {

    @Test
    void purposeLabels_areHumanReadable() {
        assertEquals("Current term draft", SchedulingPurpose.CURRENT_DRAFT.displayLabel());
        assertEquals("Future planning", SchedulingPurpose.FUTURE_PLANNING.displayLabel());
        assertEquals("Expired-term demonstration",
                SchedulingPurpose.EXPIRED_TERM_DEMONSTRATION.displayLabel());
    }

    @Test
    void emptyState_explainsHowToGenerate() {
        String text = SchedulingResultFormatter.emptyStateMessage();
        assertTrue(text.contains("Generate Timetable"));
        assertTrue(text.contains("Save Draft"));
        assertFalse(text.contains("CURRENT_DRAFT"));
    }

    @Test
    void saveDraftEligible_onlyForCompleteFinalQuality() {
        SchedulingResult complete = new GreedyScheduler().solve(
                MiniSchedulingFixture.feasibleTwoSessionProblem(),
                SchedulingConfiguration.defaults());
        assertTrue(SchedulingResultFormatter.saveDraftEligible(complete));
        assertEquals(QualityScore.QualityKind.FINAL, complete.qualityScore().kind());

        SchedulingResult empty = new GreedyScheduler().solve(
                MiniSchedulingFixture.infeasibleNoFaculty(),
                SchedulingConfiguration.defaults());
        assertFalse(SchedulingResultFormatter.saveDraftEligible(empty));
    }

    @Test
    void formatResult_separatesCompletenessAndQualityAndLabelsRollbacks() {
        SchedulingResult complete = new GreedyScheduler().solve(
                MiniSchedulingFixture.feasibleTwoSessionProblem(),
                SchedulingConfiguration.defaults());
        String text = SchedulingResultFormatter.formatResult(complete, null, "Greedy");
        assertTrue(text.contains("Completeness:"));
        assertTrue(text.contains("Quality:"));
        assertTrue(text.contains("Search rollbacks"));
        assertTrue(text.contains("Hard violations:"));
    }

    @Test
    void formatComparison_doesNotClaimBacktrackingIsAutomaticallyBetter() {
        SchedulingResult greedy = new GreedyScheduler().solve(
                MiniSchedulingFixture.feasibleTwoSessionProblem(),
                SchedulingConfiguration.defaults());
        SchedulingResult backtracking = new com.smartslot.scheduler.algorithm.BacktrackingScheduler().solve(
                MiniSchedulingFixture.feasibleTwoSessionProblem(),
                SchedulingConfiguration.defaults());
        String text = SchedulingResultFormatter.formatComparison(
                new com.smartslot.service.TimetableSchedulingService.ComparisonResult(greedy, backtracking),
                null);
        assertTrue(text.contains("=== GREEDY ==="));
        assertTrue(text.contains("=== BACKTRACKING ==="));
        assertTrue(text.contains("Completeness, quality, and hard violations are separate metrics"));
        assertTrue(text.contains("Backtracking is not automatically higher quality than Greedy"));
        assertFalse(text.toLowerCase().contains("backtracking is better"));
    }
}
