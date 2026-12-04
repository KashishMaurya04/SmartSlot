package com.smartslot.scheduler.model;

/** Terminal status of a scheduling algorithm run. */
public enum SolverOutcome {
    COMPLETE,
    PARTIAL,
    TIMEOUT,
    CANCELLED,
    PROVEN_INFEASIBLE,
    FAILED
}
