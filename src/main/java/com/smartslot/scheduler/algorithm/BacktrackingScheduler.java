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

public final class BacktrackingScheduler implements SchedulingAlgorithm {

    private enum Stop {
        FOUND,
        EXHAUSTED,
        LIMITED
    }

    private long candidateEvaluations;
    private long searchNodes;
    private long backtracks;
    private boolean timedOut;
    private boolean cancelled;
    private long timeoutAt;
    private CancellationToken token;
    private boolean qualityAware;
    private List<ScheduledAssignment> bestAssignments = List.of();
    private int bestCount;

    @Override
    public String name() {
        return "BACKTRACKING";
    }

    @Override
    public SchedulingResult solve(SchedulingProblem problem, SchedulingConfiguration configuration) {
        long start = System.nanoTime();
        timeoutAt = start + configuration.backtrackingTimeoutMs() * 1_000_000L;
        token = configuration.cancellationToken();
        candidateEvaluations = 0;
        searchNodes = 0;
        backtracks = 0;
        timedOut = false;
        cancelled = false;
        qualityAware = configuration.qualityAwareCandidateOrdering();
        bestAssignments = List.of();
        bestCount = 0;

        OccupancyState state = new OccupancyState();
        List<ScheduledAssignment> current = new ArrayList<>();
        List<SessionOccurrence> remaining = new ArrayList<>(problem.occurrences());
        Stop stop = search(problem, state, current, remaining);

        List<ScheduledAssignment> assignments = new ArrayList<>(bestAssignments);
        List<UnscheduledSession> unscheduled = new ArrayList<>();
        for (SessionOccurrence o : problem.occurrences()) {
            boolean found = assignments.stream()
                    .anyMatch(a -> a.occurrence().identityKey().equals(o.identityKey()));
            if (!found) {
                String reason = switch (stop) {
                    case LIMITED -> timedOut
                            ? "Timeout before complete search."
                            : "Cancelled before complete search.";
                    case EXHAUSTED -> "No feasible complete assignment in the explored finite space.";
                    case FOUND -> "Left unscheduled.";
                };
                unscheduled.add(new UnscheduledSession(
                        o, reason, ConstraintId.HC16_ASSIGNMENT_INTEGRITY));
            }
        }

        var report = IndependentScheduleValidator.validate(problem, assignments);
        QualityScore quality = QualityScorer.score(
                problem, assignments, configuration.qualityWeights(), report);
        SolverOutcome outcome;
        if (cancelled) {
            outcome = SolverOutcome.CANCELLED;
        } else if (timedOut) {
            outcome = SolverOutcome.TIMEOUT;
        } else if (report.isCompleteAndValid() || stop == Stop.FOUND) {
            outcome = report.isCompleteAndValid() ? SolverOutcome.COMPLETE : SolverOutcome.PARTIAL;
        } else if (stop == Stop.EXHAUSTED && bestCount == 0) {
            outcome = SolverOutcome.PROVEN_INFEASIBLE;
        } else if (stop == Stop.EXHAUSTED) {
            outcome = SolverOutcome.PARTIAL;
        } else {
            outcome = SolverOutcome.PARTIAL;
        }

        long durationMs = (System.nanoTime() - start) / 1_000_000L;
        SolverMetrics metrics = new SolverMetrics(
                name(),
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

    private Stop search(
            SchedulingProblem problem,
            OccupancyState state,
            List<ScheduledAssignment> current,
            List<SessionOccurrence> remaining) {
        searchNodes++;
        if (token.isCancelled()) {
            cancelled = true;
            return Stop.LIMITED;
        }
        if (System.nanoTime() > timeoutAt) {
            timedOut = true;
            return Stop.LIMITED;
        }
        if (remaining.isEmpty()) {
            rememberBest(current);
            return Stop.FOUND;
        }
        SessionOccurrence next = selectMrv(problem, state, remaining);
        List<ScheduledAssignment> options = CandidateGenerator.generate(problem, state, next);
        candidateEvaluations += options.size();
        if (options.isEmpty()) {
            rememberBest(current);
            return Stop.EXHAUSTED;
        }
        if (qualityAware) {
            options = QualityAwareCandidateOrdering.order(problem, current, options);
        }
        List<SessionOccurrence> rest = new ArrayList<>(remaining);
        rest.remove(next);
        boolean sawLimited = false;
        for (ScheduledAssignment candidate : options) {
            state.assign(candidate);
            current.add(candidate);
            rememberBest(current);
            Stop child = search(problem, state, current, rest);
            current.remove(current.size() - 1);
            state.unassignLast();
            backtracks++;
            if (child == Stop.FOUND) {
                return Stop.FOUND;
            }
            if (child == Stop.LIMITED) {
                sawLimited = true;
                break;
            }
        }
        rememberBest(current);
        return sawLimited ? Stop.LIMITED : Stop.EXHAUSTED;
    }

    private SessionOccurrence selectMrv(
            SchedulingProblem problem, OccupancyState state, List<SessionOccurrence> remaining) {
        return remaining.stream()
                .min(Comparator
                        .comparingInt((SessionOccurrence o) ->
                                CandidateGenerator.generate(problem, state, o).size())
                        .thenComparing(Comparator.comparingInt(SessionOccurrence::periodsPerSession).reversed())
                        .thenComparing(SessionOccurrence::identityKey))
                .orElseThrow();
    }

    private void rememberBest(List<ScheduledAssignment> current) {
        if (current.size() > bestCount) {
            bestCount = current.size();
            bestAssignments = List.copyOf(current);
        }
    }
}
