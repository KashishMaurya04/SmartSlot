package com.smartslot.it;

import com.smartslot.app.ApplicationContext;
import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.it.support.DatasetModeContext;
import com.smartslot.model.enums.UserRole;
import com.smartslot.service.TimetableSchedulingService.SavedTimetableSummary;
import com.smartslot.service.report.ReportDocument;
import com.smartslot.service.report.ReportRequest;
import com.smartslot.service.report.ReportType;
import com.smartslot.service.report.ReportViewMode;
import com.smartslot.service.report.ReportingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Read-only reporting IT against the managed demonstration dataset.
 * Must not mutate academic records (COMPARE_OK expected after suite).
 */
class Phase81ReportingIT {

    private static ApplicationContext context;

    @BeforeAll
    static void requireLive() {
        context = new ApplicationContext(IntegrationDbSupport.resolveLiveItConfig());
        DatasetModeContext.ensureInitialized(context.getPersistenceFactory());
    }

    @BeforeEach
    void login() {
        context.getSessionManager().clear();
        context.getSessionManager().establish(new AuthenticatedUser(
                62L, "admin", "IT Admin", UserRole.ADMIN, Instant.now()));
    }

    @AfterEach
    void logout() {
        context.getSessionManager().clear();
    }

    @Test
    void timetableFacultyRoomAndAlgorithmReportsReadOnly() {
        ReportingService reporting = context.getReportingService();
        long termId = findDemoTermId();
        SavedTimetableSummary draft212 = context.getTimetableSchedulingService()
                .listSavedTimetables(termId).stream()
                .filter(s -> s.timetableId() == 212L)
                .findFirst()
                .orElseThrow();

        ReportDocument timetable = reporting.generate(new ReportRequest(
                ReportType.TIMETABLE, termId, draft212.timetableId(),
                ReportViewMode.BATCH, null, null, null, null, null, null));
        assertFalse(timetable.empty());
        assertTrue(timetable.draftLabeled());
        assertTrue(timetable.rows().size() >= 1);

        ReportDocument workload = reporting.generate(new ReportRequest(
                ReportType.FACULTY_WORKLOAD, termId, draft212.timetableId(),
                ReportViewMode.FACULTY, null, null, null, null, null, null));
        assertFalse(workload.empty());
        assertTrue(workload.metadataLines().stream().anyMatch(l -> l.contains("DRAFT")));

        ReportDocument rooms = reporting.generate(new ReportRequest(
                ReportType.ROOM_UTILIZATION, termId, draft212.timetableId(),
                ReportViewMode.ROOM, null, null, null, null, null, null));
        assertFalse(rooms.empty());
        assertTrue(rooms.metadataLines().stream().anyMatch(l -> l.contains("Utilization")));

        ReportDocument algo = reporting.generate(new ReportRequest(
                ReportType.ALGORITHM_PERFORMANCE, termId, null,
                ReportViewMode.BATCH, null, null, null, null, null, null));
        assertFalse(algo.empty());
        assertTrue(algo.rows().size() >= 3);

        ReportDocument conflict = reporting.generate(new ReportRequest(
                ReportType.CONFLICT_QUALITY, termId, draft212.timetableId(),
                ReportViewMode.BATCH, null, null, null, null, null, null));
        assertFalse(conflict.rows().isEmpty());

        ReportDocument leave = reporting.generate(new ReportRequest(
                ReportType.LEAVE_SUBSTITUTION, termId, null,
                ReportViewMode.BATCH, null, null, null, null, null, null));
        assertTrue(leave.summaryLines().stream()
                .anyMatch(l -> l.contains("No operational substitution records found.")
                        || l.contains("Persisted substitutions listed: 0")));
    }

    @Test
    void draftsAreLabeledNotOperational() {
        long termId = findDemoTermId();
        List<SavedTimetableSummary> drafts = context.getTimetableSchedulingService().listSavedTimetables(termId);
        assertTrue(drafts.stream().anyMatch(s -> s.timetableId() == 184L));
        ReportDocument doc = context.getReportingService().generate(new ReportRequest(
                ReportType.TIMETABLE, termId, 184L,
                ReportViewMode.FACULTY, null, null, null, null, null, null));
        assertTrue(doc.draftLabeled());
        assertTrue(doc.subtitle().contains("DRAFT") || doc.metadataLines().stream().anyMatch(l -> l.contains("DRAFT")));
        assertEquals(ReportType.TIMETABLE, doc.type());
    }

    private static long findDemoTermId() {
        return context.getAcademicServices().academicTerms().listAll().stream()
                .filter(t -> "2026-2027".equals(t.getAcademicYear())
                        && "Semester I".equals(t.getTermName()))
                .findFirst()
                .orElseThrow()
                .getId();
    }
}
