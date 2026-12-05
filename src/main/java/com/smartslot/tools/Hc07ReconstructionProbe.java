package com.smartslot.tools;

import com.smartslot.app.ApplicationContext;
import com.smartslot.config.AppConfigResolver;
import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.model.Room;
import com.smartslot.model.Subject;
import com.smartslot.model.TeachingRequirement;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.TimetableEntry;
import com.smartslot.model.enums.RoomType;
import com.smartslot.model.enums.UserRole;
import com.smartslot.scheduler.validation.IndependentScheduleValidator;
import com.smartslot.scheduler.input.SchedulingInputPreparer;
import com.smartslot.scheduler.model.ConstraintViolation;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SessionOccurrence;
import com.smartslot.service.TimetableSchedulingService.SavedTimetableDetail;
import com.smartslot.service.report.TimetableEntryAssignmentMapper;

import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only diagnostic for saved-timetable HC07 reconstruction.
 * Does not mutate data. Credentials are never printed.
 */
public final class Hc07ReconstructionProbe {

    private Hc07ReconstructionProbe() {
    }

    public static void main(String[] args) {
        long timetableId = args.length > 0 ? Long.parseLong(args[0]) : 212L;
        ApplicationContext ctx = new ApplicationContext(AppConfigResolver.createDefault().resolve().config());
        ctx.getSessionManager().establish(new AuthenticatedUser(
                62L, "admin", "Probe", UserRole.ADMIN, Instant.now()));
        SavedTimetableDetail detail = ctx.getTimetableSchedulingService().loadSavedTimetable(timetableId);
        SchedulingProblem problem = SchedulingInputPreparer.fromSnapshot(detail.snapshot());
        Map<Long, TimeSlot> slots = new HashMap<>();
        for (TimeSlot s : detail.snapshot().getOrderedTeachingSlots()) {
            slots.put(s.getId(), s);
        }
        for (TimeSlot s : ctx.getAcademicServices().timeSlots().listAllOrdered()) {
            slots.putIfAbsent(s.getId(), s);
        }

        Map<Long, Room> rooms = new HashMap<>();
        for (Room r : ctx.getAcademicServices().rooms().listAll()) {
            rooms.put(r.getId(), r);
        }
        Map<Long, Subject> subjects = new HashMap<>();
        for (Subject s : ctx.getAcademicServices().subjects().listAll()) {
            subjects.put(s.getId(), s);
        }
        Map<Long, TeachingRequirement> requirements = new HashMap<>();
        for (TeachingRequirement r : detail.snapshot().getActiveRequirements()) {
            requirements.put(r.getId(), r);
        }

        List<ScheduledAssignment> buggy = reconstructAsClassrooms(detail.entries(), slots);
        List<ScheduledAssignment> fixed = TimetableEntryAssignmentMapper.toAssignments(
                detail.entries(), slots, problem);

        IndependentScheduleValidator.ValidationReport buggyReport =
                IndependentScheduleValidator.validate(problem, buggy);
        IndependentScheduleValidator.ValidationReport fixedReport =
                IndependentScheduleValidator.validate(problem, fixed);

        System.out.println("timetableId=" + timetableId);
        System.out.println("entries=" + detail.entries().size());
        System.out.println("buggy.completeAndValid=" + buggyReport.isCompleteAndValid()
                + " hard=" + buggyReport.violations().size()
                + " missing=" + buggyReport.missingOccurrences());
        System.out.println("fixed.completeAndValid=" + fixedReport.isCompleteAndValid()
                + " hard=" + fixedReport.violations().size()
                + " missing=" + fixedReport.missingOccurrences());

        System.out.println("--- buggy HC07 detail ---");
        for (ConstraintViolation v : buggyReport.violations()) {
            if (v.constraintId() != null && v.constraintId().name().contains("HC07")) {
                System.out.println(v.constraintId() + " | " + v.message()
                        + " | session=" + (v.sessionGroupId() == null ? "" : v.sessionGroupId()));
            }
        }

        Map<String, List<TimetableEntry>> groups = new LinkedHashMap<>();
        for (TimetableEntry e : detail.entries()) {
            String key = e.getSessionGroupId() == null ? "E" + e.getId() : e.getSessionGroupId();
            groups.computeIfAbsent(key, k -> new java.util.ArrayList<>()).add(e);
        }
        System.out.println("--- laboratory requirements vs assigned rooms ---");
        for (Map.Entry<String, List<TimetableEntry>> g : groups.entrySet()) {
            TimetableEntry first = g.getValue().getFirst();
            long reqId = first.getTeachingRequirementId() == null ? 0L : first.getTeachingRequirementId();
            TeachingRequirement req = requirements.get(reqId);
            if (req == null || req.getRequiredRoomType() != RoomType.LABORATORY) {
                continue;
            }
            Room room = rooms.get(first.getRoomId());
            Subject subject = subjects.get(first.getSubjectId());
            SessionOccurrence occ = problem.occurrences().stream()
                    .filter(o -> o.sessionGroupId().equals(g.getKey()))
                    .findFirst()
                    .orElse(null);
            System.out.println(String.join(" | ",
                    g.getKey(),
                    "reqId=" + reqId,
                    "subject=" + (subject == null ? "?" : subject.getCode()),
                    "required=" + req.getRequiredRoomType(),
                    "room=" + (room == null ? "?" : room.getCode()),
                    "actualType=" + (room == null ? "?" : room.getRoomType()),
                    "periods=" + g.getValue().size(),
                    "occRoomType=" + (occ == null ? "?" : occ.requiredRoomType())));
        }
        System.out.println("PROBE_DONE");
    }

    /** Intentionally buggy reconstruction used only to demonstrate the Phase 8.1 defect. */
    private static List<ScheduledAssignment> reconstructAsClassrooms(
            List<TimetableEntry> entries, Map<Long, TimeSlot> slots) {
        Map<String, List<TimetableEntry>> groups = new LinkedHashMap<>();
        for (TimetableEntry e : entries) {
            String key = e.getSessionGroupId() == null || e.getSessionGroupId().isBlank()
                    ? "E" + e.getId()
                    : e.getSessionGroupId();
            groups.computeIfAbsent(key, k -> new java.util.ArrayList<>()).add(e);
        }
        java.util.ArrayList<ScheduledAssignment> out = new java.util.ArrayList<>();
        for (Map.Entry<String, List<TimetableEntry>> g : groups.entrySet()) {
            List<TimetableEntry> group = new java.util.ArrayList<>(g.getValue());
            group.sort(java.util.Comparator.comparingInt(TimetableEntry::getPeriodOffset)
                    .thenComparing(e -> e.getTimeSlotId() == null ? 0L : e.getTimeSlotId()));
            TimetableEntry first = group.getFirst();
            List<TimeSlot> occupied = new java.util.ArrayList<>();
            for (TimetableEntry e : group) {
                occupied.add(slots.get(e.getTimeSlotId()));
            }
            long reqId = first.getTeachingRequirementId() == null ? 0L : first.getTeachingRequirementId();
            int occurrenceIndex = 1;
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("^R(\\d+)-O(\\d+)$").matcher(g.getKey());
            if (m.matches()) {
                reqId = Long.parseLong(m.group(1));
                occurrenceIndex = Integer.parseInt(m.group(2));
            }
            SessionOccurrence occ = new SessionOccurrence(
                    reqId,
                    occurrenceIndex,
                    occupied.size(),
                    first.getBatchId() == null ? 0L : first.getBatchId(),
                    first.getSubjectId() == null ? 0L : first.getSubjectId(),
                    first.getFacultyId(),
                    RoomType.CLASSROOM,
                    0);
            out.add(new ScheduledAssignment(
                    occ,
                    first.getFacultyId() == null ? 0L : first.getFacultyId(),
                    first.getRoomId() == null ? 0L : first.getRoomId(),
                    occupied,
                    g.getKey()));
        }
        return List.copyOf(out);
    }
}
