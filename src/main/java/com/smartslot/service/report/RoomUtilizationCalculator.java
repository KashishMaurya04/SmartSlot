package com.smartslot.service.report;

import com.smartslot.model.Room;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.TimetableEntry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Room timetable-slot utilization.
 * <p>
 * Formula: utilization% = occupiedTeachingPeriods / eligibleTeachingSlots × 100
 * where eligibleTeachingSlots = count of active teaching slots in the weekly template
 * (lunch / non-teaching slots excluded from the denominator).
 * This measures timetable-slot occupancy, not physical student headcount.
 */
public final class RoomUtilizationCalculator {

    private RoomUtilizationCalculator() {
    }

    public record UtilizationRow(
            String roomCode,
            String roomName,
            String roomType,
            int capacity,
            int occupiedPeriods,
            int eligibleTeachingSlots,
            int availablePeriods,
            double utilizationPercent) {
    }

    public static int countEligibleTeachingSlots(List<TimeSlot> slots) {
        if (slots == null) {
            return 0;
        }
        int n = 0;
        for (TimeSlot s : slots) {
            if (s != null && s.isActive() && s.isTeachingSlot()) {
                n++;
            }
        }
        return n;
    }

    public static List<UtilizationRow> calculate(
            List<Room> rooms,
            List<TimetableEntry> entries,
            List<TimeSlot> allSlots) {
        Objects.requireNonNull(rooms, "rooms");
        Objects.requireNonNull(entries, "entries");
        int denominator = countEligibleTeachingSlots(allSlots);
        Map<Long, Integer> occupied = new HashMap<>();
        Map<Long, TimeSlot> slotById = new HashMap<>();
        if (allSlots != null) {
            for (TimeSlot s : allSlots) {
                if (s.getId() != null) {
                    slotById.put(s.getId(), s);
                }
            }
        }
        for (TimetableEntry e : entries) {
            if (e.getRoomId() == null || e.getTimeSlotId() == null) {
                continue;
            }
            TimeSlot slot = slotById.get(e.getTimeSlotId());
            if (slot != null && !slot.isTeachingSlot()) {
                continue;
            }
            occupied.merge(e.getRoomId(), 1, Integer::sum);
        }
        List<Room> ordered = new ArrayList<>(rooms);
        ordered.sort(Comparator.comparing(r -> r.getCode() == null ? "" : r.getCode()));
        List<UtilizationRow> rows = new ArrayList<>();
        for (Room r : ordered) {
            if (r.getId() == null) {
                continue;
            }
            int occ = occupied.getOrDefault(r.getId(), 0);
            int available = Math.max(0, denominator - occ);
            double util = denominator == 0 ? 0.0 : (occ * 100.0) / denominator;
            rows.add(new UtilizationRow(
                    nullToEmpty(r.getCode()),
                    nullToEmpty(r.getName()),
                    r.getRoomType() == null ? "" : r.getRoomType().name(),
                    r.getCapacity(),
                    occ,
                    denominator,
                    available,
                    util));
        }
        return List.copyOf(rows);
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
