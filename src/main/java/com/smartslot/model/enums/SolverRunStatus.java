package com.smartslot.model.enums;

public enum SolverRunStatus {
    RUNNING,
    COMPLETE,
    PARTIAL,
    TIMEOUT,
    CANCELLED,
    PROVEN_INFEASIBLE,
    FAILED;

    public static SolverRunStatus fromDatabase(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("SolverRunStatus value is required.");
        }
        return SolverRunStatus.valueOf(value.trim());
    }
}
