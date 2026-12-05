package com.smartslot.service.report;

import com.smartslot.model.TeachingRequirement;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.TimetableEntry;
import com.smartslot.model.enums.RoomType;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SessionOccurrence;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rebuilds {@link ScheduledAssignment} groups from persisted timetable entries for validation.
 * <p>
 * Required room type, periods-per-session and priority are taken from the scheduling problem /
 * teaching requirements — never hardcoded to {@link RoomType#CLASSROOM}.
 */
public final class TimetableEntryAssignmentMapper {

    private static final Pattern GROUP = Pattern.compile("^R(\\d+)-O(\\d+)$");

    private TimetableEntryAssignmentMapper() {
    }

    public static List<ScheduledAssignment> toAssignments(
            List<TimetableEntry> entries,
            Map<Long, TimeSlot> slotsById,
            SchedulingProblem problem) {
        Map<Long, TeachingRequirement> requirements = new HashMap<>();
        Map<String, SessionOccurrence> byIdentity = new HashMap<>();
        if (problem != null) {
            for (SessionOccurrence o : problem.occurrences()) {
                byIdentity.put(o.identityKey(), o);
            }
        }
        return toAssignments(entries, slotsById, requirements, byIdentity);
    }

    public static List<ScheduledAssignment> toAssignments(
            List<TimetableEntry> entries,
            Map<Long, TimeSlot> slotsById,
            Map<Long, TeachingRequirement> requirementsById) {
        return toAssignments(entries, slotsById, requirementsById, Map.of());
    }

    public static List<ScheduledAssignment> toAssignments(
            List<TimetableEntry> entries,
            Map<Long, TimeSlot> slotsById,
            Map<Long, TeachingRequirement> requirementsById,
            Map<String, SessionOccurrence> occurrencesByIdentity) {
        if (entries == null || entries.isEmpty()) {
            return List.of();
        }
        Objects.requireNonNull(slotsById, "slotsById");
        Map<Long, TeachingRequirement> requirements =
                requirementsById == null ? Map.of() : requirementsById;
        Map<String, SessionOccurrence> byIdentity =
                occurrencesByIdentity == null ? Map.of() : occurrencesByIdentity;

        Map<String, List<TimetableEntry>> groups = new LinkedHashMap<>();
        for (TimetableEntry e : entries) {
            String key = e.getSessionGroupId() == null || e.getSessionGroupId().isBlank()
                    ? "E" + e.getId()
                    : e.getSessionGroupId();
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(e);
        }
        List<ScheduledAssignment> out = new ArrayList<>();
        for (Map.Entry<String, List<TimetableEntry>> g : groups.entrySet()) {
            List<TimetableEntry> group = new ArrayList<>(g.getValue());
            group.sort(Comparator.comparingInt(TimetableEntry::getPeriodOffset)
                    .thenComparing(e -> e.getTimeSlotId() == null ? 0L : e.getTimeSlotId()));
            TimetableEntry first = group.getFirst();
            List<TimeSlot> slots = new ArrayList<>();
            for (TimetableEntry e : group) {
                TimeSlot slot = slotsById.get(e.getTimeSlotId());
                if (slot == null) {
                    throw new IllegalStateException("Missing time slot id=" + e.getTimeSlotId());
                }
                slots.add(slot);
            }
            long reqId = first.getTeachingRequirementId() == null ? 0L : first.getTeachingRequirementId();
            int occurrenceIndex = 1;
            Matcher m = GROUP.matcher(g.getKey());
            if (m.matches()) {
                reqId = Long.parseLong(m.group(1));
                occurrenceIndex = Integer.parseInt(m.group(2));
            }
            SessionOccurrence occurrence = resolveOccurrence(
                    reqId, occurrenceIndex, slots.size(), first, requirements, byIdentity);
            out.add(new ScheduledAssignment(
                    occurrence,
                    first.getFacultyId() == null ? 0L : first.getFacultyId(),
                    first.getRoomId() == null ? 0L : first.getRoomId(),
                    slots,
                    g.getKey()));
        }
        return List.copyOf(out);
    }

    static SessionOccurrence resolveOccurrence(
            long reqId,
            int occurrenceIndex,
            int slotCount,
            TimetableEntry first,
            Map<Long, TeachingRequirement> requirements,
            Map<String, SessionOccurrence> byIdentity) {
        SessionOccurrence fromProblem = byIdentity.get(reqId + "#" + occurrenceIndex);
        if (fromProblem != null) {
            if (fromProblem.periodsPerSession() != slotCount) {
                // Persist may have a different period count than current demand — keep slot count
                // but preserve room type / batch / subject / faculty / priority from the problem.
                return new SessionOccurrence(
                        fromProblem.requirementId(),
                        fromProblem.occurrenceIndex(),
                        slotCount,
                        fromProblem.batchId(),
                        fromProblem.subjectId(),
                        fromProblem.assignedFacultyId(),
                        fromProblem.requiredRoomType(),
                        fromProblem.priority());
            }
            return fromProblem;
        }
        TeachingRequirement req = requirements.get(reqId);
        RoomType roomType = req != null && req.getRequiredRoomType() != null
                ? req.getRequiredRoomType()
                : RoomType.CLASSROOM;
        Long assignedFaculty = req != null ? req.getAssignedFacultyId() : first.getFacultyId();
        int priority = req != null ? req.getPriority() : 0;
        long batchId = first.getBatchId() != null
                ? first.getBatchId()
                : (req != null && req.getBatchId() != null ? req.getBatchId() : 0L);
        long subjectId = first.getSubjectId() != null
                ? first.getSubjectId()
                : (req != null && req.getSubjectId() != null ? req.getSubjectId() : 0L);
        return new SessionOccurrence(
                reqId,
                occurrenceIndex,
                slotCount,
                batchId,
                subjectId,
                assignedFaculty,
                roomType,
                priority);
    }
}
