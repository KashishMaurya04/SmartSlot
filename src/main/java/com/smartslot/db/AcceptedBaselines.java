package com.smartslot.db;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Explicitly supported SmartSlot database baselines for smoke and Failsafe guards.
 * Do not derive expectations from arbitrary live observations.
 */
public final class AcceptedBaselines {

    public enum Mode {
        PHASE2_PRE_BOOTSTRAP,
        PHASE3_POST_BOOTSTRAP
    }

    private static final Map<String, Integer> ACADEMIC_AND_OPERATIONAL = Map.ofEntries(
            Map.entry("academic_terms", 2),
            Map.entry("departments", 3),
            Map.entry("batches", 5),
            Map.entry("faculty", 15),
            Map.entry("subjects", 17),
            Map.entry("faculty_subjects", 47),
            Map.entry("rooms", 8),
            Map.entry("time_slots", 35),
            Map.entry("faculty_availability", 525),
            Map.entry("teaching_requirements", 25),
            Map.entry("timetables", 0),
            Map.entry("timetable_entries", 0),
            Map.entry("faculty_leaves", 5),
            Map.entry("substitutions", 0),
            Map.entry("solver_runs", 0));

    public static final Map<String, Integer> PHASE2_PRE_BOOTSTRAP = baselineWithUsers(0);
    public static final Map<String, Integer> PHASE3_POST_BOOTSTRAP = baselineWithUsers(1);
    public static final int PHASE2_TOTAL = total(PHASE2_PRE_BOOTSTRAP);
    public static final int PHASE3_TOTAL = total(PHASE3_POST_BOOTSTRAP);
    public static final List<String> TABLE_ORDER = List.copyOf(PHASE3_POST_BOOTSTRAP.keySet());

    private AcceptedBaselines() {
    }

    private static Map<String, Integer> baselineWithUsers(int users) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("users", users);
        counts.putAll(ACADEMIC_AND_OPERATIONAL);
        return Map.copyOf(counts);
    }

    public static int total(Map<String, Integer> counts) {
        return counts.values().stream().mapToInt(Integer::intValue).sum();
    }

    public static Mode resolve(Map<String, Integer> counts) {
        if (PHASE3_POST_BOOTSTRAP.equals(counts)) {
            return Mode.PHASE3_POST_BOOTSTRAP;
        }
        if (PHASE2_PRE_BOOTSTRAP.equals(counts)) {
            return Mode.PHASE2_PRE_BOOTSTRAP;
        }
        throw new IllegalStateException(
                "Unsupported database baseline. Accepted totals are "
                        + PHASE2_TOTAL + " (users=0) or " + PHASE3_TOTAL
                        + " (users=1 ACTIVE ADMIN). Observed=" + counts);
    }
}
