package com.smartslot.ui.scheduling;

import com.smartslot.scheduler.model.QualityScore;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.model.SolverOutcome;
import com.smartslot.service.TimetableSchedulingService;

/**
 * Pure presentation helpers for timetable generation results (unit-testable without Swing).
 */
public final class SchedulingResultFormatter {

    private SchedulingResultFormatter() {
    }

    public static boolean saveDraftEligible(SchedulingResult result) {
        return result != null
                && result.isCompleteAndValid()
                && result.qualityScore() != null
                && result.qualityScore().kind() == QualityScore.QualityKind.FINAL;
    }

    public static String emptyStateMessage() {
        return """
                How to generate a timetable
                ---------------------------
                1. Select an academic term and scheduling purpose.
                2. Choose Greedy or Backtracking (or use Compare Algorithms).
                3. Optionally adjust the timeout, then click Generate Timetable.
                4. Review completeness, quality, and the weekly preview below.
                5. Save Draft remains disabled until a complete, independently validated result is available.

                Preview generation never writes to the database.
                """;
    }

    public static String runningStateMessage() {
        return "Generating timetable… The workspace stays responsive. Use Cancel to stop cooperatively.";
    }

    public static String formatResult(
            SchedulingResult result,
            TimetableSchedulingService.PreparedRun prep,
            String algorithmLabel) {
        StringBuilder sb = new StringBuilder();
        if (prep != null) {
            for (String w : prep.warnings()) {
                sb.append("WARNING: ").append(w).append('\n');
            }
        }
        if (algorithmLabel != null && !algorithmLabel.isBlank()) {
            sb.append("Algorithm: ").append(algorithmLabel).append('\n');
        }
        sb.append("Outcome: ").append(result.outcome()).append('\n');

        int reqSessions = result.metrics().requiredSessions();
        int schSessions = result.metrics().scheduledSessions();
        int reqPeriods = result.metrics().requiredPeriods();
        int schPeriods = result.metrics().scheduledPeriods();
        double completeness = reqPeriods <= 0 ? 0.0 : (100.0 * schPeriods / reqPeriods);

        sb.append("Sessions: ").append(schSessions).append(" / ").append(reqSessions).append('\n');
        sb.append("Periods: ").append(schPeriods).append(" / ").append(reqPeriods).append('\n');
        sb.append(String.format("Completeness: %.1f%%%n", completeness));
        sb.append("Hard violations: ").append(result.metrics().hardViolations()).append('\n');
        sb.append("Unscheduled sessions: ").append(result.metrics().unscheduledSessions()).append('\n');
        if (result.qualityScore() != null) {
            sb.append("Quality: ").append(result.qualityScore().displayText());
            if (result.qualityScore().breakdown() != null) {
                var b = result.qualityScore().breakdown();
                sb.append('\n').append(String.format(
                        "  Breakdown — student gaps %.1f · faculty gaps %.1f · subject spread %.1f · daily %.1f · rooms %.1f · flexible load %.1f",
                        b.studentGaps(), b.facultyGaps(), b.subjectSpread(),
                        b.dailyBalance(), b.roomUtilization(), b.flexibleFacultyBalance()));
            }
            sb.append('\n');
        }
        sb.append("Runtime: ").append(result.metrics().durationMs()).append(" ms\n");
        sb.append("Candidate evaluations: ").append(result.metrics().candidateEvaluations()).append('\n');
        sb.append("Search nodes: ").append(result.metrics().searchNodes()).append('\n');
        sb.append("Search rollbacks (state undos after each explored child): ")
                .append(result.metrics().backtracks()).append('\n');
        if (result.outcome() == SolverOutcome.COMPLETE && result.violations().isEmpty()
                && result.unscheduled().isEmpty()) {
            sb.append('\n').append("All required sessions scheduled. No hard constraint violations detected.");
        } else if (result.outcome() == SolverOutcome.PARTIAL) {
            sb.append('\n').append("Partial result — not equivalent to a complete timetable.");
        }
        return sb.toString();
    }

    public static String formatComparison(
            TimetableSchedulingService.ComparisonResult cmp,
            TimetableSchedulingService.PreparedRun prep) {
        StringBuilder sb = new StringBuilder();
        if (cmp.parallel()) {
            sb.append("Mode: PARALLEL comparison\n");
            sb.append("Wall-clock: ").append(cmp.wallClockMs()).append(" ms");
            if (cmp.greedyTaskMs() != null) {
                sb.append(" · Greedy task: ").append(cmp.greedyTaskMs()).append(" ms");
            }
            if (cmp.backtrackingTaskMs() != null) {
                sb.append(" · Backtracking task: ").append(cmp.backtrackingTaskMs()).append(" ms");
            }
            sb.append("\nParallel wall-clock is not guaranteed to beat sequential on every machine.\n\n");
        } else {
            sb.append("Mode: SEQUENTIAL comparison");
            if (cmp.wallClockMs() >= 0) {
                sb.append(" · Wall-clock: ").append(cmp.wallClockMs()).append(" ms");
            }
            sb.append("\n\n");
        }
        sb.append("=== GREEDY ===\n");
        if (cmp.greedyError() != null) {
            sb.append("FAILED: ").append(cmp.greedyError()).append('\n');
        } else if (cmp.greedy() == null) {
            sb.append("No result.\n");
        } else {
            sb.append(formatResult(cmp.greedy(), prep, "Greedy"));
        }
        sb.append("\n\n=== BACKTRACKING ===\n");
        if (cmp.backtrackingError() != null) {
            sb.append("FAILED: ").append(cmp.backtrackingError()).append('\n');
        } else if (cmp.backtracking() == null) {
            sb.append("No result.\n");
        } else {
            sb.append(formatResult(cmp.backtracking(), prep, "Backtracking"));
        }
        sb.append("\n\nNote: Completeness, quality, and hard violations are separate metrics. ")
                .append("Search rollbacks count recursive occupancy undos, not only failed branches. ")
                .append("Backtracking is not automatically higher quality than Greedy — select the result to preview and save.");
        return sb.toString();
    }
}
