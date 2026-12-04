package com.smartslot.scheduler;

import com.smartslot.model.TimeSlot;
import com.smartslot.scheduler.constraint.CandidateGenerator;
import com.smartslot.scheduler.constraint.HardConstraintEngine;
import com.smartslot.scheduler.constraint.OccupancyState;
import com.smartslot.scheduler.model.ConstraintId;
import com.smartslot.scheduler.model.ConstraintViolation;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SessionOccurrence;
import com.smartslot.scheduler.support.MiniSchedulingFixture;
import com.smartslot.scheduler.validation.IndependentScheduleValidator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConstraintCoverageTest {

    @Test
    void missingRoomReference_isRejected() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        OccupancyState state = new OccupancyState();
        SessionOccurrence occ = problem.occurrences().getFirst();
        ScheduledAssignment base = CandidateGenerator.generate(problem, state, occ).getFirst();
        ScheduledAssignment bad = new ScheduledAssignment(
                base.occurrence(),
                base.facultyId(),
                999_999L,
                base.slots(),
                base.sessionGroupId());
        List<ConstraintViolation> violations = HardConstraintEngine.evaluate(problem, state, bad);
        assertTrue(violations.stream().anyMatch(v -> v.constraintId() == ConstraintId.HC14_ACTIVE_RESOURCES));
    }

    @Test
    void batchCollision_detectedByIndependentValidator() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        OccupancyState state = new OccupancyState();
        SessionOccurrence first = problem.occurrences().get(0);
        SessionOccurrence second = problem.occurrences().get(1);
        ScheduledAssignment a1 = CandidateGenerator.generate(problem, state, first).getFirst();
        ScheduledAssignment colliding = new ScheduledAssignment(
                second,
                a1.facultyId() == 20L ? 21L : 20L,
                a1.roomId(),
                a1.slots(),
                "collision-group");
        var report = IndependentScheduleValidator.validate(problem, List.of(a1, colliding));
        assertFalse(report.isCompleteAndValid());
        assertFalse(report.violations().isEmpty());
    }

    @Test
    void duplicateOccurrence_rejectedByValidator() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        OccupancyState state = new OccupancyState();
        SessionOccurrence first = problem.occurrences().getFirst();
        ScheduledAssignment a = CandidateGenerator.generate(problem, state, first).getFirst();
        var report = IndependentScheduleValidator.validate(problem, List.of(a, a));
        assertFalse(report.isCompleteAndValid());
        assertTrue(report.violations().stream()
                .anyMatch(v -> v.constraintId() == ConstraintId.HC11_TEACHING_DEMAND));
    }

    @Test
    void nonContiguousSlots_rejected() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        OccupancyState state = new OccupancyState();
        SessionOccurrence occ = problem.occurrences().getFirst();
        List<TimeSlot> slots = problem.orderedTeachingSlots();
        ScheduledAssignment single = CandidateGenerator.generate(problem, state, occ).getFirst();
        assertTrue(HardConstraintEngine.isFeasible(problem, state, single));
        if (slots.size() < 3) {
            return;
        }
        SessionOccurrence twoPeriod = new SessionOccurrence(
                occ.requirementId(),
                occ.occurrenceIndex(),
                2,
                occ.batchId(),
                occ.subjectId(),
                occ.assignedFacultyId(),
                occ.requiredRoomType(),
                occ.priority());
        ScheduledAssignment bad = new ScheduledAssignment(
                twoPeriod,
                single.facultyId(),
                single.roomId(),
                List.of(slots.get(0), slots.get(2)),
                "gap");
        List<ConstraintViolation> violations = HardConstraintEngine.evaluate(problem, state, bad);
        assertTrue(violations.stream().anyMatch(v ->
                v.constraintId() == ConstraintId.HC08_SESSION_CONTINUITY
                        || v.constraintId() == ConstraintId.HC09_LUNCH_BREAK));
    }

    @Test
    void validPartial_hasNoAssignmentCollisions() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        OccupancyState state = new OccupancyState();
        ScheduledAssignment only = CandidateGenerator.generate(
                problem, state, problem.occurrences().getFirst()).getFirst();
        var report = IndependentScheduleValidator.validate(problem, List.of(only));
        assertTrue(report.isValidPartial());
        assertTrue(report.violations().isEmpty());
        assertTrue(report.missingOccurrences() > 0);
    }
}
