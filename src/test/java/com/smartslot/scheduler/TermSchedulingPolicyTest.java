package com.smartslot.scheduler;

import com.smartslot.model.AcademicTerm;
import com.smartslot.model.enums.TermStatus;
import com.smartslot.scheduler.input.TermSchedulingPolicy;
import com.smartslot.scheduler.model.SchedulingPurpose;
import com.smartslot.util.AppClock;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TermSchedulingPolicyTest {

    @Test
    void expiredActive_requiresDemonstrationPurpose_onDec7() {
        AcademicTerm term = term(TermStatus.ACTIVE, LocalDate.of(2026, 12, 5));
        AppClock clock = () -> LocalDate.of(2026, 12, 7);
        var denied = TermSchedulingPolicy.evaluate(term, SchedulingPurpose.CURRENT_DRAFT, clock);
        assertFalse(denied.allowed());
        var allowed = TermSchedulingPolicy.evaluate(
                term, SchedulingPurpose.EXPIRED_TERM_DEMONSTRATION, clock);
        assertTrue(allowed.allowed());
        assertFalse(allowed.warnings().isEmpty());
    }

    @Test
    void onEndDate_notYetEnded() {
        AcademicTerm term = term(TermStatus.ACTIVE, LocalDate.of(2026, 12, 5));
        AppClock clock = () -> LocalDate.of(2026, 12, 5);
        var decision = TermSchedulingPolicy.evaluate(term, SchedulingPurpose.CURRENT_DRAFT, clock);
        assertTrue(decision.allowed());
    }

    @Test
    void beforeEnd_allowsCurrentDraft_onDec3() {
        AcademicTerm term = term(TermStatus.ACTIVE, LocalDate.of(2026, 12, 5));
        AppClock clock = () -> LocalDate.of(2026, 12, 3);
        assertTrue(TermSchedulingPolicy.evaluate(term, SchedulingPurpose.CURRENT_DRAFT, clock).allowed());
    }

    @Test
    void closed_alwaysDenied() {
        AcademicTerm term = term(TermStatus.CLOSED, LocalDate.of(2027, 1, 1));
        AppClock clock = () -> LocalDate.of(2026, 12, 7);
        assertFalse(TermSchedulingPolicy.evaluate(
                term, SchedulingPurpose.EXPIRED_TERM_DEMONSTRATION, clock).allowed());
    }

    @Test
    void planned_allowsFuturePlanning() {
        AcademicTerm term = term(TermStatus.PLANNED, LocalDate.of(2027, 6, 30));
        term.setStartDate(LocalDate.of(2027, 1, 1));
        AppClock clock = () -> LocalDate.of(2026, 12, 7);
        assertTrue(TermSchedulingPolicy.evaluate(
                term, SchedulingPurpose.FUTURE_PLANNING, clock).allowed());
        assertTrue(TermSchedulingPolicy.evaluate(
                term, SchedulingPurpose.CURRENT_DRAFT, clock).allowed());
    }

    private static AcademicTerm term(TermStatus status, LocalDate end) {
        AcademicTerm t = new AcademicTerm();
        t.setId(1L);
        t.setAcademicYear("2026-2027");
        t.setTermName("Semester I");
        t.setStartDate(LocalDate.of(2026, 7, 1));
        t.setEndDate(end);
        t.setStatus(status);
        return t;
    }
}
