package com.smartslot.scheduler.optimize;

import com.smartslot.model.TimeSlot;
import com.smartslot.scheduler.constraint.CandidateGenerator;
import com.smartslot.scheduler.constraint.OccupancyState;
import com.smartslot.scheduler.model.CancellationToken;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.repair.ScheduleRebuild;
import com.smartslot.scheduler.scoring.QualityScorer;
import com.smartslot.scheduler.validation.IndependentScheduleValidator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Bounded deterministic best-improvement local search over a complete valid schedule.
 * Never accepts a move that introduces hard violations or reduces required coverage.
 */
public final class LocalSearchOptimizer {

    private LocalSearchOptimizer() {
    }

    public record OptimizationBudget(
            int maxIterations,
            int maxEvaluations,
            long timeoutMs,
            CancellationToken cancellationToken) {

        public OptimizationBudget {
            if (maxIterations < 1 || maxEvaluations < 1 || timeoutMs < 1) {
                throw new IllegalArgumentException("budgets must be positive");
            }
            cancellationToken = cancellationToken == null ? new CancellationToken() : cancellationToken;
        }

        public static OptimizationBudget defaults() {
            return new OptimizationBudget(40, 400, 8_000L, new CancellationToken());
        }
    }

    public record OptimizationReport(
            SchedulingResult baseline,
            SchedulingResult optimized,
            double qualityBefore,
            double qualityAfter,
            double qualityDelta,
            int iterations,
            int evaluations,
            int acceptedImprovements,
            long durationMs,
            String terminationReason,
            boolean improved,
            boolean bestSoFarAfterLimit) {
    }

    public static OptimizationReport optimize(
            SchedulingProblem problem,
            SchedulingResult baseline,
            SchedulingConfiguration configuration,
            OptimizationBudget budget) {
        Objects.requireNonNull(problem, "problem");
        Objects.requireNonNull(baseline, "baseline");
        Objects.requireNonNull(budget, "budget");
        SchedulingConfiguration cfg = configuration == null
                ? SchedulingConfiguration.defaults()
                : configuration;
        long start = System.nanoTime();
        long deadline = start + budget.timeoutMs() * 1_000_000L;
        CancellationToken token = budget.cancellationToken();

        if (!baseline.isCompleteAndValid()) {
            return new OptimizationReport(
                    baseline, baseline, nan(baseline), nan(baseline), 0.0,
                    0, 0, 0, elapsed(start),
                    "Baseline is not a complete hard-valid schedule; optimization skipped.",
                    false, false);
        }

        List<ScheduledAssignment> current = new ArrayList<>(baseline.assignments());
        double currentQuality = requireNumeric(baseline);
        SchedulingResult bestResult = baseline;
        int iterations = 0;
        int evaluations = 0;
        int accepted = 0;
        String reason = "No improving neighbour within budget.";
        boolean limited = false;

        while (iterations < budget.maxIterations()) {
            if (token.isCancelled()) {
                reason = "Cancelled.";
                limited = true;
                break;
            }
            if (System.nanoTime() > deadline) {
                reason = "Timeout.";
                limited = true;
                break;
            }
            iterations++;
            Neighbour bestMove = null;
            List<ScheduledAssignment> ordered = new ArrayList<>(current);
            ordered.sort(Comparator.comparing(a -> a.occurrence().identityKey()));

            for (ScheduledAssignment target : ordered) {
                if (evaluations >= budget.maxEvaluations() || token.isCancelled()
                        || System.nanoTime() > deadline) {
                    limited = true;
                    break;
                }
                OccupancyState state = rebuildWithout(current, target);
                List<ScheduledAssignment> options = CandidateGenerator.generate(problem, state, target.occurrence());
                options.sort(Comparator
                        .comparingLong(ScheduledAssignment::facultyId)
                        .thenComparingLong(ScheduledAssignment::roomId)
                        .thenComparing(a -> a.slots().isEmpty() ? 0L : a.slots().getFirst().getId()));
                for (ScheduledAssignment option : options) {
                    if (sameAllocation(target, option)) {
                        continue;
                    }
                    evaluations++;
                    if (evaluations > budget.maxEvaluations()) {
                        limited = true;
                        break;
                    }
                    List<ScheduledAssignment> trial = replace(current, target, option);
                    var report = IndependentScheduleValidator.validate(problem, trial);
                    if (!report.isCompleteAndValid()) {
                        continue;
                    }
                    var score = QualityScorer.score(problem, trial, cfg.qualityWeights(), report);
                    if (!score.isNumeric()) {
                        continue;
                    }
                    double q = score.total();
                    if (q > currentQuality + 1e-6
                            && (bestMove == null || q > bestMove.quality() + 1e-6
                            || (Math.abs(q - bestMove.quality()) <= 1e-6
                            && option.occurrence().identityKey()
                            .compareTo(bestMove.option().occurrence().identityKey()) < 0))) {
                        bestMove = new Neighbour(option, target, trial, q);
                    }
                }
            }

            if (limited && bestMove == null) {
                reason = token.isCancelled() ? "Cancelled." : "Budget exhausted.";
                break;
            }
            if (bestMove == null) {
                reason = "Local optimum — no improving neighbour.";
                break;
            }
            current = bestMove.trial();
            currentQuality = bestMove.quality();
            bestResult = ScheduleRebuild.toResult(problem, current, cfg, "LOCAL_SEARCH", elapsed(start));
            accepted++;
            reason = "Improved within budget.";
        }

        boolean improved = accepted > 0;
        return new OptimizationReport(
                baseline,
                bestResult,
                requireNumeric(baseline),
                requireNumeric(bestResult),
                requireNumeric(bestResult) - requireNumeric(baseline),
                iterations,
                evaluations,
                accepted,
                elapsed(start),
                reason,
                improved,
                limited && improved);
    }

    private record Neighbour(
            ScheduledAssignment option,
            ScheduledAssignment original,
            List<ScheduledAssignment> trial,
            double quality) {
    }

    private static OccupancyState rebuildWithout(
            List<ScheduledAssignment> assignments, ScheduledAssignment exclude) {
        OccupancyState state = new OccupancyState();
        for (ScheduledAssignment a : assignments) {
            if (a == exclude || a.occurrence().identityKey().equals(exclude.occurrence().identityKey())) {
                continue;
            }
            state.assign(a);
        }
        return state;
    }

    private static List<ScheduledAssignment> replace(
            List<ScheduledAssignment> current,
            ScheduledAssignment remove,
            ScheduledAssignment add) {
        List<ScheduledAssignment> next = new ArrayList<>(current.size());
        for (ScheduledAssignment a : current) {
            if (a.occurrence().identityKey().equals(remove.occurrence().identityKey())) {
                continue;
            }
            next.add(a);
        }
        next.add(add);
        next.sort(Comparator.comparing(a -> a.occurrence().identityKey()));
        return next;
    }

    private static boolean sameAllocation(ScheduledAssignment a, ScheduledAssignment b) {
        if (a.facultyId() != b.facultyId() || a.roomId() != b.roomId()) {
            return false;
        }
        if (a.slots().size() != b.slots().size()) {
            return false;
        }
        for (int i = 0; i < a.slots().size(); i++) {
            TimeSlot s1 = a.slots().get(i);
            TimeSlot s2 = b.slots().get(i);
            if (!Objects.equals(s1.getId(), s2.getId())) {
                return false;
            }
        }
        return true;
    }

    private static double requireNumeric(SchedulingResult r) {
        if (r.qualityScore() != null && r.qualityScore().isNumeric()) {
            return r.qualityScore().total();
        }
        return Double.NaN;
    }

    private static double nan(SchedulingResult r) {
        return requireNumeric(r);
    }

    private static long elapsed(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000L;
    }
}
