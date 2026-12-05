package com.smartslot.service.report;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvReportExporterTest {

    @TempDir
    Path temp;

    @Test
    void escapesCommasQuotesAndNewlines() {
        assertEquals("\"a,b\"", CsvReportExporter.escapeField("a,b"));
        assertEquals("\"a\"\"b\"", CsvReportExporter.escapeField("a\"b"));
        assertEquals("\"a\nb\"", CsvReportExporter.escapeField("a\nb"));
    }

    @Test
    void neutralizesFormulaInjection() {
        assertEquals("'=1+1", CsvReportExporter.neutralizeFormula("=1+1"));
        assertEquals("'+cmd", CsvReportExporter.neutralizeFormula("+cmd"));
        assertEquals("hello", CsvReportExporter.neutralizeFormula("hello"));
    }

    @Test
    void writesUtf8DocumentMatchingPreview() throws Exception {
        ReportDocument doc = new ReportDocument(
                ReportType.FACULTY_WORKLOAD,
                "Faculty workload report",
                "Term X",
                List.of("meta"),
                List.of("summary"),
                List.of("Code", "Name"),
                List.of(List.of("F1", "Ada"), List.of("=HACK", "Bob")),
                LocalDateTime.of(2026, 12, 5, 12, 0),
                true,
                false,
                "");
        Path out = temp.resolve("report.csv");
        CsvReportExporter.export(doc, out);
        String text = Files.readString(out, StandardCharsets.UTF_8);
        assertTrue(text.contains("Faculty workload report"));
        assertTrue(text.contains("Code,Name"));
        assertTrue(text.contains("F1,Ada"));
        assertTrue(text.contains("'=HACK") || text.contains("\"'=HACK\""));
    }

    @Test
    void emptyReportWritesMessage() throws Exception {
        ReportDocument doc = ReportDocument.empty(
                ReportType.LEAVE_SUBSTITUTION,
                "Leave",
                "",
                List.of(),
                "No operational substitution records found.",
                LocalDateTime.now(),
                false);
        Path out = temp.resolve("empty.csv");
        CsvReportExporter.export(doc, out);
        String text = Files.readString(out, StandardCharsets.UTF_8);
        assertTrue(text.contains("No operational substitution records found."));
    }
}
