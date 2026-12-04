package com.smartslot.scheduler.validation;

import com.smartslot.scheduler.constraint.HardConstraintEngine;
import com.smartslot.scheduler.constraint.OccupancyState;
import com.smartslot.scheduler.model.ConstraintId;
import com.smartslot.scheduler.model.ConstraintViolation;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SessionOccurrence;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reconstructs occupancy from assignments without trusting solver internal state.
 */
public final class IndependentScheduleValidator {

    private IndependentScheduleValidator() {
    }

    public static ValidationReport validate(SchedulingProblem problem, List<ScheduledAssignment> assignments) {
        List<ConstraintViolation> violations = new ArrayList<>();
        OccupancyState state = new OccupancyState();
        Set<String> seen = new HashSet<>();
        for (ScheduledAssignment assignment : assignments) {
            String key = assignment.occurrence().identityKey();
            if (!seen.add(key)) {
                violations.add(ConstraintViolation.of(ConstraintId.HC11_TEACHING_DEMAND,
                        "Duplicate session occurrence: " + key));
                continue;
            }
            List<ConstraintViolation> local = HardConstraintEngine.evaluate(problem, state, assignment);
            if (!local.isEmpty()) {
                violations.addAll(local);
                continue;
            }
            state.assign(assignment);
        }
        Set<String> required = new HashSet<>();
        for (SessionOccurrence o : problem.occurrences()) {
            required.add(o.identityKey());
        }
        int missing = 0;
        for (String req : required) {
            if (!seen.contains(req)) {
                missing++;
            }
        }
        for (String key : seen) {
            if (!required.contains(key)) {
                violations.add(ConstraintViolation.of(ConstraintId.HC11_TEACHING_DEMAND,
                        "Unexpected occurrence not in demand: " + key));
            }
        }
        int scheduledPeriods = assignments.stream().mapToInt(ScheduledAssignment::occupiedPeriods).sum();
        return new ValidationReport(violations, missing, scheduledPeriods, problem.requiredPeriods());
    }

    public record ValidationReport(
            List<ConstraintViolation> violations,
            int missingOccurrences,
            int scheduledPeriods,
            int requiredPeriods) {

        public boolean isCompleteAndValid() {
            return violations.isEmpty() && missingOccurrences == 0 && scheduledPeriods == requiredPeriods;
        }

        public boolean isValidPartial() {
            return violations.isEmpty() && missingOccurrences > 0;
        }
    }
}
