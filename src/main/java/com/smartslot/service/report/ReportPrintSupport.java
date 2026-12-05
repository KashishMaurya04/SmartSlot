package com.smartslot.service.report;

import java.awt.Font;
import java.awt.Graphics;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Java Print API support using the same {@link ReportDocument} as preview/export.
 * Physical printer verification is operator-dependent; automated tests use preparation only.
 */
public final class ReportPrintSupport {

    private ReportPrintSupport() {
    }

    public static Printable createPrintable(ReportDocument document) {
        Objects.requireNonNull(document, "document");
        return new ReportPrintable(document);
    }

    /**
     * Shows the system print dialog. Returns {@code false} if the user cancels.
     */
    public static boolean printWithDialog(ReportDocument document) throws PrinterException {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("SmartSlot — " + document.title());
        job.setPrintable(createPrintable(document));
        if (!job.printDialog()) {
            return false;
        }
        job.print();
        return true;
    }

    static final class ReportPrintable implements Printable {
        private final ReportDocument document;
        private final List<String> lines;

        ReportPrintable(ReportDocument document) {
            this.document = document;
            this.lines = flatten(document);
        }

        @Override
        public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) {
            int linesPerPage = Math.max(1, (int) ((pageFormat.getImageableHeight() - 40) / 12));
            int from = pageIndex * linesPerPage;
            if (from >= lines.size()) {
                return NO_SUCH_PAGE;
            }
            int to = Math.min(lines.size(), from + linesPerPage);
            Graphics g = graphics.create();
            try {
                g.translate((int) pageFormat.getImageableX(), (int) pageFormat.getImageableY());
                g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 9));
                int y = 12;
                g.drawString(document.title() + "  (page " + (pageIndex + 1) + ")", 0, y);
                y += 16;
                for (int i = from; i < to; i++) {
                    String line = lines.get(i);
                    if (line.length() > 120) {
                        line = line.substring(0, 117) + "...";
                    }
                    g.drawString(line, 0, y);
                    y += 12;
                }
            } finally {
                g.dispose();
            }
            return PAGE_EXISTS;
        }

        static List<String> flatten(ReportDocument doc) {
            List<String> out = new ArrayList<>();
            out.add("SmartSlot");
            out.add(doc.title());
            out.addAll(doc.metadataLines());
            out.addAll(doc.summaryLines());
            if (doc.draftLabeled()) {
                out.add("DRAFT — not an approved operational timetable");
            }
            if (doc.hasTabularData()) {
                out.add(String.join(" | ", doc.columnHeaders()));
                for (List<String> row : doc.rows()) {
                    out.add(String.join(" | ", row));
                }
            } else {
                out.add(doc.emptyMessage());
            }
            return out;
        }
    }
}
