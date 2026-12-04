package com.smartslot.scheduler.scoring;

import com.smartslot.model.TimeSlot;
import com.smartslot.scheduler.model.QualityScore;
import com.smartslot.scheduler.model.QualityScoreBreakdown;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SessionOccurrence;
import com.smartslot.scheduler.validation.IndependentScheduleValidator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Deterministic soft-constraint quality with honest empty/partial/invalid presentation. */
public final class QualityScorer {

    private QualityScorer() {
    }

    public static QualityScore score(
            SchedulingProblem problem,
            List<ScheduledAssignment> assignments,
            SchedulingConfiguration.QualityWeights weights) {
        return score(problem, assignments, weights, IndependentScheduleValidator.validate(problem, assignments));
    }

    public static QualityScore score(
            SchedulingProblem problem,
            List<ScheduledAssignment> assignments,
            SchedulingConfiguration.QualityWeights weights,
            IndependentScheduleValidator.ValidationReport report) {
        if (assignments == null || assignments.isEmpty()) {
            return QualityScore.notApplicable();
        }
        if (report != null && !report.violations().isEmpty()) {
            return QualityScore.invalid();
        }

        double student = clamp(100.0 - 5.0 * countGaps(groupByBatch(assignments)));
        double faculty = clamp(100.0 - 5.0 * countGaps(groupByFaculty(assignments)));
        double spread = subjectSpreadScore(assignments);
        double daily = dailyBalanceScore(groupByBatch(assignments));
        double room = roomUtilizationScore(assignments, problem.roomsById().size());
        double flex = flexibleBalanceScore(problem, assignments);

        QualityScoreBreakdown breakdown = new QualityScoreBreakdown(
                student, faculty, spread, daily, room, flex);
        double total = (student * weights.studentGaps()
                + faculty * weights.facultyGaps()
                + spread * weights.subjectSpread()
                + daily * weights.dailyBalance()
                + room * weights.roomUtilization()
                + flex * weights.flexibleFacultyBalance()) / 100.0;
        total = clamp(total);

        boolean complete = report != null && report.isCompleteAndValid();
        return complete
                ? QualityScore.finale(total, breakdown)
                : QualityScore.provisional(total, breakdown);
    }

    private static Map<Long, List<TimeSlot>> groupByBatch(List<ScheduledAssignment> assignments) {
        Map<Long, List<TimeSlot>> map = new HashMap<>();
        for (ScheduledAssignment a : assignments) {
            map.computeIfAbsent(a.occurrence().batchId(), k -> new ArrayList<>()).addAll(a.slots());
        }
        return map;
    }

    private static Map<Long, List<TimeSlot>> groupByFaculty(List<ScheduledAssignment> assignments) {
        Map<Long, List<TimeSlot>> map = new HashMap<>();
        for (ScheduledAssignment a : assignments) {
            map.computeIfAbsent(a.facultyId(), k -> new ArrayList<>()).addAll(a.slots());
        }
        return map;
    }

    private static int countGaps(Map<Long, List<TimeSlot>> byResource) {
        int gaps = 0;
        for (List<TimeSlot> slots : byResource.values()) {
            Map<Integer, TreeSet<Integer>> byDay = new HashMap<>();
            Map<String, TimeSlot> byKey = new HashMap<>();
            for (TimeSlot s : slots) {
                byDay.computeIfAbsent(s.getWeekday(), k -> new TreeSet<>()).add(s.getPeriodNumber());
                byKey.put(s.getWeekday() + ":" + s.getPeriodNumber(), s);
            }
            for (Map.Entry<Integer, TreeSet<Integer>> e : byDay.entrySet()) {
                TreeSet<Integer> periods = e.getValue();
                if (periods.size() < 2) {
                    continue;
                }
                Integer prev = null;
                for (Integer p : periods) {
                    if (prev != null && p > prev + 1) {
                        TimeSlot a = byKey.get(e.getKey() + ":" + prev);
                        TimeSlot b = byKey.get(e.getKey() + ":" + p);
                        if (a != null && b != null && a.getEndTime() != null && b.getStartTime() != null
                                && !a.getEndTime().equals(b.getStartTime())
                                && p == prev + 1) {
                            // lunch-shaped adjacent-number gap — excluded
                        } else {
                            gaps += (p - prev - 1);
                        }
                    }
                    prev = p;
                }
            }
        }
        return gaps;
    }

    private static double subjectSpreadScore(List<ScheduledAssignment> assignments) {
        Map<Long, Set<Integer>> daysBySubject = new HashMap<>();
        Map<Long, Integer> countBySubject = new HashMap<>();
        for (ScheduledAssignment a : assignments) {
            long subjectId = a.occurrence().subjectId();
            countBySubject.merge(subjectId, 1, Integer::sum);
            daysBySubject.computeIfAbsent(subjectId, k -> new HashSet<>())
                    .add(a.slots().getFirst().getWeekday());
        }
        if (countBySubject.isEmpty()) {
            return 100.0;
        }
        double sum = 0;
        for (Map.Entry<Long, Integer> e : countBySubject.entrySet()) {
            int sessions = e.getValue();
            int days = daysBySubject.getOrDefault(e.getKey(), Set.of()).size();
            sum += sessions <= 1 ? 100.0 : 100.0 * days / sessions;
        }
        return clamp(sum / countBySubject.size());
    }

    private static double dailyBalanceScore(Map<Long, List<TimeSlot>> byBatch) {
        if (byBatch.isEmpty()) {
            return 100.0;
        }
        double total = 0;
        for (List<TimeSlot> slots : byBatch.values()) {
            int[] counts = new int[8];
            for (TimeSlot s : slots) {
                if (s.getWeekday() >= 1 && s.getWeekday() <= 5) {
                    counts[s.getWeekday()]++;
                }
            }
            int min = Integer.MAX_VALUE;
            int max = 0;
            for (int d = 1; d <= 5; d++) {
                min = Math.min(min, counts[d]);
                max = Math.max(max, counts[d]);
            }
            total += clamp(100.0 - 10.0 * (max - min));
        }
        return clamp(total / byBatch.size());
    }

    private static double roomUtilizationScore(List<ScheduledAssignment> assignments, int roomCount) {
        if (roomCount <= 0 || assignments.isEmpty()) {
            return 100.0;
        }
        Set<Long> used = new HashSet<>();
        for (ScheduledAssignment a : assignments) {
            used.add(a.roomId());
        }
        return clamp(100.0 * used.size() / Math.min(roomCount, assignments.size()));
    }

    private static double flexibleBalanceScore(SchedulingProblem problem, List<ScheduledAssignment> assignments) {
        Map<Long, Integer> load = new HashMap<>();
        int flexCount = 0;
        for (ScheduledAssignment a : assignments) {
            SessionOccurrence o = a.occurrence();
            if (o.assignedFacultyId() != null) {
                continue;
            }
            flexCount++;
            load.merge(a.facultyId(), a.occupiedPeriods(), Integer::sum);
        }
        if (flexCount == 0) {
            return 100.0;
        }
        int min = load.values().stream().mapToInt(i -> i).min().orElse(0);
        int max = load.values().stream().mapToInt(i -> i).max().orElse(0);
        return clamp(100.0 - 8.0 * (max - min));
    }

    private static double clamp(double v) {
        if (Double.isNaN(v)) {
            return 0;
        }
        return Math.max(0, Math.min(100, v));
    }
}
