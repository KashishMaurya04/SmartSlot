package com.smartslot.scheduler;

import com.smartslot.scheduler.algorithm.BacktrackingScheduler;
import com.smartslot.scheduler.algorithm.GreedyScheduler;
import com.smartslot.scheduler.model.CancellationToken;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.model.SolverOutcome;
import com.smartslot.scheduler.support.MiniSchedulingFixture;
import com.smartslot.scheduler.validation.IndependentScheduleValidator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GreedyAndBacktrackingTest {

    @Test
    void greedy_completesFeasibleMiniProblem() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingResult result = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        assertEquals(SolverOutcome.COMPLETE, result.outcome());
        assertTrue(result.isCompleteAndValid());
        assertTrue(IndependentScheduleValidator.validate(problem, result.assignments()).isCompleteAndValid());
    }

    @Test
    void backtracking_completesFeasibleMiniProblem() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingResult result = new BacktrackingScheduler().solve(problem, SchedulingConfiguration.defaults());
        assertEquals(SolverOutcome.COMPLETE, result.outcome());
        assertEquals(problem.requiredPeriods(), result.metrics().scheduledPeriods());
    }

    @Test
    void backtracking_reportsProvenInfeasibleWhenNoQualifications() {
        SchedulingProblem problem = MiniSchedulingFixture.infeasibleNoFaculty();
        SchedulingResult result = new BacktrackingScheduler().solve(problem, SchedulingConfiguration.defaults());
        assertEquals(SolverOutcome.PROVEN_INFEASIBLE, result.outcome());
    }

    @Test
    void greedy_respectsCancellation() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        CancellationToken token = new CancellationToken();
        token.cancel();
        SchedulingConfiguration config = new SchedulingConfiguration(
                10_000, 30_000, token, SchedulingConfiguration.QualityWeights.defaults());
        SchedulingResult result = new GreedyScheduler().solve(problem, config);
        assertEquals(SolverOutcome.CANCELLED, result.outcome());
    }

    @Test
    void sessionExpansion_countsOccupiedPeriods() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        assertEquals(2, problem.occurrences().size());
        assertEquals(2, problem.requiredPeriods());
    }

    @Test
    void greedyAndBacktracking_areDeterministic() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingResult g1 = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        SchedulingResult g2 = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        assertEquals(g1.outcome(), g2.outcome());
        assertEquals(g1.metrics().scheduledPeriods(), g2.metrics().scheduledPeriods());
        SchedulingResult b1 = new BacktrackingScheduler().solve(problem, SchedulingConfiguration.defaults());
        SchedulingResult b2 = new BacktrackingScheduler().solve(problem, SchedulingConfiguration.defaults());
        assertEquals(b1.outcome(), b2.outcome());
        assertEquals(b1.metrics().scheduledPeriods(), b2.metrics().scheduledPeriods());
    }

    @Test
    void greedyTimeout_yieldsTimeoutOrPartialWithoutCrash() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingConfiguration config = new SchedulingConfiguration(
                1L, 30_000L, new CancellationToken(), SchedulingConfiguration.QualityWeights.defaults());
        SchedulingResult result = new GreedyScheduler().solve(problem, config);
        assertTrue(result.outcome() == SolverOutcome.TIMEOUT
                || result.outcome() == SolverOutcome.COMPLETE
                || result.outcome() == SolverOutcome.PARTIAL);
    }
}
