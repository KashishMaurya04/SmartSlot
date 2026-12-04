package com.smartslot.scheduler.support;

import com.smartslot.scheduler.algorithm.BacktrackingScheduler;
import com.smartslot.scheduler.algorithm.GreedyScheduler;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;

/** Prints offline mini-fixture solver metrics for documentation evidence. */
public final class OfflineSolverMetricsProbe {

    private OfflineSolverMetricsProbe() {
    }

    public static void main(String[] args) {
        print("feasible", MiniSchedulingFixture.feasibleTwoSessionProblem());
        print("no-faculty", MiniSchedulingFixture.infeasibleNoFaculty());
        print("greedy-trap", MiniSchedulingFixture.greedyTrapProblem());
    }

    private static void print(String label, SchedulingProblem problem) {
        SchedulingConfiguration config = SchedulingConfiguration.defaults();
        SchedulingResult g = new GreedyScheduler().solve(problem, config);
        SchedulingResult b = new BacktrackingScheduler().solve(problem, config);
        System.out.println("=== " + label + " ===");
        System.out.printf(
                "GREEDY status=%s sessions=%d/%d periods=%d/%d unscheduled=%d hard=%d quality=%s ms=%d cand=%d nodes=%d bt=%d%n",
                g.outcome(),
                g.metrics().scheduledSessions(),
                g.metrics().requiredSessions(),
                g.metrics().scheduledPeriods(),
                g.metrics().requiredPeriods(),
                g.metrics().unscheduledSessions(),
                g.metrics().hardViolations(),
                g.qualityScore() == null ? "null" : g.qualityScore().displayText(),
                g.metrics().durationMs(),
                g.metrics().candidateEvaluations(),
                g.metrics().searchNodes(),
                g.metrics().backtracks());
        System.out.printf(
                "BACKTRACK status=%s sessions=%d/%d periods=%d/%d unscheduled=%d hard=%d quality=%s ms=%d cand=%d nodes=%d bt=%d%n",
                b.outcome(),
                b.metrics().scheduledSessions(),
                b.metrics().requiredSessions(),
                b.metrics().scheduledPeriods(),
                b.metrics().requiredPeriods(),
                b.metrics().unscheduledSessions(),
                b.metrics().hardViolations(),
                b.qualityScore() == null ? "null" : b.qualityScore().displayText(),
                b.metrics().durationMs(),
                b.metrics().candidateEvaluations(),
                b.metrics().searchNodes(),
                b.metrics().backtracks());
    }
}
