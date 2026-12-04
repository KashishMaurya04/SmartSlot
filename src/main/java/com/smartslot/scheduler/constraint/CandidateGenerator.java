package com.smartslot.scheduler.constraint;

import com.smartslot.model.TimeSlot;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SessionOccurrence;

import java.util.ArrayList;
import java.util.List;

/** Deterministic eligible candidate enumeration. */
public final class CandidateGenerator {

    private CandidateGenerator() {
    }

    public static List<ScheduledAssignment> generate(
            SchedulingProblem problem, OccupancyState state, SessionOccurrence occurrence) {
        List<ScheduledAssignment> candidates = new ArrayList<>();
        List<List<TimeSlot>> windows = problem.windowsOfDuration(occurrence.periodsPerSession());
        List<Long> facultyIds = problem.eligibleFacultyIds(occurrence);
        List<Long> roomIds = problem.eligibleRoomIds(occurrence);
        for (List<TimeSlot> window : windows) {
            for (Long facultyId : facultyIds) {
                for (Long roomId : roomIds) {
                    ScheduledAssignment candidate = new ScheduledAssignment(
                            occurrence,
                            facultyId,
                            roomId,
                            window,
                            occurrence.sessionGroupId());
                    if (HardConstraintEngine.isFeasible(problem, state, candidate)) {
                        candidates.add(candidate);
                    }
                }
            }
        }
        return candidates;
    }
}
