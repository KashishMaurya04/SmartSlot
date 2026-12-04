package com.smartslot.scheduler.scoring;

import com.smartslot.model.TimeSlot;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingProblem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Deterministic soft-preference ordering among already hard-feasible candidates.
 * Does not relax hard constraints — callers must filter with HardConstraintEngine first.
 */
public final class QualityAwareCandidateOrdering {

    private QualityAwareCandidateOrdering() {
    }

    /**
     * Returns a new list sorted by estimated soft preference (best first), then stable keys.
     */
    public static List<ScheduledAssignment> order(
            SchedulingProblem problem,
            List<ScheduledAssignment> alreadyAssigned,
            List<ScheduledAssignment> feasibleCandidates) {
        Objects.requireNonNull(problem, "problem");
        Objects.requireNonNull(feasibleCandidates, "feasibleCandidates");
        List<ScheduledAssignment> assigned =
                alreadyAssigned == null ? List.of() : alreadyAssigned;
        List<ScheduledAssignment> copy = new ArrayList<>(feasibleCandidates);
        Map<String, Integer> weekdayLoad = weekdayLoads(assigned);
        Map<String, Integer> subjectDayLoad = subjectDayLoads(assigned);
        copy.sort(Comparator
                .comparingInt((ScheduledAssignment c) -> -distributionBonus(c, weekdayLoad))
                .thenComparingInt(c -> subjectConcentrationPenalty(c, subjectDayLoad))
                .thenComparingLong(ScheduledAssignment::facultyId)
                .thenComparingLong(ScheduledAssignment::roomId)
                .thenComparing(c -> c.slots().isEmpty() ? 0 : c.slots().getFirst().getId())
                .thenComparing(c -> c.occurrence().identityKey()));
        return copy;
    }

    private static int distributionBonus(ScheduledAssignment c, Map<String, Integer> weekdayLoad) {
        if (c.slots().isEmpty()) {
            return 0;
        }
        int weekday = c.slots().getFirst().getWeekday();
        String batchKey = "B" + c.occurrence().batchId() + ":" + weekday;
        int load = weekdayLoad.getOrDefault(batchKey, 0);
        // Prefer lighter weekdays for the batch (higher bonus when load is low).
        return 100 - Math.min(load, 99);
    }

    private static int subjectConcentrationPenalty(
            ScheduledAssignment c, Map<String, Integer> subjectDayLoad) {
        if (c.slots().isEmpty()) {
            return 0;
        }
        int weekday = c.slots().getFirst().getWeekday();
        String key = c.occurrence().batchId() + ":" + c.occurrence().subjectId() + ":" + weekday;
        return subjectDayLoad.getOrDefault(key, 0);
    }

    private static Map<String, Integer> weekdayLoads(List<ScheduledAssignment> assigned) {
        Map<String, Integer> map = new HashMap<>();
        for (ScheduledAssignment a : assigned) {
            for (TimeSlot slot : a.slots()) {
                String key = "B" + a.occurrence().batchId() + ":" + slot.getWeekday();
                map.merge(key, 1, Integer::sum);
            }
        }
        return map;
    }

    private static Map<String, Integer> subjectDayLoads(List<ScheduledAssignment> assigned) {
        Map<String, Integer> map = new HashMap<>();
        for (ScheduledAssignment a : assigned) {
            for (TimeSlot slot : a.slots()) {
                String key = a.occurrence().batchId() + ":" + a.occurrence().subjectId()
                        + ":" + slot.getWeekday();
                map.merge(key, 1, Integer::sum);
            }
        }
        return map;
    }
}
