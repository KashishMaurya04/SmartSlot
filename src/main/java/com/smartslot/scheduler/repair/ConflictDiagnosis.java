package com.smartslot.scheduler.repair;

import com.smartslot.scheduler.model.ConstraintId;

import java.util.List;
import java.util.Objects;

/**
 * Structured conflict diagnosis distinct from soft quality issues and timeouts.
 */
public record ConflictDiagnosis(
        String conflictId,
        ConstraintId constraintId,
        ConflictCategory category,
        ConflictSeverity severity,
        String affectedSessionKey,
        Long facultyId,
        Long batchId,
        Long roomId,
        Long slotId,
        List<String> relatedSessionKeys,
        String summary,
        String detail,
        List<String> evidence,
        boolean repairable) {

    public ConflictDiagnosis {
        Objects.requireNonNull(conflictId, "conflictId");
        Objects.requireNonNull(constraintId, "constraintId");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(severity, "severity");
        relatedSessionKeys = List.copyOf(relatedSessionKeys == null ? List.of() : relatedSessionKeys);
        evidence = List.copyOf(evidence == null ? List.of() : evidence);
        summary = summary == null ? "" : summary;
        detail = detail == null ? "" : detail;
    }

    public enum ConflictCategory {
        HARD_VIOLATION,
        UNSCHEDULED_SESSION,
        SOFT_QUALITY,
        SEARCH_LIMIT,
        PROVEN_INFEASIBLE
    }

    public enum ConflictSeverity {
        ERROR,
        WARNING,
        INFO
    }
}
