package com.smartslot.service.report;

import com.smartslot.model.Faculty;
import com.smartslot.model.TimetableEntry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Derives faculty teaching-period workload from timetable entries.
 * <p>
 * Assigned periods = count of timetable entry rows (each row is one occupied teaching period),
 * not distinct session-group counts.
 */
public final class FacultyWorkloadCalculator {

    private FacultyWorkloadCalculator() {
    }

    public record WorkloadRow(
            String facultyCode,
            String facultyName,
            String departmentName,
            int assignedPeriods,
            Integer maxWeeklyPeriods,
            Integer remainingCapacity,
            Double utilizationPercent,
            String status) {
    }

    public static List<WorkloadRow> calculate(
            List<Faculty> faculty,
            Map<Long, String> departmentNames,
            List<TimetableEntry> entries) {
        Objects.requireNonNull(faculty, "faculty");
        Objects.requireNonNull(entries, "entries");
        Map<Long, Integer> assigned = new HashMap<>();
        for (TimetableEntry e : entries) {
            if (e.getFacultyId() != null) {
                assigned.merge(e.getFacultyId(), 1, Integer::sum);
            }
        }
        List<WorkloadRow> rows = new ArrayList<>();
        List<Faculty> ordered = new ArrayList<>(faculty);
        ordered.sort(Comparator.comparing(f -> f.getFacultyCode() == null ? "" : f.getFacultyCode()));
        for (Faculty f : ordered) {
            if (f.getId() == null) {
                continue;
            }
            int periods = assigned.getOrDefault(f.getId(), 0);
            Integer max = f.getMaxWeeklyPeriods();
            Integer remaining = null;
            Double util = null;
            String status;
            if (max == null || max <= 0) {
                status = periods == 0 ? "NO_LIMIT · IDLE" : "NO_LIMIT";
            } else {
                remaining = Math.max(0, max - periods);
                util = (periods * 100.0) / max;
                if (periods == 0) {
                    status = "UNDER";
                } else if (periods > max) {
                    status = "OVER";
                } else if (periods == max) {
                    status = "AT_CAPACITY";
                } else {
                    status = "WITHIN";
                }
            }
            String dept = departmentNames == null
                    ? ""
                    : departmentNames.getOrDefault(f.getDepartmentId(), "");
            rows.add(new WorkloadRow(
                    nullToEmpty(f.getFacultyCode()),
                    nullToEmpty(f.getFullName()),
                    dept,
                    periods,
                    max,
                    remaining,
                    util,
                    status));
        }
        return List.copyOf(rows);
    }

    /** Convenience map: facultyId → assigned teaching periods. */
    public static Map<Long, Integer> assignedPeriodsByFaculty(List<TimetableEntry> entries) {
        Map<Long, Integer> map = new LinkedHashMap<>();
        for (TimetableEntry e : entries) {
            if (e.getFacultyId() != null) {
                map.merge(e.getFacultyId(), 1, Integer::sum);
            }
        }
        return Map.copyOf(map);
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
