package com.smartslot.scheduler.repair;

import com.smartslot.model.Faculty;
import com.smartslot.model.Room;
import com.smartslot.model.TimeSlot;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingProblem;

import java.util.List;
import java.util.Objects;

/** Administrator-facing presentation helpers for ranked repairs. */
public final class RepairPresentation {

    private RepairPresentation() {
    }

    public static String typeLabel(RepairType type) {
        if (type == null) {
            return "Unknown repair";
        }
        return switch (type) {
            case RELOCATE_SESSION -> "Relocate session";
            case REASSIGN_ROOM -> "Reassign room";
            case REASSIGN_FACULTY -> "Reassign faculty";
            case INSERT_UNSCHEDULED -> "Insert unscheduled session";
            case SWAP_SESSIONS -> "Swap sessions";
        };
    }

    public static String qualityText(Double value) {
        if (value == null || value.isNaN() || value.isInfinite()) {
            return "Not available";
        }
        return String.format("%.1f", value);
    }

    public static String qualityDeltaText(Double before, Double after) {
        if (before == null || after == null || before.isNaN() || after.isNaN()) {
            return "N/A";
        }
        return String.format("%+.2f", after - before);
    }

    public static String listLabel(RepairRecommendation r, SchedulingProblem problem) {
        if (r == null) {
            return "";
        }
        String dest = destinationSummary(r.proposedAssignment(), problem);
        return typeLabel(r.repairType())
                + " · hard " + r.hardViolationsBefore() + "→" + r.hardViolationsAfter()
                + " · Δq " + qualityDeltaText(r.qualityBefore(), r.qualityAfter())
                + (dest.isBlank() ? "" : " · " + dest);
    }

    public static String detailText(RepairRecommendation r, SchedulingProblem problem) {
        Objects.requireNonNull(r, "r");
        StringBuilder sb = new StringBuilder();
        sb.append(typeLabel(r.repairType())).append('\n');
        sb.append("Session: ").append(r.affectedSessionKey()).append('\n');
        sb.append("Hard violations: ").append(r.hardViolationsBefore()).append(" → ")
                .append(r.hardViolationsAfter()).append('\n');
        sb.append("Unscheduled sessions: ").append(r.unscheduledBefore()).append(" → ")
                .append(r.unscheduledAfter()).append('\n');
        sb.append("Quality: ").append(qualityText(r.qualityBefore())).append(" → ")
                .append(qualityText(r.qualityAfter()))
                .append(" (Δ ").append(qualityDeltaText(r.qualityBefore(), r.qualityAfter())).append(")\n");
        sb.append("Sessions changed: ").append(r.sessionsChanged()).append('\n');
        if (r.rankingExplanation() != null && !r.rankingExplanation().isBlank()) {
            sb.append("Ranking: ").append(r.rankingExplanation()).append('\n');
        }
        if (!r.limitations().isEmpty()) {
            sb.append("Limitations:\n");
            for (String lim : r.limitations()) {
                sb.append("  • ").append(lim).append('\n');
            }
        }
        sb.append('\n').append(assignmentBlock("Original allocation", r.originalAssignment(), problem));
        sb.append('\n').append(assignmentBlock("Proposed allocation", r.proposedAssignment(), problem));
        sb.append('\n').append(changeSummary(r.originalAssignment(), r.proposedAssignment(), problem));
        return sb.toString();
    }

    public static String destinationSummary(ScheduledAssignment a, SchedulingProblem problem) {
        if (a == null || a.slots() == null || a.slots().isEmpty()) {
            return "";
        }
        TimeSlot first = a.slots().getFirst();
        TimeSlot last = a.slots().getLast();
        String room = roomLabel(problem, a.roomId());
        String day = weekdayName(first.getWeekday());
        String periods = a.slots().size() == 1
                ? ("P" + first.getPeriodNumber())
                : ("P" + first.getPeriodNumber() + "–P" + last.getPeriodNumber());
        return day + " " + periods + " @ " + room;
    }

    private static String assignmentBlock(
            String title, ScheduledAssignment a, SchedulingProblem problem) {
        StringBuilder sb = new StringBuilder();
        sb.append(title).append('\n');
        if (a == null) {
            sb.append("  (not available)\n");
            return sb.toString();
        }
        sb.append("  Faculty: ").append(facultyLabel(problem, a.facultyId())).append('\n');
        sb.append("  Room: ").append(roomLabel(problem, a.roomId())).append('\n');
        if (a.slots() == null || a.slots().isEmpty()) {
            sb.append("  Time: not available\n");
        } else {
            TimeSlot first = a.slots().getFirst();
            TimeSlot last = a.slots().getLast();
            sb.append("  Day: ").append(weekdayName(first.getWeekday())).append('\n');
            sb.append("  Period: ");
            if (a.slots().size() == 1) {
                sb.append(first.getPeriodNumber());
            } else {
                sb.append(first.getPeriodNumber()).append('–').append(last.getPeriodNumber());
            }
            sb.append(" (").append(first.getStartTime()).append('–').append(last.getEndTime()).append(")\n");
        }
        return sb.toString();
    }

    private static String changeSummary(
            ScheduledAssignment original, ScheduledAssignment proposed, SchedulingProblem problem) {
        StringBuilder sb = new StringBuilder("Change summary\n");
        if (original == null || proposed == null) {
            sb.append("  Insufficient assignment detail to compare resources.\n");
            return sb.toString();
        }
        appendChange(sb, "Faculty",
                facultyLabel(problem, original.facultyId()),
                facultyLabel(problem, proposed.facultyId()));
        appendChange(sb, "Room",
                roomLabel(problem, original.roomId()),
                roomLabel(problem, proposed.roomId()));
        appendChange(sb, "Time",
                destinationSummary(original, problem),
                destinationSummary(proposed, problem));
        return sb.toString();
    }

    private static void appendChange(StringBuilder sb, String label, String before, String after) {
        if (Objects.equals(before, after)) {
            sb.append("  ").append(label).append(": unchanged (").append(before).append(")\n");
        } else {
            sb.append("  ").append(label).append(": ").append(before).append(" → ").append(after).append('\n');
        }
    }

    private static String facultyLabel(SchedulingProblem problem, Long id) {
        if (id == null) {
            return "not available";
        }
        Faculty f = problem == null ? null : problem.faculty(id);
        if (f == null) {
            return "id " + id + " (name unavailable)";
        }
        return f.getFacultyCode() + " — " + f.getFullName();
    }

    private static String roomLabel(SchedulingProblem problem, Long id) {
        if (id == null) {
            return "not available";
        }
        Room r = problem == null ? null : problem.room(id);
        if (r == null) {
            return "id " + id + " (name unavailable)";
        }
        return r.getCode() + " — " + r.getName();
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
}
