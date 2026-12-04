package com.smartslot.service.leave;

import com.smartslot.model.TimetableEntry;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** One schedulable session group on a calendar day impacted by leave. */
public record AffectedSession(
        LocalDate calendarDate,
        String sessionGroupId,
        long subjectId,
        long batchId,
        List<TimetableEntry> entries) {

    public AffectedSession {
        Objects.requireNonNull(calendarDate, "calendarDate");
        Objects.requireNonNull(sessionGroupId, "sessionGroupId");
        entries = List.copyOf(entries);
    }
}