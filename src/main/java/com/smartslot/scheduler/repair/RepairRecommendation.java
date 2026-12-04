package com.smartslot.scheduler.repair;

import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingResult;

import java.util.List;
import java.util.Objects;

/** One independently validated ranked repair proposal (in-memory only). */
public record RepairRecommendation(
        String recommendationId,
        RepairType repairType,
        String affectedSessionKey,
        ScheduledAssignment originalAssignment,
        ScheduledAssignment proposedAssignment,
        SchedulingResult candidateResult,
        int hardViolationsBefore,
        int hardViolationsAfter,
        int unscheduledBefore,
        int unscheduledAfter,
        Double qualityBefore,
        Double qualityAfter,
        int sessionsChanged,
        String rankingExplanation,
        List<String> limitations) {

    public RepairRecommendation {
        Objects.requireNonNull(recommendationId, "recommendationId");
        Objects.requireNonNull(repairType, "repairType");
        Objects.requireNonNull(affectedSessionKey, "affectedSessionKey");
        Objects.requireNonNull(candidateResult, "candidateResult");
        rankingExplanation = rankingExplanation == null ? "" : rankingExplanation;
        limitations = List.copyOf(limitations == null ? List.of() : limitations);
    }

    public double qualityDelta() {
        if (qualityBefore == null || qualityAfter == null) {
            return 0.0;
        }
        return qualityAfter - qualityBefore;
    }

    public boolean improvesHardState() {
        if (hardViolationsAfter < hardViolationsBefore) {
            return true;
        }
        return hardViolationsAfter == hardViolationsBefore && unscheduledAfter < unscheduledBefore;
    }
}
