package com.smartslot.scheduler.repair;

import com.smartslot.scheduler.model.ConflictExplanation;
import com.smartslot.scheduler.model.ConstraintId;
import com.smartslot.scheduler.model.ConstraintViolation;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.model.SolverOutcome;
import com.smartslot.scheduler.model.UnscheduledSession;
import com.smartslot.scheduler.repair.ConflictDiagnosis.ConflictCategory;
import com.smartslot.scheduler.repair.ConflictDiagnosis.ConflictSeverity;

import java.util.ArrayList;
import java.util.List;

/** Builds structured diagnoses from a scheduling result (not soft quality alone). */
public final class ConflictDiagnoser {

    private static final int MAX = 60;

    private ConflictDiagnoser() {
    }

    public static List<ConflictDiagnosis> diagnose(SchedulingResult result) {
        List<ConflictDiagnosis> out = new ArrayList<>();
        if (result == null) {
            return List.of();
        }
        int seq = 1;
        if (result.outcome() == SolverOutcome.TIMEOUT || result.outcome() == SolverOutcome.CANCELLED) {
            out.add(new ConflictDiagnosis(
                    "SEARCH-" + seq++,
                    ConstraintId.HC16_ASSIGNMENT_INTEGRITY,
                    ConflictCategory.SEARCH_LIMIT,
                    ConflictSeverity.WARNING,
                    null,
                    null, null, null, null,
                    List.of(),
                    "Search ended by " + result.outcome().name(),
                    "A timeout or cancellation does not prove the problem is infeasible.",
                    List.of("outcome=" + result.outcome(), "scheduled=" + result.assignments().size()),
                    false));
        }
        if (result.outcome() == SolverOutcome.PROVEN_INFEASIBLE) {
            out.add(new ConflictDiagnosis(
                    "INFEAS-" + seq++,
                    ConstraintId.HC16_ASSIGNMENT_INTEGRITY,
                    ConflictCategory.PROVEN_INFEASIBLE,
                    ConflictSeverity.ERROR,
                    null,
                    null, null, null, null,
                    List.of(),
                    "Exhaustive search proved infeasibility",
                    "No feasible complete assignment exists under the explored search space.",
                    List.of("outcome=PROVEN_INFEASIBLE"),
                    false));
        }
        for (ConstraintViolation v : result.violations()) {
            if (out.size() >= MAX) {
                break;
            }
            String sessionKey = resolveSessionKey(v, result.assignments());
            List<String> related = relatedSessions(result.assignments(), sessionKey, v);
            List<String> evidence = new ArrayList<>();
            evidence.add("constraint=" + v.constraintId());
            if (sessionKey != null) {
                evidence.add("session=" + sessionKey);
            }
            if (v.facultyId() != null) {
                evidence.add("facultyId=" + v.facultyId());
            }
            if (v.batchId() != null) {
                evidence.add("batchId=" + v.batchId());
            }
            if (v.roomId() != null) {
                evidence.add("roomId=" + v.roomId());
            }
            if (v.timeSlotId() != null) {
                evidence.add("timeSlotId=" + v.timeSlotId());
            }
            out.add(new ConflictDiagnosis(
                    "HV-" + seq++,
                    v.constraintId(),
                    ConflictCategory.HARD_VIOLATION,
                    ConflictSeverity.ERROR,
                    sessionKey,
                    v.facultyId(),
                    v.batchId(),
                    v.roomId(),
                    v.timeSlotId(),
                    related,
                    humanTitle(v.constraintId()),
                    v.message(),
                    evidence,
                    true));
        }
        for (UnscheduledSession u : result.unscheduled()) {
            if (out.size() >= MAX) {
                break;
            }
            ConstraintId id = u.primaryConstraint() == null
                    ? ConstraintId.HC16_ASSIGNMENT_INTEGRITY
                    : u.primaryConstraint();
            out.add(new ConflictDiagnosis(
                    "US-" + seq++,
                    id,
                    ConflictCategory.UNSCHEDULED_SESSION,
                    ConflictSeverity.WARNING,
                    u.occurrence().identityKey(),
                    u.occurrence().assignedFacultyId(),
                    u.occurrence().batchId(),
                    null,
                    null,
                    List.of(),
                    "Unscheduled required session",
                    u.reason(),
                    List.of(
                            "session=" + u.occurrence().identityKey(),
                            "requirementId=" + u.occurrence().requirementId(),
                            "periods=" + u.occurrence().periodsPerSession(),
                            "batchId=" + u.occurrence().batchId()),
                    true));
        }
        if (out.isEmpty() && result.isCompleteAndValid()
                && result.qualityScore() != null
                && result.qualityScore().isNumeric()
                && result.qualityScore().total() < 60.0) {
            out.add(new ConflictDiagnosis(
                    "SOFT-" + seq,
                    ConstraintId.HC16_ASSIGNMENT_INTEGRITY,
                    ConflictCategory.SOFT_QUALITY,
                    ConflictSeverity.INFO,
                    null,
                    null, null, null, null,
                    List.of(),
                    "Soft quality opportunity",
                    "Schedule is hard-constraint valid; quality score indicates soft-distribution room for improvement.",
                    List.of("quality=" + result.qualityScore().displayText()),
                    false));
        }
        return List.copyOf(out);
    }

    public static String humanTitle(ConstraintId id) {
        if (id == null) {
            return "Scheduling conflict";
        }
        return switch (id) {
            case HC01_FACULTY_COLLISION -> "Faculty double-booking";
            case HC02_BATCH_COLLISION -> "Batch double-booking";
            case HC03_ROOM_COLLISION -> "Room double-booking";
            case HC04_FACULTY_QUALIFICATION -> "Faculty not qualified";
            case HC05_FACULTY_AVAILABILITY -> "Faculty unavailable";
            case HC06_ROOM_CAPACITY -> "Insufficient room capacity";
            case HC07_ROOM_COMPATIBILITY -> "Incorrect room type";
            case HC08_SESSION_CONTINUITY -> "Non-contiguous laboratory/session block";
            case HC09_LUNCH_BREAK -> "Session crosses lunch / non-teaching gap";
            case HC10_FACULTY_WORKLOAD -> "Faculty workload exceeded";
            case HC11_TEACHING_DEMAND -> "Teaching demand incomplete or duplicated";
            case HC12_TERM_INTEGRITY -> "Academic-term inconsistency";
            case HC13_ASSIGNED_FACULTY -> "Mandatory faculty mismatch";
            case HC14_ACTIVE_RESOURCES -> "Inactive academic resource";
            case HC15_SLOT_VALIDITY -> "Invalid or non-teaching time slot";
            case HC16_ASSIGNMENT_INTEGRITY -> "Assignment integrity failure";
        };
    }

    public static List<ConflictDiagnosis> fromExplanations(List<ConflictExplanation> explanations) {
        List<ConflictDiagnosis> out = new ArrayList<>();
        int i = 1;
        for (ConflictExplanation e : explanations) {
            out.add(new ConflictDiagnosis(
                    "LEGACY-" + (i++),
                    e.constraintId(),
                    "ERROR".equals(e.severity())
                            ? ConflictCategory.HARD_VIOLATION
                            : ConflictCategory.UNSCHEDULED_SESSION,
                    "ERROR".equals(e.severity()) ? ConflictSeverity.ERROR : ConflictSeverity.WARNING,
                    e.sessionIdentity(),
                    null, null, null, null,
                    List.of(),
                    e.summary(),
                    e.detail(),
                    List.of(),
                    true));
        }
        return List.copyOf(out);
    }

    public static ScheduledAssignment findAssignment(
            List<ScheduledAssignment> assignments, String sessionKey) {
        if (sessionKey == null) {
            return null;
        }
        for (ScheduledAssignment a : assignments) {
            if (sessionKey.equals(a.occurrence().identityKey())
                    || sessionKey.equals(a.sessionGroupId())) {
                return a;
            }
        }
        return null;
    }

    private static String resolveSessionKey(ConstraintViolation v, List<ScheduledAssignment> assignments) {
        if (v.sessionGroupId() != null && !v.sessionGroupId().isBlank()) {
            return v.sessionGroupId();
        }
        if (v.facultyId() == null && v.roomId() == null && v.batchId() == null) {
            return null;
        }
        for (ScheduledAssignment a : assignments) {
            boolean facultyMatch = v.facultyId() == null || v.facultyId() == a.facultyId();
            boolean roomMatch = v.roomId() == null || v.roomId() == a.roomId();
            boolean batchMatch = v.batchId() == null || v.batchId() == a.occurrence().batchId();
            boolean slotMatch = v.timeSlotId() == null
                    || a.slots().stream().anyMatch(s -> v.timeSlotId().equals(s.getId()));
            if (facultyMatch && roomMatch && batchMatch && slotMatch) {
                return a.occurrence().identityKey();
            }
        }
        return null;
    }

    private static List<String> relatedSessions(
            List<ScheduledAssignment> assignments,
            String sessionKey,
            ConstraintViolation v) {
        if (sessionKey == null || v.timeSlotId() == null) {
            return List.of();
        }
        List<String> related = new ArrayList<>();
        for (ScheduledAssignment a : assignments) {
            String key = a.occurrence().identityKey();
            if (key.equals(sessionKey)) {
                continue;
            }
            boolean sameSlot = a.slots().stream().anyMatch(s -> v.timeSlotId().equals(s.getId()));
            if (!sameSlot) {
                continue;
            }
            if ((v.facultyId() != null && v.facultyId() == a.facultyId())
                    || (v.roomId() != null && v.roomId() == a.roomId())
                    || (v.batchId() != null && v.batchId() == a.occurrence().batchId())) {
                related.add(key);
            }
        }
        return related;
    }
}
