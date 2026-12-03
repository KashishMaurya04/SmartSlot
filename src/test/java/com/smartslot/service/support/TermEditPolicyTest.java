package com.smartslot.service.support;

import com.smartslot.exception.ValidationException;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.enums.TermStatus;
import com.smartslot.util.AppClock;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TermEditPolicyTest {

    @Test
    void calendarEnded_usesInjectedClock() {
        AcademicTerm term = term(TermStatus.ACTIVE, LocalDate.of(2026, 7, 15), LocalDate.of(2026, 12, 5));
        AppClock demoDay = () -> LocalDate.of(2026, 12, 7);
        assertTrue(TermEditPolicy.isCalendarEnded(term, demoDay));
        assertFalse(TermEditPolicy.isCalendarEnded(term, () -> LocalDate.of(2026, 12, 5)));
    }

    @Test
    void closedTerm_isReadOnly() {
        AcademicTerm term = term(TermStatus.CLOSED, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 1));
        assertThrows(ValidationException.class, () -> TermEditPolicy.requireEditable(term));
        assertFalse(TermEditPolicy.allowsSchedulingConfiguration(term));
    }

    @Test
    void activeEndedTerm_allowsConfigurationWithWarningSemantics() {
        AcademicTerm term = term(TermStatus.ACTIVE, LocalDate.of(2026, 7, 15), LocalDate.of(2026, 12, 5));
        assertTrue(TermEditPolicy.allowsSchedulingConfiguration(term));
    }

    private static AcademicTerm term(TermStatus status, LocalDate start, LocalDate end) {
        AcademicTerm term = new AcademicTerm();
        term.setStatus(status);
        term.setStartDate(start);
        term.setEndDate(end);
        return term;
    }
}
