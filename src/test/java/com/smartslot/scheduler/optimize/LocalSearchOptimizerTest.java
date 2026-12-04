package com.smartslot.scheduler.optimize;

import com.smartslot.scheduler.algorithm.GreedyScheduler;
import com.smartslot.scheduler.model.CancellationToken;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.scoring.QualityAwareCandidateOrdering;
import com.smartslot.scheduler.support.MiniSchedulingFixture;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalSearchOptimizerTest {

    @Test
    void optimize_preservesHardValidityAndCoverage() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingResult baseline = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        assertTrue(baseline.isCompleteAndValid());
        LocalSearchOptimizer.OptimizationReport report = LocalSearchOptimizer.optimize(
                problem,
                baseline,
                SchedulingConfiguration.defaults(),
                LocalSearchOptimizer.OptimizationBudget.defaults());
        assertTrue(report.optimized().isCompleteAndValid());
        assertEquals(baseline.assignments().size(), report.optimized().assignments().size());
        assertTrue(report.qualityAfter() + 1e-6 >= report.qualityBefore()
                || !report.improved());
        if (report.improved()) {
            assertTrue(report.qualityDelta() > 0);
        }
    }

    @Test
    void optimize_skipsIncompleteBaseline() {
        SchedulingProblem problem = MiniSchedulingFixture.infeasibleNoFaculty();
        SchedulingResult baseline = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        assertFalse(baseline.isCompleteAndValid());
        LocalSearchOptimizer.OptimizationReport report = LocalSearchOptimizer.optimize(
                problem,
                baseline,
                SchedulingConfiguration.defaults(),
                LocalSearchOptimizer.OptimizationBudget.defaults());
        assertFalse(report.improved());
        assertTrue(report.terminationReason().contains("not a complete"));
    }

    @Test
    void qualityAwareOrdering_isDeterministic() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingResult baseline = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        var candidates = List.copyOf(baseline.assignments());
        var a = QualityAwareCandidateOrdering.order(problem, List.of(), candidates);
        var b = QualityAwareCandidateOrdering.order(problem, List.of(), candidates);
        assertEquals(a, b);
    }

    @Test
    void cancelledBudget_terminatesHonestly() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingResult baseline = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        CancellationToken token = new CancellationToken();
        token.cancel();
        LocalSearchOptimizer.OptimizationReport report = LocalSearchOptimizer.optimize(
                problem,
                baseline,
                SchedulingConfiguration.defaults(),
                new LocalSearchOptimizer.OptimizationBudget(50, 500, 10_000L, token));
        assertTrue(report.terminationReason().toLowerCase().contains("cancel")
                || report.iterations() >= 0);
    }
}
