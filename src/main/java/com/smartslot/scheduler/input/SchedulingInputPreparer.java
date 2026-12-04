package com.smartslot.scheduler.input;

import com.smartslot.dto.SchedulingSnapshot;
import com.smartslot.model.Batch;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyAvailability;
import com.smartslot.model.FacultySubject;
import com.smartslot.model.Room;
import com.smartslot.model.Subject;
import com.smartslot.model.TeachingRequirement;
import com.smartslot.model.TimeSlot;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SessionOccurrence;
import com.smartslot.service.support.TimeSlotOverlap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Builds an immutable {@link SchedulingProblem} from a transactional snapshot. */
public final class SchedulingInputPreparer {

    private SchedulingInputPreparer() {
    }

    public static SchedulingProblem fromSnapshot(SchedulingSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        long termId = snapshot.getAcademicTerm().getId();

        Map<Long, Faculty> facultyById = indexFaculty(snapshot.getActiveFaculty());
        Map<Long, Batch> batchesById = indexBatches(snapshot.getActiveBatches());
        Map<Long, Subject> subjectsById = indexSubjects(snapshot.getActiveSubjects());
        Map<Long, Room> roomsById = indexRooms(snapshot.getActiveRooms());
        List<TimeSlot> teachingSlots = snapshot.getOrderedTeachingSlots().stream()
                .filter(s -> s.isActive() && s.isTeachingSlot())
                .sorted(Comparator
                        .comparingInt(TimeSlot::getWeekday)
                        .thenComparingInt(TimeSlot::getPeriodNumber))
                .toList();
        Map<Long, TimeSlot> slotsById = teachingSlots.stream()
                .collect(Collectors.toMap(TimeSlot::getId, s -> s, (a, b) -> a, HashMap::new));

        Set<Long> available = new HashSet<>();
        for (FacultyAvailability a : snapshot.getAvailability()) {
            if (a.isAvailable() && a.getFacultyId() != null && a.getTimeSlotId() != null) {
                available.add(SchedulingProblem.pack(a.getFacultyId(), a.getTimeSlotId()));
            }
        }

        Set<Long> qualified = new HashSet<>();
        for (FacultySubject q : snapshot.getQualifications()) {
            if (q.getFacultyId() != null && q.getSubjectId() != null) {
                qualified.add(SchedulingProblem.pack(q.getFacultyId(), q.getSubjectId()));
            }
        }

        List<SessionOccurrence> occurrences = new ArrayList<>();
        int maxDuration = 1;
        for (TeachingRequirement req : snapshot.getActiveRequirements()) {
            if (!req.isActive()) {
                continue;
            }
            if (!termIdEquals(req.getAcademicTermId(), termId)) {
                continue;
            }
            maxDuration = Math.max(maxDuration, req.getPeriodsPerSession());
            for (int i = 1; i <= req.getSessionsPerWeek(); i++) {
                occurrences.add(new SessionOccurrence(
                        req.getId(),
                        i,
                        req.getPeriodsPerSession(),
                        req.getBatchId(),
                        req.getSubjectId(),
                        req.getAssignedFacultyId(),
                        req.getRequiredRoomType(),
                        req.getPriority()));
            }
        }
        occurrences.sort(Comparator
                .comparingLong(SessionOccurrence::requirementId)
                .thenComparingInt(SessionOccurrence::occurrenceIndex));

        Map<Integer, List<List<TimeSlot>>> windows = ensureDurationWindows(teachingSlots, maxDuration);

        return new SchedulingProblem(
                termId,
                occurrences,
                facultyById,
                batchesById,
                subjectsById,
                roomsById,
                slotsById,
                teachingSlots,
                available,
                qualified,
                windows);
    }

    private static Map<Integer, List<List<TimeSlot>>> buildWindows(List<TimeSlot> teachingSlots) {
        Map<Integer, List<TimeSlot>> byDay = new HashMap<>();
        for (TimeSlot slot : teachingSlots) {
            byDay.computeIfAbsent(slot.getWeekday(), k -> new ArrayList<>()).add(slot);
        }
        Set<Integer> durations = new HashSet<>();
        durations.add(1);
        durations.add(2);
        Map<Integer, List<List<TimeSlot>>> result = new HashMap<>();
        for (int duration : durations) {
            List<List<TimeSlot>> windows = new ArrayList<>();
            for (List<TimeSlot> daySlots : byDay.values()) {
                daySlots.sort(Comparator.comparingInt(TimeSlot::getPeriodNumber));
                for (int i = 0; i + duration - 1 < daySlots.size(); i++) {
                    List<TimeSlot> window = daySlots.subList(i, i + duration);
                    if (isContiguous(window)) {
                        windows.add(List.copyOf(window));
                    }
                }
            }
            windows.sort(Comparator
                    .comparingInt((List<TimeSlot> w) -> w.getFirst().getWeekday())
                    .thenComparingInt(w -> w.getFirst().getPeriodNumber()));
            result.put(duration, windows);
        }
        // Also build for other durations present in occurrences dynamically via max
        return result;
    }

    /** Ensures windows exist for a specific duration (e.g. 3). */
    public static Map<Integer, List<List<TimeSlot>>> ensureDurationWindows(
            List<TimeSlot> teachingSlots, int maxDuration) {
        Map<Integer, List<List<TimeSlot>>> base = buildWindows(teachingSlots);
        Map<Integer, List<TimeSlot>> byDay = new HashMap<>();
        for (TimeSlot slot : teachingSlots) {
            byDay.computeIfAbsent(slot.getWeekday(), k -> new ArrayList<>()).add(slot);
        }
        for (int duration = 1; duration <= maxDuration; duration++) {
            if (base.containsKey(duration)) {
                continue;
            }
            List<List<TimeSlot>> windows = new ArrayList<>();
            for (List<TimeSlot> daySlots : byDay.values()) {
                daySlots.sort(Comparator.comparingInt(TimeSlot::getPeriodNumber));
                for (int i = 0; i + duration - 1 < daySlots.size(); i++) {
                    List<TimeSlot> window = daySlots.subList(i, i + duration);
                    if (isContiguous(window)) {
                        windows.add(List.copyOf(window));
                    }
                }
            }
            windows.sort(Comparator
                    .comparingInt((List<TimeSlot> w) -> w.getFirst().getWeekday())
                    .thenComparingInt(w -> w.getFirst().getPeriodNumber()));
            base.put(duration, windows);
        }
        return base;
    }

    private static boolean isContiguous(List<TimeSlot> window) {
        for (int i = 1; i < window.size(); i++) {
            if (!TimeSlotOverlap.areAdjacentTeaching(window.get(i - 1), window.get(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean termIdEquals(Long reqTermId, long termId) {
        return reqTermId != null && reqTermId == termId;
    }

    private static Map<Long, Faculty> indexFaculty(List<Faculty> list) {
        Map<Long, Faculty> map = new HashMap<>();
        for (Faculty f : list) {
            if (f.getId() != null) {
                map.put(f.getId(), f);
            }
        }
        return map;
    }

    private static Map<Long, Batch> indexBatches(List<Batch> list) {
        Map<Long, Batch> map = new HashMap<>();
        for (Batch b : list) {
            if (b.getId() != null) {
                map.put(b.getId(), b);
            }
        }
        return map;
    }

    private static Map<Long, Subject> indexSubjects(List<Subject> list) {
        Map<Long, Subject> map = new HashMap<>();
        for (Subject s : list) {
            if (s.getId() != null) {
                map.put(s.getId(), s);
            }
        }
        return map;
    }

    private static Map<Long, Room> indexRooms(List<Room> list) {
        Map<Long, Room> map = new HashMap<>();
        for (Room r : list) {
            if (r.getId() != null) {
                map.put(r.getId(), r);
            }
        }
        return map;
    }
}
