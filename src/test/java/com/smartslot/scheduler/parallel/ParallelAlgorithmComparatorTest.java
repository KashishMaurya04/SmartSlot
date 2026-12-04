package com.smartslot.scheduler.parallel;

import com.smartslot.scheduler.algorithm.BacktrackingScheduler;
import com.smartslot.scheduler.algorithm.GreedyScheduler;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.support.MiniSchedulingFixture;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParallelAlgorithmComparatorTest {

    @Test
    void parallel_matchesSequentialCompletenessOnMiniFixture() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingConfiguration config = SchedulingConfiguration.defaults();
        SchedulingResult seqGreedy = new GreedyScheduler().solve(problem, config);
        SchedulingResult seqBt = new BacktrackingScheduler().solve(problem, config);

        try (ParallelAlgorithmComparator comparator = new ParallelAlgorithmComparator()) {
            ParallelAlgorithmComparator.ParallelComparison parallel = comparator.compare(problem, config);
            assertFalse(parallel.greedyFailed());
            assertFalse(parallel.backtrackingFailed());
            assertNotNull(parallel.greedy());
            assertNotNull(parallel.backtracking());
            assertEquals(seqGreedy.isCompleteAndValid(), parallel.greedy().isCompleteAndValid());
            assertEquals(seqBt.isCompleteAndValid(), parallel.backtracking().isCompleteAndValid());
            assertEquals(seqGreedy.assignments().size(), parallel.greedy().assignments().size());
            assertTrue(parallel.wallClockMs() >= 0);
        }
    }

    @Test
    void shutdown_preventsFurtherCompare() {
        ParallelAlgorithmComparator comparator = new ParallelAlgorithmComparator();
        comparator.shutdown();
        try {
            comparator.compare(
                    MiniSchedulingFixture.feasibleTwoSessionProblem(),
                    SchedulingConfiguration.defaults());
            assertTrue(false, "expected IllegalStateException");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("shut down"));
        }
    }
}
