package com.smartslot.service.leave;

import com.smartslot.model.FacultyLeave;

import java.util.List;
import java.util.Objects;

public record LeaveImpactReport(FacultyLeave leave, List<AffectedSession> affectedSessions) {

    public LeaveImpactReport {
        Objects.requireNonNull(leave, "leave");
        affectedSessions = List.copyOf(affectedSessions);
    }

    public int totalAffectedPeriods() {
        return affectedSessions.stream().mapToInt(s -> s.entries().size()).sum();
    }
}