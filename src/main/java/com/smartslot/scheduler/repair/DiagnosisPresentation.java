package com.smartslot.scheduler.repair;

import com.smartslot.model.Batch;
import com.smartslot.model.Faculty;
import com.smartslot.model.Room;
import com.smartslot.model.Subject;
import com.smartslot.model.TimeSlot;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;

import java.util.ArrayList;
import java.util.List;

/** Administrator-facing presentation of diagnoses without inventing missing names. */
public final class DiagnosisPresentation {

    private DiagnosisPresentation() {
    }

    public static String listLabel(ConflictDiagnosis d) {
        if (d == null) {
            return "";
        }
        return d.conflictId() + " · " + d.summary();
    }

    public static String detailText(
            ConflictDiagnosis d,
            SchedulingProblem problem,
            SchedulingResult source,
            boolean repairFound) {
        if (d == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(d.summary()).append('\n');
        sb.append("Category: ").append(categoryLabel(d.category()))
                .append(" · Severity: ").append(d.severity()).append('\n');
        sb.append("Constraint code: ").append(d.constraintId()).append('\n');
        sb.append(d.repairable()
                ? "Supported repair operations may apply to this conflict type.\n"
                : "This item is not handled by the supported repair operations.\n");
        sb.append(repairFound
                ? "A feasible ranked repair has been found for the current search.\n"
                : "No feasible ranked repair is currently selected/found for this focus.\n");
        sb.append('\n').append(d.detail()).append('\n');

        ScheduledAssignment assignment = null;
        if (source != null && d.affectedSessionKey() != null) {
            assignment = ConflictDiagnoser.findAssignment(source.assignments(), d.affectedSessionKey());
        }

        sb.append("\nAffected resources\n");
        if (d.affectedSessionKey() != null) {
            sb.append("  Session: ").append(d.affectedSessionKey()).append('\n');
        } else {
            sb.append("  Session: not identified in this diagnosis\n");
        }
        appendFaculty(sb, problem, firstNonNull(d.facultyId(), assignment == null ? null : assignment.facultyId()));
        Long batchId = firstNonNull(d.batchId(),
                assignment == null ? null : assignment.occurrence().batchId());
        appendBatch(sb, problem, batchId);
        Long subjectId = assignment == null ? null : assignment.occurrence().subjectId();
        appendSubject(sb, problem, subjectId);
        appendRoom(sb, problem, firstNonNull(d.roomId(), assignment == null ? null : assignment.roomId()));
        appendSlot(sb, problem, d.slotId(), assignment);

        if (!d.relatedSessionKeys().isEmpty()) {
            sb.append("\nRelated conflicting sessions\n");
            for (String key : d.relatedSessionKeys()) {
                sb.append("  • ").append(key).append('\n');
            }
        }

        List<String> evidence = cleanedEvidence(d.evidence());
        if (!evidence.isEmpty()) {
            sb.append("\nTechnical evidence\n");
            for (String e : evidence) {
                sb.append("  • ").append(e).append('\n');
            }
        }
        return sb.toString();
    }

    private static String categoryLabel(ConflictDiagnosis.ConflictCategory category) {
        return switch (category) {
            case HARD_VIOLATION -> "Hard constraint violation";
            case UNSCHEDULED_SESSION -> "Unscheduled session";
            case SOFT_QUALITY -> "Soft quality note";
            case SEARCH_LIMIT -> "Search limit";
            case PROVEN_INFEASIBLE -> "Proven infeasible";
        };
    }

    private static List<String> cleanedEvidence(List<String> evidence) {
        List<String> out = new ArrayList<>();
        for (String e : evidence) {
            if (e == null || e.isBlank()) {
                continue;
            }
            if (e.contains("=null") || e.endsWith("null")) {
                continue;
            }
            out.add(e);
        }
        return out;
    }

    private static void appendFaculty(StringBuilder sb, SchedulingProblem problem, Long id) {
        if (id == null) {
            return;
        }
        Faculty f = problem == null ? null : problem.faculty(id);
        if (f == null) {
            sb.append("  Faculty: id ").append(id).append(" (name unavailable)\n");
        } else {
            sb.append("  Faculty: ").append(f.getFacultyCode()).append(" — ").append(f.getFullName()).append('\n');
        }
    }

    private static void appendBatch(StringBuilder sb, SchedulingProblem problem, Long id) {
        if (id == null) {
            return;
        }
        Batch b = problem == null ? null : problem.batch(id);
        if (b == null) {
            sb.append("  Batch: id ").append(id).append(" (name unavailable)\n");
        } else {
            sb.append("  Batch: ").append(b.getCode()).append(" — ").append(b.getName()).append('\n');
        }
    }

    private static void appendSubject(StringBuilder sb, SchedulingProblem problem, Long id) {
        if (id == null) {
            return;
        }
        Subject s = problem == null ? null : problem.subject(id);
        if (s == null) {
            sb.append("  Subject: id ").append(id).append(" (name unavailable)\n");
        } else {
            sb.append("  Subject: ").append(s.getCode()).append(" — ").append(s.getName()).append('\n');
        }
    }

    private static void appendRoom(StringBuilder sb, SchedulingProblem problem, Long id) {
        if (id == null) {
            return;
        }
        Room r = problem == null ? null : problem.room(id);
        if (r == null) {
            sb.append("  Room: id ").append(id).append(" (name unavailable)\n");
        } else {
            sb.append("  Room: ").append(r.getCode()).append(" — ").append(r.getName()).append('\n');
        }
    }

    private static void appendSlot(
            StringBuilder sb,
            SchedulingProblem problem,
            Long slotId,
            ScheduledAssignment assignment) {
        if (assignment != null && !assignment.slots().isEmpty()) {
            TimeSlot first = assignment.slots().getFirst();
            TimeSlot last = assignment.slots().getLast();
            sb.append("  Time: ").append(weekdayName(first.getWeekday()))
                    .append(" period ").append(first.getPeriodNumber());
            if (assignment.slots().size() > 1) {
                sb.append("–").append(last.getPeriodNumber());
            }
            sb.append(" (").append(first.getStartTime()).append("–").append(last.getEndTime()).append(")\n");
            return;
        }
        if (slotId == null || problem == null) {
            return;
        }
        TimeSlot slot = problem.slot(slotId);
        if (slot == null) {
            sb.append("  Time slot: id ").append(slotId).append(" (details unavailable)\n");
        } else {
            sb.append("  Time: ").append(weekdayName(slot.getWeekday()))
                    .append(" period ").append(slot.getPeriodNumber())
                    .append(" (").append(slot.getStartTime()).append("–").append(slot.getEndTime()).append(")\n");
        }
    }

    private static String weekdayName(int iso) {
        return switch (iso) {
            case 1 -> "Monday";
            case 2 -> "Tuesday";
            case 3 -> "Wednesday";
            case 4 -> "Thursday";
            case 5 -> "Friday";
            case 6 -> "Saturday";
            case 7 -> "Sunday";
            default -> "Day " + iso;
        };
    }

    private static Long firstNonNull(Long a, Long b) {
        return a != null ? a : b;
    }
}
