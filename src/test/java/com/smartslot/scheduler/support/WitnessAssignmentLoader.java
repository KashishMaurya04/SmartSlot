package com.smartslot.scheduler.support;

import com.smartslot.model.TimeSlot;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SessionOccurrence;

import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads the feasibility witness CSV into ScheduledAssignment objects for independent
 * validator testing. Witness rows are never used as solver-generated output.
 */
public final class WitnessAssignmentLoader {

    private WitnessAssignmentLoader() {
    }

    public static List<ScheduledAssignment> load(
            Path csvPath, ReferenceSchedulingFixture fixture, SchedulingProblem problem) throws Exception {
        Map<String, List<Row>> byGroup = new LinkedHashMap<>();
        try (BufferedReader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header == null) {
                throw new IllegalStateException("Witness CSV is empty");
            }
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] c = line.split(",", -1);
                Row row = new Row(
                        c[3], // requirement_key
                        Integer.parseInt(c[4]), // occurrence_number
                        c[5], // session_group_id
                        c[6], // faculty_code
                        c[7], // room_code
                        Integer.parseInt(c[8]), // weekday
                        Integer.parseInt(c[9]), // period
                        Integer.parseInt(c[10])); // period_offset
                byGroup.computeIfAbsent(row.sessionGroupId(), k -> new ArrayList<>()).add(row);
            }
        }

        Map<String, SessionOccurrence> occByKey = new HashMap<>();
        for (SessionOccurrence o : problem.occurrences()) {
            Long reqId = fixture.requirementId(requirementKeyForId(fixture, o.requirementId()));
            // Map by requirement id + occurrence index
            occByKey.put(o.requirementId() + "#" + o.occurrenceIndex(), o);
        }

        List<ScheduledAssignment> assignments = new ArrayList<>();
        for (Map.Entry<String, List<Row>> e : byGroup.entrySet()) {
            List<Row> rows = new ArrayList<>(e.getValue());
            rows.sort(Comparator.comparingInt(Row::periodOffset));
            Row first = rows.getFirst();
            Long reqId = fixture.requirementId(first.requirementKey());
            SessionOccurrence occurrence = occByKey.get(reqId + "#" + first.occurrenceNumber());
            if (occurrence == null) {
                throw new IllegalStateException("No occurrence for " + first.requirementKey()
                        + " #" + first.occurrenceNumber());
            }
            List<TimeSlot> slots = new ArrayList<>();
            for (Row r : rows) {
                TimeSlot slot = fixture.slot(r.weekday(), r.period());
                if (slot == null) {
                    throw new IllegalStateException("Missing slot " + r.weekday() + "-" + r.period());
                }
                slots.add(slot);
            }
            assignments.add(new ScheduledAssignment(
                    occurrence,
                    fixture.facultyId(first.facultyCode()),
                    fixture.roomId(first.roomCode()),
                    slots,
                    first.sessionGroupId()));
        }
        return assignments;
    }

    private static String requirementKeyForId(ReferenceSchedulingFixture fixture, long requirementId) {
        for (int i = 1; i <= 25; i++) {
            String key = "R" + String.format("%02d", i);
            if (requirementId == fixture.requirementId(key)) {
                return key;
            }
        }
        throw new IllegalStateException("Unknown requirement id " + requirementId);
    }

    private record Row(
            String requirementKey,
            int occurrenceNumber,
            String sessionGroupId,
            String facultyCode,
            String roomCode,
            int weekday,
            int period,
            int periodOffset) {
    }
}
