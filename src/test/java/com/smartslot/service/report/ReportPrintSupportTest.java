package com.smartslot.service.report;

import org.junit.jupiter.api.Test;

import java.awt.print.Printable;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportPrintSupportTest {

    @Test
    void flattenIncludesHeadersAndDraftLabel() {
        ReportDocument doc = new ReportDocument(
                ReportType.TIMETABLE,
                "Timetable report",
                "sub",
                List.of("meta-line"),
                List.of("summary-line"),
                List.of("Day", "Subject"),
                List.of(List.of("Mon", "SE")),
                LocalDateTime.now(),
                true,
                false,
                "");
        List<String> lines = ReportPrintSupport.ReportPrintable.flatten(doc);
        assertTrue(lines.stream().anyMatch(l -> l.contains("DRAFT")));
        assertTrue(lines.stream().anyMatch(l -> l.contains("Day")));
        assertTrue(lines.stream().anyMatch(l -> l.contains("Mon")));
    }

    @Test
    void createPrintableDoesNotRequirePrinter() throws Exception {
        ReportDocument empty = ReportDocument.empty(
                ReportType.ALGORITHM_PERFORMANCE,
                "Algorithm performance report",
                "",
                List.of(),
                "No solver runs recorded for this term.",
                LocalDateTime.now(),
                false);
        Printable printable = ReportPrintSupport.createPrintable(empty);
        assertNotNull(printable);
        assertEquals(
                Printable.NO_SUCH_PAGE,
                printable.print(new java.awt.image.BufferedImage(100, 100, java.awt.image.BufferedImage.TYPE_INT_RGB)
                        .getGraphics(), new java.awt.print.PageFormat(), 99));
    }
}
