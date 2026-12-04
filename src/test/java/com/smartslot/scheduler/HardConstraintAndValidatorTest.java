package com.smartslot.scheduler;

import com.smartslot.scheduler.constraint.CandidateGenerator;
import com.smartslot.scheduler.constraint.HardConstraintEngine;
import com.smartslot.scheduler.constraint.OccupancyState;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SessionOccurrence;
import com.smartslot.scheduler.support.MiniSchedulingFixture;
import com.smartslot.scheduler.validation.IndependentScheduleValidator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HardConstraintAndValidatorTest {

    @Test
    void facultyCollision_detected() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        OccupancyState state = new OccupancyState();
        SessionOccurrence first = problem.occurrences().getFirst();
        List<ScheduledAssignment> options = CandidateGenerator.generate(problem, state, first);
        assertFalse(options.isEmpty());
        ScheduledAssignment a = options.getFirst();
        state.assign(a);
        assertFalse(HardConstraintEngine.isFeasible(problem, state, a));
    }

    @Test
    void occupancy_rollbackRestoresState() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        OccupancyState state = new OccupancyState();
        SessionOccurrence first = problem.occurrences().getFirst();
        ScheduledAssignment a = CandidateGenerator.generate(problem, state, first).getFirst();
        state.assign(a);
        state.unassignLast();
        assertTrue(HardConstraintEngine.isFeasible(problem, state, a));
    }

    @Test
    void independentValidator_acceptsFeasiblePair() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        OccupancyState state = new OccupancyState();
        List<ScheduledAssignment> assigned = new java.util.ArrayList<>();
        for (SessionOccurrence o : problem.occurrences()) {
            ScheduledAssignment a = CandidateGenerator.generate(problem, state, o).getFirst();
            state.assign(a);
            assigned.add(a);
        }
        assertTrue(IndependentScheduleValidator.validate(problem, assigned).isCompleteAndValid());
    }
}
