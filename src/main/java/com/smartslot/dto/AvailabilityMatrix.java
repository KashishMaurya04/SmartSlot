package com.smartslot.dto;

import com.smartslot.model.Faculty;
import com.smartslot.model.TimeSlot;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class AvailabilityMatrix {

    private final long academicTermId;
    private final Faculty faculty;
    private final List<TimeSlot> teachingSlots;
    private final Map<Long, AvailabilityCell> cellsBySlotId;

    public AvailabilityMatrix(
            long academicTermId,
            Faculty faculty,
            List<TimeSlot> teachingSlots,
            Map<Long, AvailabilityCell> cellsBySlotId) {
        this.academicTermId = academicTermId;
        this.faculty = Objects.requireNonNull(faculty);
        this.teachingSlots = List.copyOf(teachingSlots);
        this.cellsBySlotId = Map.copyOf(cellsBySlotId);
    }

    public long getAcademicTermId() {
        return academicTermId;
    }

    public Faculty getFaculty() {
        return faculty;
    }

    public List<TimeSlot> getTeachingSlots() {
        return teachingSlots;
    }

    public Map<Long, AvailabilityCell> getCellsBySlotId() {
        return cellsBySlotId;
    }

    public AvailabilityCell cellFor(long slotId) {
        return cellsBySlotId.getOrDefault(slotId, AvailabilityCell.MISSING);
    }
}
