package com.smartslot.scheduler.input;

import com.smartslot.model.AcademicTerm;
import com.smartslot.model.enums.TermStatus;
import com.smartslot.scheduler.model.SchedulingPurpose;
import com.smartslot.service.support.TermEditPolicy;
import com.smartslot.util.AppClock;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Academic-term eligibility for Phase 5 scheduling purposes. */
public final class TermSchedulingPolicy {

    private TermSchedulingPolicy() {
    }

    public record Decision(boolean allowed, List<String> warnings, String denialReason) {
    }

    public static Decision evaluate(AcademicTerm term, SchedulingPurpose purpose, AppClock clock) {
        Objects.requireNonNull(purpose, "purpose");
        Objects.requireNonNull(clock, "clock");
        List<String> warnings = new ArrayList<>();
        if (term == null) {
            return new Decision(false, List.of(), "Academic term is required.");
        }
        if (term.getStatus() == TermStatus.CLOSED) {
            return new Decision(false, List.of(),
                    "CLOSED academic terms are read-only for scheduling.");
        }
        boolean ended = TermEditPolicy.isCalendarEnded(term, clock);
        if (ended) {
            warnings.add("Selected term calendar end date has passed (" + term.getEndDate()
                    + "). Output is demonstration/planning only — not an operational timetable.");
            if (purpose != SchedulingPurpose.EXPIRED_TERM_DEMONSTRATION
                    && purpose != SchedulingPurpose.FUTURE_PLANNING) {
                return new Decision(false, warnings,
                        "Expired ACTIVE terms require EXPIRED_TERM_DEMONSTRATION or FUTURE_PLANNING purpose.");
            }
            return new Decision(true, warnings, null);
        }
        if (term.getStatus() == TermStatus.PLANNED
                && purpose == SchedulingPurpose.CURRENT_DRAFT) {
            warnings.add("Term is PLANNED; treating generation as future planning draft.");
        }
        if (purpose == SchedulingPurpose.EXPIRED_TERM_DEMONSTRATION && !ended) {
            warnings.add("EXPIRED_TERM_DEMONSTRATION selected but term calendar has not ended.");
        }
        return new Decision(true, warnings, null);
    }
}
