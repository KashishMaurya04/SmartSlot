package com.smartslot.service.substitution;

import com.smartslot.model.Faculty;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.TimetableEntry;
import com.smartslot.service.leave.AffectedSession;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Human-readable substitution impact and ranking explanations. */
public final class SubstitutionExplainability {

    private SubstitutionExplainability() {
    }

    public static String sessionSummary(
            AffectedSession session,
            Faculty originalFaculty,
            Map<Long, String> subjectNames,
            Map<Long, String> batchNames,
            Map<Long, TimeSlot> slotsById) {
        Objects.requireNonNull(session, "session");
        StringBuilder sb = new StringBuilder();
        sb.append("Selected affected session\n");
        sb.append("  Session group: ").append(session.sessionGroupId()).append('\n');
        sb.append("  Date: ").append(session.calendarDate()).append('\n');
        sb.append("  Subject: ").append(named(subjectNames, session.subjectId())).append('\n');
        sb.append("  Batch: ").append(named(batchNames, session.batchId())).append('\n');
        sb.append("  Original faculty: ")
                .append(originalFaculty == null
                        ? "unavailable"
                        : originalFaculty.getFacultyCode() + " — " + originalFaculty.getFullName())
                .append('\n');
        sb.append("  Periods: ").append(periodText(session.entries(), slotsById)).append('\n');
        sb.append("  Ranking applies only to this session — not a joint multi-session assignment.\n");
        return sb.toString();
    }

    public static String rankingExplanation() {
        return """
                Ranking factors (deterministic):
                  1. Same department as absent faculty (preferred)
                  2. Lower projected weekly workload
                  3. Higher remaining weekly capacity
                  4. Fewer existing substitutions on this date
                  5. Faculty code (case-insensitive tie-break)
                """;
    }

    public static String eligibleBlock(List<EligibleSubstitute> eligible) {
        if (eligible == null || eligible.isEmpty()) {
            return "No eligible substitute for this affected session.\n"
                    + "This is not a claim of global infeasibility — only that no candidate passed "
                    + "qualification, availability, leave, clash and workload checks for this session.\n";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Ranked eligible substitutes (").append(eligible.size()).append(")\n");
        int rank = 1;
        for (EligibleSubstitute e : eligible) {
            int currentLoad = Math.max(0, e.projectedWeeklyPeriods() - 1); // approximate if 1 period; refined below
            sb.append("  ").append(rank++).append(". ")
                    .append(e.facultyCode()).append(" — ").append(e.fullName()).append('\n');
            sb.append("     Projected weekly load: ").append(e.projectedWeeklyPeriods()).append('\n');
            sb.append("     Remaining capacity: ")
                    .append(e.remainingCapacity() == Integer.MAX_VALUE ? "∞" : e.remainingCapacity())
                    .append('\n');
            sb.append("     Substitutions already on date: ").append(e.existingSubstitutionsOnDate()).append('\n');
            sb.append("     Same department: ").append(e.sameDepartment() ? "Yes" : "No").append('\n');
        }
        return sb.toString();
    }

    public static String eligibleBlock(
            List<EligibleSubstitute> eligible, int periodsInSession) {
        if (eligible == null || eligible.isEmpty()) {
            return eligibleBlock(eligible);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Ranked eligible substitutes (").append(eligible.size()).append(")\n");
        int rank = 1;
        int add = Math.max(1, periodsInSession);
        for (EligibleSubstitute e : eligible) {
            int current = Math.max(0, e.projectedWeeklyPeriods() - add);
            sb.append("  ").append(rank++).append(". ")
                    .append(e.facultyCode()).append(" — ").append(e.fullName()).append('\n');
            sb.append("     Current weekly load: ").append(current).append('\n');
            sb.append("     Projected weekly load: ").append(e.projectedWeeklyPeriods()).append('\n');
            sb.append("     Remaining capacity after assignment: ")
                    .append(e.remainingCapacity() == Integer.MAX_VALUE ? "∞" : e.remainingCapacity())
                    .append('\n');
            sb.append("     Substitutions already on date: ").append(e.existingSubstitutionsOnDate()).append('\n');
            sb.append("     Same department: ").append(e.sameDepartment() ? "Yes" : "No").append('\n');
        }
        return sb.toString();
    }

    public static String rejectedBlock(List<RejectedSubstitute> rejected) {
        if (rejected == null || rejected.isEmpty()) {
            return "No rejected candidates recorded for this search.\n";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Rejected candidates (").append(rejected.size()).append(")\n");
        for (RejectedSubstitute r : rejected) {
            sb.append("  • ").append(r.facultyCode()).append(": ").append(r.reason()).append('\n');
        }
        return sb.toString();
    }

    private static String named(Map<Long, String> names, long id) {
        if (names != null && names.containsKey(id)) {
            return names.get(id);
        }
        return "id " + id;
    }

    private static String periodText(List<TimetableEntry> entries, Map<Long, TimeSlot> slotsById) {
        if (entries == null || entries.isEmpty()) {
            return "none";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < entries.size(); i++) {
            TimetableEntry e = entries.get(i);
            TimeSlot slot = slotsById == null ? null : slotsById.get(e.getTimeSlotId());
            if (i > 0) {
                sb.append(", ");
            }
            if (slot == null) {
                sb.append("slot ").append(e.getTimeSlotId());
            } else {
                sb.append("P").append(slot.getPeriodNumber())
                        .append(" (").append(slot.getStartTime()).append('–').append(slot.getEndTime()).append(')');
            }
        }
        return sb.toString();
    }
}
