package com.smartslot.scheduler.repair;

/** Supported bounded repair operations (Package 6A). */
public enum RepairType {
    RELOCATE_SESSION,
    REASSIGN_ROOM,
    REASSIGN_FACULTY,
    INSERT_UNSCHEDULED,
    SWAP_SESSIONS
}
