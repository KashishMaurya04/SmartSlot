package com.smartslot.scheduler;

import com.smartslot.scheduler.algorithm.BacktrackingScheduler;
import com.smartslot.scheduler.algorithm.GreedyScheduler;
import com.smartslot.scheduler.model.CancellationToken;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.model.SolverOutcome;
import com.smartslot.scheduler.support.MiniSchedulingFixture;
import com.smartslot.scheduler.support.ReferenceSchedulingFixture;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CancellationBehaviorTest {

    @Test
    void cancelBeforeStart_yieldsCancelledNotComplete() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        CancellationToken token = new CancellationToken();
        token.cancel();
        SchedulingConfiguration config = new SchedulingConfiguration(
                10_000L, 30_000L, token, SchedulingConfiguration.QualityWeights.defaults());
        SchedulingResult greedy = new GreedyScheduler().solve(problem, config);
        SchedulingResult backtracking = new BacktrackingScheduler().solve(problem, config);
        assertEquals(SolverOutcome.CANCELLED, greedy.outcome());
        assertEquals(SolverOutcome.CANCELLED, backtracking.outcome());
        assertNotEquals(SolverOutcome.COMPLETE, greedy.outcome());
        assertNotEquals(SolverOutcome.PROVEN_INFEASIBLE, backtracking.outcome());
        assertFalse(greedy.isCompleteAndValid());
        assertFalse(backtracking.isCompleteAndValid());
    }

    @Test
    void cancelDuringActiveSearch_onReferenceProblem_reportsCancelledWhenInterrupted() throws Exception {
        SchedulingProblem problem = ReferenceSchedulingFixture.create().problem();
        CancellationToken token = new CancellationToken();
        Thread cancelThread = new Thread(() -> {
            try {
                Thread.sleep(2L);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            token.cancel();
        }, "cancel-during-search");
        cancelThread.start();
        SchedulingResult result = new BacktrackingScheduler().solve(
                problem,
                new SchedulingConfiguration(
                        5_000L, 120_000L, token, SchedulingConfiguration.QualityWeights.defaults()));
        cancelThread.join(5_000L);
        assertTrue(
                result.outcome() == SolverOutcome.CANCELLED
                        || result.outcome() == SolverOutcome.COMPLETE
                        || result.outcome() == SolverOutcome.TIMEOUT
                        || result.outcome() == SolverOutcome.PARTIAL,
                "Unexpected outcome: " + result.outcome());
        assertNotEquals(SolverOutcome.PROVEN_INFEASIBLE, result.outcome());
        if (result.outcome() == SolverOutcome.CANCELLED) {
            assertFalse(result.isCompleteAndValid());
            assertTrue(result.metrics().cancelled());
        }
        // When the reference set finishes before the cancel arrives, COMPLETE is honest — not a false CANCELLED.
        if (result.outcome() == SolverOutcome.COMPLETE) {
            assertTrue(result.isCompleteAndValid());
            assertFalse(result.metrics().cancelled());
        }
    }

    @Test
    void cancelledResult_isNotSaveEligible() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        CancellationToken token = new CancellationToken();
        token.cancel();
        SchedulingResult result = new GreedyScheduler().solve(
                problem,
                new SchedulingConfiguration(
                        10_000L, 30_000L, token, SchedulingConfiguration.QualityWeights.defaults()));
        assertEquals(SolverOutcome.CANCELLED, result.outcome());
        assertFalse(com.smartslot.ui.scheduling.SchedulingResultFormatter.saveDraftEligible(result));
    }
}
