package com.smartslot.scheduler.algorithm;

import com.smartslot.scheduler.constraint.CandidateGenerator;
import com.smartslot.scheduler.constraint.OccupancyState;
import com.smartslot.scheduler.explanation.ConflictExplainer;
import com.smartslot.scheduler.model.CancellationToken;
import com.smartslot.scheduler.model.ConstraintId;
import com.smartslot.scheduler.model.QualityScore;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.model.SessionOccurrence;
import com.smartslot.scheduler.model.SolverMetrics;
import com.smartslot.scheduler.model.SolverOutcome;
import com.smartslot.scheduler.model.UnscheduledSession;
import com.smartslot.scheduler.scoring.QualityAwareCandidateOrdering;
import com.smartslot.scheduler.scoring.QualityScorer;
import com.smartslot.scheduler.validation.IndependentScheduleValidator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class GreedyScheduler implements SchedulingAlgorithm {

    @Override
    public String name() {
        return "GREEDY";
    }

    @Override
    public SchedulingResult solve(SchedulingProblem problem, SchedulingConfiguration configuration) {
        long start = System.nanoTime();
        long timeoutAt = start + configuration.greedyTimeoutMs() * 1_000_000L;
        CancellationToken token = configuration.cancellationToken();
        OccupancyState state = new OccupancyState();
        List<ScheduledAssignment> assignments = new ArrayList<>();
        List<UnscheduledSession> unscheduled = new ArrayList<>();
        long candidates = 0;
        boolean timedOut = false;
        boolean cancelled = false;

        List<SessionOccurrence> order = new ArrayList<>(problem.occurrences());
        if (configuration.mrvOrdering()) {
            order.sort(Comparator
                    .comparingInt((SessionOccurrence o) ->
                            CandidateGenerator.generate(problem, new OccupancyState(), o).size())
                    .thenComparing(Comparator.comparingInt(SessionOccurrence::periodsPerSession).reversed())
                    .thenComparing(Comparator.comparingInt(SessionOccurrence::priority).reversed())
                    .thenComparing(SessionOccurrence::identityKey));
        } else {
            order.sort(Comparator
                    .comparing(SessionOccurrence::identityKey)
                    .thenComparing(Comparator.comparingInt(SessionOccurrence::periodsPerSession).reversed()));
        }

        try {
            for (SessionOccurrence occurrence : order) {
                token.throwIfCancelled();
                if (System.nanoTime() > timeoutAt) {
                    timedOut = true;
                    unscheduled.add(new UnscheduledSession(
                            occurrence, "Timeout before scheduling this session.", ConstraintId.HC16_ASSIGNMENT_INTEGRITY));
                    continue;
                }
                List<ScheduledAssignment> options = CandidateGenerator.generate(problem, state, occurrence);
                candidates += options.size();
                if (options.isEmpty()) {
                    unscheduled.add(new UnscheduledSession(
                            occurrence,
                            "No feasible candidate under hard constraints.",
                            ConstraintId.HC16_ASSIGNMENT_INTEGRITY));
                    continue;
                }
                if (configuration.qualityAwareCandidateOrdering()) {
                    options = QualityAwareCandidateOrdering.order(problem, assignments, options);
                }
                ScheduledAssignment best = options.getFirst();
                state.assign(best);
                assignments.add(best);
            }
        } catch (CancellationToken.CancellationException ex) {
            cancelled = true;
        }

        return finalizeResult(problem, configuration, assignments, unscheduled, candidates, 0, 0,
                start, timedOut, cancelled);
    }

    static SchedulingResult finalizeResult(
            SchedulingProblem problem,
            SchedulingConfiguration configuration,
            List<ScheduledAssignment> assignments,
            List<UnscheduledSession> unscheduled,
            long candidateEvaluations,
            long searchNodes,
            long backtracks,
            long startNanos,
            boolean timedOut,
            boolean cancelled) {
        var report = IndependentScheduleValidator.validate(problem, assignments);
        QualityScore quality = QualityScorer.score(
                problem, assignments, configuration.qualityWeights(), report);
        SolverOutcome outcome;
        if (cancelled) {
            outcome = SolverOutcome.CANCELLED;
        } else if (timedOut) {
            outcome = SolverOutcome.TIMEOUT;
        } else if (report.isCompleteAndValid()) {
            outcome = SolverOutcome.COMPLETE;
        } else if (report.violations().isEmpty()) {
            outcome = SolverOutcome.PARTIAL;
        } else {
            outcome = SolverOutcome.FAILED;
        }
        long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
        SolverMetrics metrics = new SolverMetrics(
                "GREEDY",
                problem.occurrences().size(),
                assignments.size(),
                problem.requiredPeriods(),
                report.scheduledPeriods(),
                unscheduled.size(),
                report.violations().size(),
                quality.isNumeric() ? quality.total() : null,
                durationMs,
                candidateEvaluations,
                searchNodes,
                backtracks,
                timedOut,
                cancelled);
        return new SchedulingResult(
                outcome,
                assignments,
                unscheduled,
                report.violations(),
                quality,
                metrics,
                ConflictExplainer.explain(unscheduled, report.violations()));
    }
}
