package com.smartslot.service.report;

import java.time.LocalDate;
import java.util.Optional;

/** Immutable filter bag for generating a report preview. */
public record ReportRequest(
        ReportType type,
        long academicTermId,
        Long timetableId,
        ReportViewMode timetableViewMode,
        Long batchId,
        Long facultyId,
        Long roomId,
        Long departmentId,
        LocalDate leaveFrom,
        LocalDate leaveTo) {

    public ReportRequest {
        if (type == null) {
            throw new IllegalArgumentException("type is required");
        }
        if (academicTermId <= 0) {
            throw new IllegalArgumentException("academicTermId must be positive");
        }
        if (timetableViewMode == null) {
            timetableViewMode = ReportViewMode.BATCH;
        }
    }

    public Optional<Long> optionalTimetableId() {
        return Optional.ofNullable(timetableId);
    }

    public Optional<Long> optionalBatchId() {
        return Optional.ofNullable(batchId);
    }

    public Optional<Long> optionalFacultyId() {
        return Optional.ofNullable(facultyId);
    }

    public Optional<Long> optionalRoomId() {
        return Optional.ofNullable(roomId);
    }

    public Optional<Long> optionalDepartmentId() {
        return Optional.ofNullable(departmentId);
    }
}
