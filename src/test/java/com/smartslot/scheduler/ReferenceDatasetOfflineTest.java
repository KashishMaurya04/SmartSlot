package com.smartslot.scheduler;

import com.smartslot.scheduler.algorithm.BacktrackingScheduler;
import com.smartslot.scheduler.algorithm.GreedyScheduler;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.model.SolverOutcome;
import com.smartslot.scheduler.support.ReferenceSchedulingFixture;
import com.smartslot.scheduler.support.WitnessAssignmentLoader;
import com.smartslot.scheduler.validation.IndependentScheduleValidator;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Offline reference-equivalent dataset (seed-faithful, not live MySQL).
 * Results must not be reported as live database evidence.
 */
class ReferenceDatasetOfflineTest {

    private static final Path WITNESS = Path.of(
            "database", "fixtures", "feasibility", "primary_dataset_witness.csv");

    @Test
    void referenceFixture_expandsToSixtyThreePeriods() {
        ReferenceSchedulingFixture fixture = ReferenceSchedulingFixture.create();
        SchedulingProblem problem = fixture.problem();
        assertEquals(63, problem.requiredPeriods());
        assertEquals(25, fixture.snapshot().getActiveRequirements().size());
        assertEquals(35, fixture.snapshot().getOrderedTeachingSlots().size());
        assertEquals(525, fixture.snapshot().getAvailability().size());
        assertEquals(47, fixture.snapshot().getQualifications().size());
    }

    @Test
    void witness_isIndependentlyValidCompleteSchedule() throws Exception {
        ReferenceSchedulingFixture fixture = ReferenceSchedulingFixture.create();
        var assignments = WitnessAssignmentLoader.load(WITNESS, fixture, fixture.problem());
        var report = IndependentScheduleValidator.validate(fixture.problem(), assignments);
        assertTrue(report.isCompleteAndValid(),
                "Witness must validate independently; violations=" + report.violations());
        assertEquals(63, report.scheduledPeriods());
    }

    @Test
    void greedyAndBacktracking_runAgainstReferenceEquivalentOffline() {
        ReferenceSchedulingFixture fixture = ReferenceSchedulingFixture.create();
        SchedulingProblem problem = fixture.problem();
        // Generous offline budgets for the 63-period academic fixture
        SchedulingConfiguration config = new SchedulingConfiguration(
                60_000L, 120_000L, null, SchedulingConfiguration.QualityWeights.defaults(), true);

        SchedulingResult greedy = new GreedyScheduler().solve(problem, config);
        SchedulingResult backtracking = new BacktrackingScheduler().solve(problem, config);

        System.out.printf(
                "OFFLINE_REF GREEDY status=%s sessions=%d/%d periods=%d/%d hard=%d quality=%s ms=%d cand=%d nodes=%d bt=%d%n",
                greedy.outcome(),
                greedy.metrics().scheduledSessions(),
                greedy.metrics().requiredSessions(),
                greedy.metrics().scheduledPeriods(),
                greedy.metrics().requiredPeriods(),
                greedy.metrics().hardViolations(),
                greedy.qualityScore().displayText(),
                greedy.metrics().durationMs(),
                greedy.metrics().candidateEvaluations(),
                greedy.metrics().searchNodes(),
                greedy.metrics().backtracks());
        System.out.printf(
                "OFFLINE_REF BACKTRACK status=%s sessions=%d/%d periods=%d/%d hard=%d quality=%s ms=%d cand=%d nodes=%d bt=%d%n",
                backtracking.outcome(),
                backtracking.metrics().scheduledSessions(),
                backtracking.metrics().requiredSessions(),
                backtracking.metrics().scheduledPeriods(),
                backtracking.metrics().requiredPeriods(),
                backtracking.metrics().hardViolations(),
                backtracking.qualityScore().displayText(),
                backtracking.metrics().durationMs(),
                backtracking.metrics().candidateEvaluations(),
                backtracking.metrics().searchNodes(),
                backtracking.metrics().backtracks());

        assertEquals(0, IndependentScheduleValidator.validate(problem, greedy.assignments())
                .violations().size());
        assertEquals(0, IndependentScheduleValidator.validate(problem, backtracking.assignments())
                .violations().size());
        assertTrue(
                greedy.outcome() == SolverOutcome.COMPLETE
                        || greedy.outcome() == SolverOutcome.PARTIAL
                        || greedy.outcome() == SolverOutcome.TIMEOUT);
        assertTrue(
                backtracking.outcome() == SolverOutcome.COMPLETE
                        || backtracking.outcome() == SolverOutcome.PARTIAL
                        || backtracking.outcome() == SolverOutcome.TIMEOUT
                        || backtracking.outcome() == SolverOutcome.PROVEN_INFEASIBLE);

        boolean anyComplete = greedy.isCompleteAndValid() || backtracking.isCompleteAndValid();
        if (anyComplete) {
            SchedulingResult complete = greedy.isCompleteAndValid() ? greedy : backtracking;
            assertEquals(63, complete.metrics().scheduledPeriods());
            assertEquals(0, complete.metrics().hardViolations());
        }
    }
}
