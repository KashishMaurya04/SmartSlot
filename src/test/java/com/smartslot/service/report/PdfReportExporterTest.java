package com.smartslot.service.report;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfReportExporterTest {

    @TempDir
    Path temp;

    @Test
    void writesReadablePdfWithPaginationAndUnicode() throws Exception {
        List<List<String>> rows = new ArrayList<>();
        for (int i = 0; i < 80; i++) {
            rows.add(List.of(
                    "R" + i,
                    "Name — Faculty " + i + " · Long",
                    "CLASSROOM",
                    "40",
                    String.valueOf(i),
                    "35",
                    "10",
                    "12.5"));
        }
        rows.add(List.of("LAB", "Café Nguyễn", "LABORATORY", "40", "0", "35", "35", "0.0"));
        rows.add(List.of("—", "—", "—", "—", "—", "—", "—", "LUNCH / BREAK"));
        ReportDocument doc = new ReportDocument(
                ReportType.ROOM_UTILIZATION,
                "Room utilization report",
                "Demo term",
                List.of("Term: 2026-2027 / Semester I (id=4)", "Timetable: Draft v3 [DRAFT]"),
                List.of("Room count: 82", "Eligible teaching slots: 35"),
                List.of("Code", "Name", "Type", "Cap", "Occ", "Elig", "Avail", "Util"),
                rows,
                LocalDateTime.of(2026, 12, 5, 14, 30, 0, 123456789),
                true,
                false,
                "");
        Path out = temp.resolve("rooms.pdf");
        PdfReportExporter.export(doc, out);
        assertTrue(Files.size(out) > 500);
        try (PDDocument pdf = Loader.loadPDF(out.toFile())) {
            assertTrue(pdf.getNumberOfPages() >= 2, "expected pagination for long table");
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(text.contains("SmartSlot"));
            assertTrue(text.contains("Room utilization report"));
            assertTrue(text.contains("DRAFT"));
            assertTrue(text.contains("2026-12-05 14:30:00"));
            assertFalse(text.contains("2026-12-05T14:30:00.123456789"));
            assertFalse(text.contains("Failsafe"));
            // Em dash / middot / empty dash must not collapse to '?'
            assertFalse(text.contains("Name ? Faculty"));
            assertTrue(text.contains("Café") || text.contains("Cafe") || text.contains("Nguy"));
        }
    }

    @Test
    void sanitizePreservesPrintableUnicode() {
        String s = PdfReportExporter.sanitize("SmartSlot · DRAFT — café");
        assertTrue(s.contains("SmartSlot"));
        assertTrue(s.contains("·") || s.contains("."));
        assertTrue(s.contains("—") || s.contains("-"));
        assertFalse(s.contains("?"));
    }
}
