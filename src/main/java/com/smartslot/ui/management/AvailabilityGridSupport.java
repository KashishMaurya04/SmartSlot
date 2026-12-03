package com.smartslot.ui.management;

import com.smartslot.dto.AvailabilityCell;
import com.smartslot.dto.AvailabilityMatrix;
import com.smartslot.model.TimeSlot;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Pure helpers for building the faculty availability matrix UI model from teaching slots.
 * Separated from Swing so dynamic column/mapping behaviour can be regression-tested offline.
 */
public final class AvailabilityGridSupport {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private AvailabilityGridSupport() {
    }

    public record PeriodColumn(int periodNumber, String header, LocalTime startTime, LocalTime endTime) {
    }

    /**
     * Immutable view of weekday×period → time-slot id mapping used by the grid.
     */
    public record GridBlueprint(
            List<PeriodColumn> periodColumns,
            Map<String, Long> slotKeyToId,
            Map<Long, AvailabilityCell> cellsBySlotId) {

        public GridBlueprint {
            periodColumns = List.copyOf(periodColumns);
            slotKeyToId = Map.copyOf(slotKeyToId);
            cellsBySlotId = Map.copyOf(cellsBySlotId);
        }

        public int periodCount() {
            return periodColumns.size();
        }

        public int columnCount() {
            return periodColumns.size() + 1;
        }

        public Long slotIdAt(int weekday, int periodNumber) {
            return slotKeyToId.get(slotKey(weekday, periodNumber));
        }

        public AvailabilityCell cellAt(int weekday, int periodNumber) {
            Long id = slotIdAt(weekday, periodNumber);
            if (id == null) {
                return AvailabilityCell.NOT_APPLICABLE;
            }
            return cellsBySlotId.getOrDefault(id, AvailabilityCell.MISSING);
        }
    }

    public static String slotKey(int weekday, int periodNumber) {
        return weekday + ":" + periodNumber;
    }

    public static String formatHeader(int periodNumber, LocalTime start, LocalTime end) {
        String startText = start == null ? "?" : TIME.format(start);
        String endText = end == null ? "?" : TIME.format(end);
        return "P" + periodNumber + " " + startText + "–" + endText;
    }

    /**
     * Builds period columns and slot-key mapping from active teaching slots.
     * Period times are taken from the earliest weekday that defines that period number.
     */
    public static GridBlueprint fromMatrix(AvailabilityMatrix matrix) {
        Objects.requireNonNull(matrix, "matrix");
        return fromSlots(matrix.getTeachingSlots(), matrix.getCellsBySlotId());
    }

    public static GridBlueprint fromSlots(
            List<TimeSlot> teachingSlots, Map<Long, AvailabilityCell> cellsBySlotId) {
        List<TimeSlot> slots = teachingSlots == null ? List.of() : teachingSlots;
        Map<Long, AvailabilityCell> cells =
                cellsBySlotId == null ? Map.of() : cellsBySlotId;

        TreeMap<Integer, PeriodColumn> periods = new TreeMap<>();
        Map<String, Long> keyToId = new LinkedHashMap<>();
        for (TimeSlot slot : slots) {
            if (slot == null || slot.getId() == null) {
                continue;
            }
            int period = slot.getPeriodNumber();
            periods.putIfAbsent(
                    period,
                    new PeriodColumn(
                            period,
                            formatHeader(period, slot.getStartTime(), slot.getEndTime()),
                            slot.getStartTime(),
                            slot.getEndTime()));
            keyToId.put(slotKey(slot.getWeekday(), period), slot.getId());
        }

        Map<Long, AvailabilityCell> mappedCells = new LinkedHashMap<>();
        for (Long slotId : keyToId.values()) {
            mappedCells.put(slotId, cells.getOrDefault(slotId, AvailabilityCell.MISSING));
        }
        return new GridBlueprint(new ArrayList<>(periods.values()), keyToId, mappedCells);
    }
}
