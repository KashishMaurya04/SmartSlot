package com.smartslot.scheduler.explanation;

import com.smartslot.scheduler.model.ConflictExplanation;
import com.smartslot.scheduler.model.ConstraintId;
import com.smartslot.scheduler.model.ConstraintViolation;
import com.smartslot.scheduler.model.UnscheduledSession;

import java.util.ArrayList;
import java.util.List;

public final class ConflictExplainer {

    private static final int MAX = 50;

    private ConflictExplainer() {
    }

    public static List<ConflictExplanation> explain(
            List<UnscheduledSession> unscheduled, List<ConstraintViolation> violations) {
        List<ConflictExplanation> out = new ArrayList<>();
        for (UnscheduledSession u : unscheduled) {
            if (out.size() >= MAX) {
                break;
            }
            ConstraintId id = u.primaryConstraint() == null
                    ? ConstraintId.HC16_ASSIGNMENT_INTEGRITY
                    : u.primaryConstraint();
            out.add(new ConflictExplanation(
                    id,
                    "WARNING",
                    "Unscheduled session " + u.occurrence().identityKey(),
                    u.reason(),
                    List.of(
                            "Move the session to another eligible time window.",
                            "If flexible, select another qualified faculty member.",
                            "Review room capacity and type eligibility."),
                    u.occurrence().identityKey()));
        }
        for (ConstraintViolation v : violations) {
            if (out.size() >= MAX) {
                break;
            }
            out.add(new ConflictExplanation(
                    v.constraintId(),
                    "ERROR",
                    v.constraintId().name(),
                    v.message(),
                    List.of("Correct the invalid assignment before saving a draft."),
                    v.sessionGroupId()));
        }
        return out;
    }
}
