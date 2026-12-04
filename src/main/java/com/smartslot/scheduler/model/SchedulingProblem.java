package com.smartslot.scheduler.model;

import com.smartslot.model.Batch;
import com.smartslot.model.Faculty;
import com.smartslot.model.Room;
import com.smartslot.model.Subject;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.enums.RoomType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Immutable scheduling CSP prepared from a snapshot. */
public final class SchedulingProblem {

    private final long academicTermId;
    private final List<SessionOccurrence> occurrences;
    private final Map<Long, Faculty> facultyById;
    private final Map<Long, Batch> batchesById;
    private final Map<Long, Subject> subjectsById;
    private final Map<Long, Room> roomsById;
    private final Map<Long, TimeSlot> slotsById;
    private final List<TimeSlot> orderedTeachingSlots;
    private final Set<Long> availablePairs; // pack(facultyId, slotId)
    private final Set<Long> qualifiedPairs; // pack(facultyId, subjectId)
    private final Map<Integer, List<List<TimeSlot>>> windowsByDuration;

    public SchedulingProblem(
            long academicTermId,
            List<SessionOccurrence> occurrences,
            Map<Long, Faculty> facultyById,
            Map<Long, Batch> batchesById,
            Map<Long, Subject> subjectsById,
            Map<Long, Room> roomsById,
            Map<Long, TimeSlot> slotsById,
            List<TimeSlot> orderedTeachingSlots,
            Set<Long> availablePairs,
            Set<Long> qualifiedPairs,
            Map<Integer, List<List<TimeSlot>>> windowsByDuration) {
        this.academicTermId = academicTermId;
        this.occurrences = List.copyOf(occurrences);
        this.facultyById = Map.copyOf(facultyById);
        this.batchesById = Map.copyOf(batchesById);
        this.subjectsById = Map.copyOf(subjectsById);
        this.roomsById = Map.copyOf(roomsById);
        this.slotsById = Map.copyOf(slotsById);
        this.orderedTeachingSlots = List.copyOf(orderedTeachingSlots);
        this.availablePairs = Set.copyOf(availablePairs);
        this.qualifiedPairs = Set.copyOf(qualifiedPairs);
        Map<Integer, List<List<TimeSlot>>> windows = new HashMap<>();
        for (Map.Entry<Integer, List<List<TimeSlot>>> e : windowsByDuration.entrySet()) {
            List<List<TimeSlot>> copied = new ArrayList<>();
            for (List<TimeSlot> w : e.getValue()) {
                copied.add(List.copyOf(w));
            }
            windows.put(e.getKey(), List.copyOf(copied));
        }
        this.windowsByDuration = Collections.unmodifiableMap(windows);
    }

    public long academicTermId() {
        return academicTermId;
    }

    public List<SessionOccurrence> occurrences() {
        return occurrences;
    }

    public int requiredPeriods() {
        int total = 0;
        for (SessionOccurrence o : occurrences) {
            total += o.periodsPerSession();
        }
        return total;
    }

    public Faculty faculty(long id) {
        return facultyById.get(id);
    }

    public Batch batch(long id) {
        return batchesById.get(id);
    }

    public Subject subject(long id) {
        return subjectsById.get(id);
    }

    public Room room(long id) {
        return roomsById.get(id);
    }

    public TimeSlot slot(long id) {
        return slotsById.get(id);
    }

    public Map<Long, Faculty> facultyById() {
        return facultyById;
    }

    public Map<Long, Room> roomsById() {
        return roomsById;
    }

    public List<TimeSlot> orderedTeachingSlots() {
        return orderedTeachingSlots;
    }

    public boolean isAvailable(long facultyId, long slotId) {
        return availablePairs.contains(pack(facultyId, slotId));
    }

    public boolean isQualified(long facultyId, long subjectId) {
        return qualifiedPairs.contains(pack(facultyId, subjectId));
    }

    public List<List<TimeSlot>> windowsOfDuration(int duration) {
        return windowsByDuration.getOrDefault(duration, List.of());
    }

    public List<Long> eligibleFacultyIds(SessionOccurrence occurrence) {
        if (occurrence.assignedFacultyId() != null) {
            return List.of(occurrence.assignedFacultyId());
        }
        List<Long> ids = new ArrayList<>();
        for (Faculty f : facultyById.values()) {
            if (f.isActive() && isQualified(f.getId(), occurrence.subjectId())) {
                ids.add(f.getId());
            }
        }
        ids.sort(Long::compareTo);
        return ids;
    }

    public List<Long> eligibleRoomIds(SessionOccurrence occurrence) {
        Batch batch = batchesById.get(occurrence.batchId());
        int strength = batch == null ? Integer.MAX_VALUE : batch.getStudentStrength();
        RoomType needed = occurrence.requiredRoomType();
        List<Long> ids = new ArrayList<>();
        for (Room r : roomsById.values()) {
            if (!r.isActive()) {
                continue;
            }
            if (r.getRoomType() != needed) {
                continue;
            }
            if (r.getCapacity() < strength) {
                continue;
            }
            ids.add(r.getId());
        }
        ids.sort(Long::compareTo);
        return ids;
    }

    public static long pack(long a, long b) {
        return (a << 32) ^ (b & 0xffffffffL);
    }

    public static SchedulingProblem empty(long termId) {
        return new SchedulingProblem(
                termId, List.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of(),
                List.of(), Set.of(), Set.of(), Map.of());
    }
}
