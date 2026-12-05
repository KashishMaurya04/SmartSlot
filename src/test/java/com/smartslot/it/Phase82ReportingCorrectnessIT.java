package com.smartslot.it;

import com.smartslot.app.ApplicationContext;
import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.it.support.DatasetModeContext;
import com.smartslot.model.enums.UserRole;
import com.smartslot.service.report.CsvReportExporter;
import com.smartslot.service.report.PdfReportExporter;
import com.smartslot.service.report.ReportDocument;
import com.smartslot.service.report.ReportRequest;
import com.smartslot.service.report.ReportType;
import com.smartslot.service.report.ReportViewMode;
import com.smartslot.service.report.ReportingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Managed read-only regression: saved-timetable Conflict/Quality reporting must not
 * invent HC07 from reconstruction defects, and exports must share ReportDocument data.
 */
class Phase82ReportingCorrectnessIT {

    private static ApplicationContext context;

    @TempDir
    Path temp;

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
    void draft212ConflictQualityMatchesHistoricalFeasibilityNotFalseHc07() {
        ReportingService reporting = context.getReportingService();
        long termId = findDemoTermId();

        ReportDocument conflict = reporting.generate(new ReportRequest(
                ReportType.CONFLICT_QUALITY, termId, 212L,
                ReportViewMode.BATCH, null, null, null, null, null, null));

        assertTrue(conflict.summaryLines().stream()
                .anyMatch(l -> l.contains("complete-and-valid")), conflict.summaryLines().toString());
        assertTrue(conflict.summaryLines().stream()
                .anyMatch(l -> l.startsWith("Unique hard violations: 0")), conflict.summaryLines().toString());
        assertTrue(conflict.summaryLines().stream()
                .anyMatch(l -> l.contains("Quality score available: yes")), conflict.summaryLines().toString());
        assertFalse(conflict.rows().stream()
                .anyMatch(r -> r.stream().anyMatch(c -> c != null && c.contains("HC07"))),
                "Draft v3 / timetable 212 must not report reconstructed HC07 false positives");
        assertTrue(conflict.metadataLines().stream()
                .anyMatch(l -> l.toLowerCase().contains("current independent")
                        || l.toLowerCase().contains("not the historical")));

        ReportDocument algo = reporting.generate(new ReportRequest(
                ReportType.ALGORITHM_PERFORMANCE, termId, 212L,
                ReportViewMode.BATCH, null, null, null, null, null, null));
        assertTrue(algo.rows().stream().anyMatch(r -> r.getFirst().equals("155")));
        assertTrue(algo.metadataLines().stream()
                .anyMatch(l -> l.toLowerCase().contains("historical")));
    }

    @Test
    void timetablePreviewMarkerRowsAreAccountedInSummary() throws Exception {
        ReportingService reporting = context.getReportingService();
        long termId = findDemoTermId();
        ReportDocument timetable = reporting.generate(new ReportRequest(
                ReportType.TIMETABLE, termId, 212L,
                ReportViewMode.BATCH, null, null, null, null, null, null));
        long teaching = timetable.rows().stream().filter(r -> "TEACHING".equals(r.get(10))).count();
        long markers = timetable.rows().size() - teaching;
        assertEquals(63, teaching, "Draft v3 stores 63 teaching-period entry rows");
        assertTrue(markers >= 0);
        assertTrue(timetable.summaryLines().stream()
                .anyMatch(l -> l.startsWith("Teaching periods: " + teaching)));
        assertTrue(timetable.summaryLines().stream()
                .anyMatch(l -> l.startsWith("Total preview rows: " + timetable.rows().size())));

        Path csv = temp.resolve("tt.csv");
        Path pdf = temp.resolve("tt.pdf");
        CsvReportExporter.export(timetable, csv);
        PdfReportExporter.export(timetable, pdf);
        String csvText = Files.readString(csv);
        assertTrue(csvText.contains("TEACHING"));
        assertTrue(Files.size(pdf) > 1000);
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
