package com.smartslot.service.support;

import com.smartslot.model.TimetableEntry;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.model.TimeSlot;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;

/**
 * Canonical schedule content fingerprint for duplicate detection.
 * Ignores generated entry IDs and session_group UUIDs; preserves teaching requirement,
 * resources, time slots and period offsets.
 */
public final class ScheduleContentFingerprint {

    private ScheduleContentFingerprint() {
    }

    public static String fromAssignments(List<ScheduledAssignment> assignments) {
        List<String> lines = new ArrayList<>();
        for (ScheduledAssignment a : assignments) {
            int offset = 0;
            for (TimeSlot slot : a.slots()) {
                lines.add(line(
                        a.occurrence().requirementId(),
                        a.occurrence().batchId(),
                        a.occurrence().subjectId(),
                        a.facultyId(),
                        a.roomId(),
                        slot.getId(),
                        offset++));
            }
        }
        return digest(lines);
    }

    public static String fromEntries(List<TimetableEntry> entries) {
        List<String> lines = new ArrayList<>();
        for (TimetableEntry e : entries) {
            lines.add(line(
                    e.getTeachingRequirementId(),
                    e.getBatchId(),
                    e.getSubjectId(),
                    e.getFacultyId(),
                    e.getRoomId(),
                    e.getTimeSlotId(),
                    e.getPeriodOffset()));
        }
        return digest(lines);
    }

    private static String line(
            Long requirementId,
            Long batchId,
            Long subjectId,
            Long facultyId,
            Long roomId,
            Long timeSlotId,
            int periodOffset) {
        return requirementId + "|"
                + batchId + "|"
                + subjectId + "|"
                + facultyId + "|"
                + roomId + "|"
                + timeSlotId + "|"
                + periodOffset;
    }

    private static String digest(List<String> lines) {
        lines.sort(Comparator.naturalOrder());
        return sha256(String.join("\n", lines));
    }

    private static String sha256(String payload) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(md.digest());
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to fingerprint schedule content.", ex);
        }
    }
}
