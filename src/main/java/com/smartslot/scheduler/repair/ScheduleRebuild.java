package com.smartslot.scheduler.repair;

import com.smartslot.scheduler.constraint.OccupancyState;
import com.smartslot.scheduler.explanation.ConflictExplainer;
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
import com.smartslot.scheduler.scoring.QualityScorer;
import com.smartslot.scheduler.validation.IndependentScheduleValidator;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Rebuild occupancy / scheduling results from assignment lists without Swing/JDBC. */
public final class ScheduleRebuild {

    private ScheduleRebuild() {
    }

    public static OccupancyState occupancyOf(List<ScheduledAssignment> assignments) {
        OccupancyState state = new OccupancyState();
        for (ScheduledAssignment a : assignments) {
            state.assign(a);
        }
        return state;
    }

    public static List<ScheduledAssignment> withoutSession(
            List<ScheduledAssignment> assignments, String sessionKey) {
        List<ScheduledAssignment> out = new ArrayList<>();
        for (ScheduledAssignment a : assignments) {
            if (!a.occurrence().identityKey().equals(sessionKey)) {
                out.add(a);
            }
        }
        return List.copyOf(out);
    }

    public static List<ScheduledAssignment> replaceSession(
            List<ScheduledAssignment> assignments,
            String sessionKey,
            ScheduledAssignment replacement) {
        List<ScheduledAssignment> out = new ArrayList<>();
        boolean replaced = false;
        for (ScheduledAssignment a : assignments) {
            if (a.occurrence().identityKey().equals(sessionKey)) {
                out.add(replacement);
                replaced = true;
            } else {
                out.add(a);
            }
        }
        if (!replaced) {
            out.add(replacement);
        }
        return List.copyOf(out);
    }

    public static SchedulingResult toResult(
            SchedulingProblem problem,
            List<ScheduledAssignment> assignments,
            SchedulingConfiguration configuration,
            String algorithmLabel,
            long elapsedMs) {
        IndependentScheduleValidator.ValidationReport report =
                IndependentScheduleValidator.validate(problem, assignments);
        Set<String> scheduled = new HashSet<>();
        for (ScheduledAssignment a : assignments) {
            scheduled.add(a.occurrence().identityKey());
        }
        List<UnscheduledSession> unscheduled = new ArrayList<>();
        for (SessionOccurrence o : problem.occurrences()) {
            if (!scheduled.contains(o.identityKey())) {
                unscheduled.add(new UnscheduledSession(
                        o,
                        "Session not present in candidate schedule.",
                        ConstraintId.HC11_TEACHING_DEMAND));
            }
        }
        QualityScore quality = QualityScorer.score(problem, assignments, configuration.qualityWeights(), report);
        SolverOutcome outcome;
        if (!report.violations().isEmpty()) {
            outcome = SolverOutcome.FAILED;
        } else if (unscheduled.isEmpty()) {
            outcome = SolverOutcome.COMPLETE;
        } else {
            outcome = SolverOutcome.PARTIAL;
        }
        SolverMetrics metrics = new SolverMetrics(
                algorithmLabel,
                problem.occurrences().size(),
                assignments.size(),
                problem.requiredPeriods(),
                report.scheduledPeriods(),
                unscheduled.size(),
                report.violations().size(),
                quality.isNumeric() ? quality.total() : null,
                elapsedMs,
                0L,
                0L,
                0L,
                false,
                false);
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
