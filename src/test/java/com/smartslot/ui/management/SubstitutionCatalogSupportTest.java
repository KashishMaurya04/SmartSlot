package com.smartslot.ui.management;

import com.smartslot.model.FacultyLeave;
import com.smartslot.model.Timetable;
import com.smartslot.model.enums.LeaveStatus;
import com.smartslot.model.enums.LeaveType;
import com.smartslot.model.enums.TimetableStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SubstitutionCatalogSupportTest {

    @Test
    void approvedLeavesOnly_excludesNonApproved_andKeepsHistorical() {
        FacultyLeave approvedOld = leave(8L, LeaveStatus.APPROVED, LocalDate.of(2026, 8, 21), LocalDate.of(2026, 8, 21));
        FacultyLeave pending = leave(11L, LeaveStatus.PENDING, LocalDate.of(2026, 10, 22), LocalDate.of(2026, 10, 22));
        FacultyLeave rejected = leave(12L, LeaveStatus.REJECTED, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 1));
        FacultyLeave cancelled = leave(13L, LeaveStatus.CANCELLED, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 1));

        List<FacultyLeave> approved = SubstitutionCatalogSupport.approvedLeavesOnly(
                List.of(pending, approvedOld, rejected, cancelled));

        assertEquals(1, approved.size());
        assertEquals(8L, approved.getFirst().getId());
        assertTrue(approved.getFirst().getStartDate().isBefore(LocalDate.of(2026, 12, 4)));
    }

    @Test
    void simulationEligible_includesDraftWithoutActiveRequirement() {
        Timetable draft = timetable(184L, TimetableStatus.DRAFT, 1);
        Timetable active = timetable(99L, TimetableStatus.ACTIVE, 2);
        Timetable archived = timetable(200L, TimetableStatus.ARCHIVED, 3);

        List<Timetable> eligible = SubstitutionCatalogSupport.simulationEligibleTimetables(
                List.of(active, draft, archived));

        assertEquals(2, eligible.size());
        assertEquals(200L, eligible.get(0).getId());
        assertEquals(184L, eligible.get(1).getId());
        assertTrue(eligible.stream().noneMatch(t -> t.getStatus() == TimetableStatus.ACTIVE));
    }

    @Test
    void dateValidation_rangeAndPartialDay() {
        FacultyLeave multi = leave(9L, LeaveStatus.APPROVED, LocalDate.of(2026, 9, 16), LocalDate.of(2026, 9, 18));
        assertNull(SubstitutionCatalogSupport.validateAnalysisDate(multi, LocalDate.of(2026, 9, 17)));
        assertTrue(SubstitutionCatalogSupport.validateAnalysisDate(multi, LocalDate.of(2026, 12, 4))
                .contains("leave range"));

        FacultyLeave partial = leave(10L, LeaveStatus.APPROVED, LocalDate.of(2026, 10, 7), LocalDate.of(2026, 10, 8));
        partial.setLeaveType(LeaveType.PARTIAL_DAY);
        assertNull(SubstitutionCatalogSupport.validateAnalysisDate(partial, LocalDate.of(2026, 10, 7)));
        assertTrue(SubstitutionCatalogSupport.validateAnalysisDate(partial, LocalDate.of(2026, 10, 8))
                .toLowerCase().contains("partial"));
    }

    @Test
    void analyzeSelection_requiresDraftInSimulation() {
        FacultyLeave leave = leave(8L, LeaveStatus.APPROVED, LocalDate.of(2026, 8, 21), LocalDate.of(2026, 8, 21));
        assertFalse(SubstitutionCatalogSupport.isAnalyzeSelectionComplete(
                leave, LocalDate.of(2026, 8, 21), true, null, 1L));
        assertTrue(SubstitutionCatalogSupport.isAnalyzeSelectionComplete(
                leave, LocalDate.of(2026, 8, 21), true, 184L, 1L));
        assertFalse(SubstitutionCatalogSupport.isAnalyzeSelectionComplete(
                leave, LocalDate.of(2026, 8, 21), true, 184L, null));
    }

    @Test
    void initialDate_usesLeaveStart() {
        FacultyLeave leave = leave(9L, LeaveStatus.APPROVED, LocalDate.of(2026, 9, 16), LocalDate.of(2026, 9, 18));
        assertEquals(LocalDate.of(2026, 9, 16), SubstitutionCatalogSupport.initialDateForLeave(leave));
    }

    @Test
    void draftLabel_doesNotDuplicateVersionToken() {
        Timetable t = timetable(212L, TimetableStatus.DRAFT, 3);
        t.setName("Draft v3");
        String label = SubstitutionCatalogSupport.formatDraftLabel(t);
        assertFalse(label.contains("v3 v3"), label);
        assertTrue(label.contains("id 212"));
    }

    private static FacultyLeave leave(long id, LeaveStatus status, LocalDate start, LocalDate end) {
        FacultyLeave leave = new FacultyLeave();
        leave.setId(id);
        leave.setFacultyId(2L);
        leave.setStatus(status);
        leave.setLeaveType(LeaveType.FULL_DAY);
        leave.setStartDate(start);
        leave.setEndDate(end);
        return leave;
    }

    private static Timetable timetable(long id, TimetableStatus status, int version) {
        Timetable t = new Timetable();
        t.setId(id);
        t.setName("Draft");
        t.setStatus(status);
        t.setVersionNumber(version);
        t.setQualityScore(new BigDecimal("70.14"));
        t.setAcademicTermId(1L);
        return t;
    }
}
