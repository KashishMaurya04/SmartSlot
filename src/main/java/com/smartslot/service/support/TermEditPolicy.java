package com.smartslot.service.support;

import com.smartslot.exception.ValidationException;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.enums.TermStatus;
import com.smartslot.util.AppClock;

import java.util.Objects;

/**
 * Distinguishes persisted term status, calendar end date, and scheduling eligibility.
 */
public final class TermEditPolicy {

    private TermEditPolicy() {
    }

    public static boolean isClosed(AcademicTerm term) {
        return term != null && term.getStatus() == TermStatus.CLOSED;
    }

    public static boolean isCalendarEnded(AcademicTerm term, AppClock clock) {
        Objects.requireNonNull(clock, "clock");
        return term != null
                && term.getEndDate() != null
                && term.getEndDate().isBefore(clock.today());
    }

    public static void requireEditable(AcademicTerm term) {
        if (term == null) {
            throw new ValidationException("Academic term is required.");
        }
        if (isClosed(term)) {
            throw new ValidationException(
                    "CLOSED academic terms are read-only. Reopening requires a separately approved policy.");
        }
    }

    /**
     * Phase 5 may simulate against an ACTIVE term whose calendar end has passed,
     * but only with an explicit ended-term warning. CLOSED terms remain blocked.
     */
    public static boolean allowsSchedulingConfiguration(AcademicTerm term) {
        return term != null && term.getStatus() != TermStatus.CLOSED;
    }
}
