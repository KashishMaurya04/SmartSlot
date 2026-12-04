package com.smartslot.scheduler.constraint;

import com.smartslot.model.TimeSlot;
import com.smartslot.scheduler.model.ScheduledAssignment;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Mutable occupancy indexes with undo stack for backtracking. */
public final class OccupancyState {

    private final Set<Long> facultyBusy = new HashSet<>();
    private final Set<Long> batchBusy = new HashSet<>();
    private final Set<Long> roomBusy = new HashSet<>();
    private final Map<Long, Integer> facultyLoad = new HashMap<>();
    private final Set<String> scheduledIdentities = new HashSet<>();
    private final Deque<ScheduledAssignment> undo = new ArrayDeque<>();

    public boolean isFacultyBusy(long facultyId, long slotId) {
        return facultyBusy.contains(pack(facultyId, slotId));
    }

    public boolean isBatchBusy(long batchId, long slotId) {
        return batchBusy.contains(pack(batchId, slotId));
    }

    public boolean isRoomBusy(long roomId, long slotId) {
        return roomBusy.contains(pack(roomId, slotId));
    }

    public int facultyLoad(long facultyId) {
        return facultyLoad.getOrDefault(facultyId, 0);
    }

    public boolean isOccurrenceScheduled(String identity) {
        return scheduledIdentities.contains(identity);
    }

    public void assign(ScheduledAssignment assignment) {
        String id = assignment.occurrence().identityKey();
        if (!scheduledIdentities.add(id)) {
            throw new IllegalStateException("Occurrence already scheduled: " + id);
        }
        long facultyId = assignment.facultyId();
        long batchId = assignment.occurrence().batchId();
        long roomId = assignment.roomId();
        for (TimeSlot slot : assignment.slots()) {
            long sid = slot.getId();
            facultyBusy.add(pack(facultyId, sid));
            batchBusy.add(pack(batchId, sid));
            roomBusy.add(pack(roomId, sid));
        }
        facultyLoad.merge(facultyId, assignment.occupiedPeriods(), Integer::sum);
        undo.push(assignment);
    }

    public void unassignLast() {
        ScheduledAssignment assignment = undo.pop();
        scheduledIdentities.remove(assignment.occurrence().identityKey());
        long facultyId = assignment.facultyId();
        long batchId = assignment.occurrence().batchId();
        long roomId = assignment.roomId();
        for (TimeSlot slot : assignment.slots()) {
            long sid = slot.getId();
            facultyBusy.remove(pack(facultyId, sid));
            batchBusy.remove(pack(batchId, sid));
            roomBusy.remove(pack(roomId, sid));
        }
        int load = facultyLoad.getOrDefault(facultyId, 0) - assignment.occupiedPeriods();
        if (load <= 0) {
            facultyLoad.remove(facultyId);
        } else {
            facultyLoad.put(facultyId, load);
        }
    }

    public int assignedCount() {
        return scheduledIdentities.size();
    }

    private static long pack(long a, long b) {
        return (a << 32) ^ (b & 0xffffffffL);
    }
}
