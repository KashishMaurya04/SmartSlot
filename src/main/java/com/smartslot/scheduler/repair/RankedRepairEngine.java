package com.smartslot.scheduler.repair;

import com.smartslot.model.TimeSlot;
import com.smartslot.scheduler.constraint.CandidateGenerator;
import com.smartslot.scheduler.constraint.OccupancyState;
import com.smartslot.scheduler.model.CancellationToken;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.model.SessionOccurrence;
import com.smartslot.scheduler.model.UnscheduledSession;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Deterministic bounded repair search. Every recommendation is independently rebuilt and validated.
 */
public final class RankedRepairEngine {

    private RankedRepairEngine() {
    }

    public static List<RepairRecommendation> recommend(
            SchedulingProblem problem,
            SchedulingResult source,
            ConflictDiagnosis focus,
            SchedulingConfiguration configuration,
            RepairSearchBudget budget) {
        Objects.requireNonNull(problem, "problem");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(budget, "budget");
        SchedulingConfiguration cfg = configuration == null
                ? SchedulingConfiguration.defaults()
                : configuration;
        long deadline = System.nanoTime() + budget.timeoutMs() * 1_000_000L;
        CancellationToken token = budget.cancellationToken();

        List<RepairRecommendation> proposals = new ArrayList<>();
        int beforeViol = source.violations().size();
        int beforeUnsched = source.unscheduled().size();
        Double qualityBefore = source.qualityScore() != null && source.qualityScore().isNumeric()
                ? source.qualityScore().total()
                : null;

        if (focus != null && focus.category() == ConflictDiagnosis.ConflictCategory.UNSCHEDULED_SESSION) {
            collectInsertions(problem, source, focus, cfg, budget, deadline, token, proposals,
                    beforeViol, beforeUnsched, qualityBefore);
        }
        if (focus != null && focus.affectedSessionKey() != null) {
            ScheduledAssignment original = ConflictDiagnoser.findAssignment(
                    source.assignments(), focus.affectedSessionKey());
            if (original != null) {
                collectRelocationsAndReassigns(
                        problem, source, original, cfg, budget, deadline, token, proposals,
                        beforeViol, beforeUnsched, qualityBefore);
            }
        }
        if (focus == null) {
            for (UnscheduledSession u : source.unscheduled()) {
                if (proposals.size() >= budget.maxRecommendations()) {
                    break;
                }
                ConflictDiagnosis synthetic = new ConflictDiagnosis(
                        "TMP",
                        u.primaryConstraint() == null
                                ? com.smartslot.scheduler.model.ConstraintId.HC16_ASSIGNMENT_INTEGRITY
                                : u.primaryConstraint(),
                        ConflictDiagnosis.ConflictCategory.UNSCHEDULED_SESSION,
                        ConflictDiagnosis.ConflictSeverity.WARNING,
                        u.occurrence().identityKey(),
                        u.occurrence().assignedFacultyId(),
                        u.occurrence().batchId(),
                        null, null, List.of(), u.reason(), u.reason(), List.of(), true);
                collectInsertions(problem, source, synthetic, cfg, budget, deadline, token, proposals,
                        beforeViol, beforeUnsched, qualityBefore);
            }
            for (ScheduledAssignment a : source.assignments()) {
                if (proposals.size() >= budget.maxRecommendations()) {
                    break;
                }
                collectRelocationsAndReassigns(
                        problem, source, a, cfg, budget, deadline, token, proposals,
                        beforeViol, beforeUnsched, qualityBefore);
            }
        }

        proposals.sort(RANK);
        if (proposals.size() > budget.maxRecommendations()) {
            return List.copyOf(proposals.subList(0, budget.maxRecommendations()));
        }
        return List.copyOf(proposals);
    }

    private static final Comparator<RepairRecommendation> RANK = Comparator
            .comparingInt((RepairRecommendation r) -> r.hardViolationsAfter())
            .thenComparingInt(RepairRecommendation::unscheduledAfter)
            .thenComparingInt(RepairRecommendation::sessionsChanged)
            .thenComparing((RepairRecommendation r) -> -r.qualityDelta())
            .thenComparing(RepairRecommendation::repairType)
            .thenComparing(RepairRecommendation::affectedSessionKey)
            .thenComparing(RepairRecommendation::recommendationId);

    private static void collectInsertions(
            SchedulingProblem problem,
            SchedulingResult source,
            ConflictDiagnosis focus,
            SchedulingConfiguration cfg,
            RepairSearchBudget budget,
            long deadline,
            CancellationToken token,
            List<RepairRecommendation> proposals,
            int beforeViol,
            int beforeUnsched,
            Double qualityBefore) {
        SessionOccurrence target = null;
        for (UnscheduledSession u : source.unscheduled()) {
            if (u.occurrence().identityKey().equals(focus.affectedSessionKey())) {
                target = u.occurrence();
                break;
            }
        }
        if (target == null) {
            return;
        }
        OccupancyState state = ScheduleRebuild.occupancyOf(source.assignments());
        List<ScheduledAssignment> options = CandidateGenerator.generate(problem, state, target);
        int considered = 0;
        for (ScheduledAssignment candidate : options) {
            if (stop(token, deadline, proposals, budget) || considered++ >= budget.maxCandidatesPerConflict()) {
                break;
            }
            List<ScheduledAssignment> next = new ArrayList<>(source.assignments());
            next.add(candidate);
            addIfUseful(problem, cfg, proposals, RepairType.INSERT_UNSCHEDULED, target.identityKey(),
                    null, candidate, List.copyOf(next), beforeViol, beforeUnsched, qualityBefore, 1);
        }
    }

    private static void collectRelocationsAndReassigns(
            SchedulingProblem problem,
            SchedulingResult source,
            ScheduledAssignment original,
            SchedulingConfiguration cfg,
            RepairSearchBudget budget,
            long deadline,
            CancellationToken token,
            List<RepairRecommendation> proposals,
            int beforeViol,
            int beforeUnsched,
            Double qualityBefore) {
        String key = original.occurrence().identityKey();
        List<ScheduledAssignment> without = ScheduleRebuild.withoutSession(source.assignments(), key);
        OccupancyState state = ScheduleRebuild.occupancyOf(without);
        List<ScheduledAssignment> options = CandidateGenerator.generate(problem, state, original.occurrence());
        int considered = 0;
        for (ScheduledAssignment candidate : options) {
            if (stop(token, deadline, proposals, budget) || considered++ >= budget.maxCandidatesPerConflict()) {
                break;
            }
            if (sameAllocation(original, candidate)) {
                continue;
            }
            RepairType type;
            if (original.facultyId() != candidate.facultyId()
                    && original.roomId() == candidate.roomId()
                    && sameSlots(original.slots(), candidate.slots())) {
                if (original.occurrence().assignedFacultyId() != null) {
                    continue; // never override mandatory faculty
                }
                type = RepairType.REASSIGN_FACULTY;
            } else if (original.roomId() != candidate.roomId()
                    && original.facultyId() == candidate.facultyId()
                    && sameSlots(original.slots(), candidate.slots())) {
                type = RepairType.REASSIGN_ROOM;
            } else {
                type = RepairType.RELOCATE_SESSION;
            }
            List<ScheduledAssignment> next = ScheduleRebuild.replaceSession(
                    source.assignments(), key, candidate);
            addIfUseful(problem, cfg, proposals, type, key, original, candidate, next,
                    beforeViol, beforeUnsched, qualityBefore, 1);
        }
    }

    private static void addIfUseful(
            SchedulingProblem problem,
            SchedulingConfiguration cfg,
            List<RepairRecommendation> proposals,
            RepairType type,
            String sessionKey,
            ScheduledAssignment original,
            ScheduledAssignment proposed,
            List<ScheduledAssignment> next,
            int beforeViol,
            int beforeUnsched,
            Double qualityBefore,
            int sessionsChanged) {
        SchedulingResult candidateResult = ScheduleRebuild.toResult(
                problem, next, cfg, "REPAIR_" + type.name(), 0L);
        int afterViol = candidateResult.violations().size();
        int afterUnsched = candidateResult.unscheduled().size();
        Double qualityAfter = candidateResult.qualityScore() != null && candidateResult.qualityScore().isNumeric()
                ? candidateResult.qualityScore().total()
                : null;
        boolean betterHard = afterViol < beforeViol
                || (afterViol == beforeViol && afterUnsched < beforeUnsched);
        boolean betterSoft = afterViol == beforeViol && afterUnsched == beforeUnsched
                && qualityBefore != null && qualityAfter != null && qualityAfter > qualityBefore + 0.05;
        if (!betterHard && !betterSoft) {
            return;
        }
        if (afterViol > beforeViol) {
            return; // never worsen hard state
        }
        String id = type.name() + ":" + sessionKey + ":" + proposed.facultyId()
                + ":" + proposed.roomId() + ":" + proposed.slots().getFirst().getId();
        String rankWhy = betterHard
                ? "Lexicographic hard improvement (violations/unscheduled) before soft quality."
                : "Hard state unchanged; soft quality improved.";
        proposals.add(new RepairRecommendation(
                id,
                type,
                sessionKey,
                original,
                proposed,
                candidateResult,
                beforeViol,
                afterViol,
                beforeUnsched,
                afterUnsched,
                qualityBefore,
                qualityAfter,
                sessionsChanged,
                rankWhy,
                List.of(
                        "In-memory simulation only — not persisted.",
                        "Search is bounded; not all alternatives were enumerated.")));
    }

    private static boolean stop(
            CancellationToken token, long deadline, List<RepairRecommendation> proposals, RepairSearchBudget budget) {
        if (proposals.size() >= budget.maxRecommendations() * 4) {
            return true; // collect extras then trim by rank
        }
        token.throwIfCancelled();
        return System.nanoTime() > deadline;
    }

    private static boolean sameAllocation(ScheduledAssignment a, ScheduledAssignment b) {
        return a.facultyId() == b.facultyId()
                && a.roomId() == b.roomId()
                && sameSlots(a.slots(), b.slots());
    }

    private static boolean sameSlots(List<TimeSlot> a, List<TimeSlot> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (!Objects.equals(a.get(i).getId(), b.get(i).getId())) {
                return false;
            }
        }
        return true;
    }
}
