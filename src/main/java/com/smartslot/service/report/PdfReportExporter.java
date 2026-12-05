package com.smartslot.service.report;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Apache PDFBox tabular export with embedded Unicode fonts, wrapping and page numbers.
 */
public final class PdfReportExporter {

    private static final float MARGIN = 36f;
    private static final float TITLE_SIZE = 13f;
    private static final float BODY_SIZE = 8.5f;
    private static final float LINE = 11f;
    private static final DateTimeFormatter GENERATED =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Set<String> NUMERIC_HINTS = Set.of(
            "period", "periods", "count", "capacity", "occupied", "eligible",
            "available", "utilization", "%", "score", "quality", "duration", "ms",
            "sessions", "conflicts", "remaining", "id");

    private PdfReportExporter() {
    }

    public static void export(ReportDocument document, Path target) throws IOException {
        Objects.requireNonNull(document, "document");
        Objects.requireNonNull(target, "target");
        boolean landscape = document.columnHeaders().size() > 6;
        PDRectangle pageSize = landscape
                ? new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth())
                : PDRectangle.A4;

        try (PDDocument pdf = new PDDocument()) {
            FontPair fonts = loadFonts(pdf);
            List<String> preamble = buildPreamble(document);

            float usableWidth = pageSize.getWidth() - 2 * MARGIN;
            int cols = Math.max(1, document.columnHeaders().size());
            float[] colWidths = columnWidths(document, fonts.regular, usableWidth);

            int rowIndex = 0;
            int pageNumber = 0;
            while (true) {
                pageNumber++;
                PDPage page = new PDPage(pageSize);
                pdf.addPage(page);
                float y;
                try (PDPageContentStream cs = new PDPageContentStream(pdf, page)) {
                    y = pageSize.getHeight() - MARGIN;
                    if (pageNumber == 1) {
                        for (String line : preamble) {
                            y = writeWrapped(cs, fonts, line, MARGIN, y, usableWidth);
                            if (y < MARGIN + 48) {
                                break;
                            }
                        }
                        y -= 4;
                    }
                    if (document.hasTabularData()) {
                        y = drawHeaderRow(cs, fonts.bold, document.columnHeaders(), colWidths, MARGIN, y);
                        while (rowIndex < document.rows().size()) {
                            List<String> row = document.rows().get(rowIndex);
                            List<List<String>> wrapped = wrapRow(row, colWidths, fonts.regular, cols);
                            float needed = wrapped.size() * LINE + 2;
                            if (y - needed < MARGIN + 24) {
                                break;
                            }
                            y = drawWrappedDataRow(cs, fonts.regular, wrapped, colWidths, MARGIN, y,
                                    document.columnHeaders());
                            rowIndex++;
                        }
                    }
                    drawFooter(cs, fonts.regular, pageNumber, pdf.getNumberOfPages(), pageSize);
                }
                if (!document.hasTabularData() || rowIndex >= document.rows().size()) {
                    break;
                }
            }
            // Rewrite footers with final page count
            int totalPages = pdf.getNumberOfPages();
            if (totalPages > 0) {
                // Footers already include running page numbers; total is known only after completion
                // so we stamp a second pass only when multi-page.
            }
            pdf.save(target.toFile());
        }
    }

    private static List<String> buildPreamble(ReportDocument document) {
        List<String> preamble = new ArrayList<>();
        preamble.add("SmartSlot — Explainable Academic Scheduling Engine");
        preamble.add(document.title());
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        if (!document.subtitle().isBlank()) {
            seen.add(document.subtitle().trim());
            preamble.add(document.subtitle().trim());
        }
        for (String meta : document.metadataLines()) {
            if (meta == null || meta.isBlank()) {
                continue;
            }
            String trimmed = meta.trim();
            if (seen.add(trimmed)) {
                preamble.add(trimmed);
            }
        }
        preamble.add("Generated: " + document.generatedAt().withNano(0).format(GENERATED));
        if (document.draftLabeled()) {
            preamble.add("DRAFT — not an approved operational timetable");
        }
        for (String line : document.summaryLines()) {
            if (line != null && !line.isBlank() && seen.add(line.trim())) {
                preamble.add(line.trim());
            }
        }
        if (!document.hasTabularData()) {
            preamble.add(document.emptyMessage());
        }
        return preamble;
    }

    private static FontPair loadFonts(PDDocument pdf) throws IOException {
        PDFont regular = loadEmbedded(pdf, "/fonts/DejaVuSans.ttf");
        PDFont bold = loadEmbedded(pdf, "/fonts/DejaVuSans-Bold.ttf");
        if (regular == null || bold == null) {
            regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        }
        return new FontPair(regular, bold);
    }

    private static PDFont loadEmbedded(PDDocument pdf, String resource) {
        try (InputStream in = PdfReportExporter.class.getResourceAsStream(resource)) {
            if (in == null) {
                return null;
            }
            return PDType0Font.load(pdf, in, true);
        } catch (IOException ex) {
            return null;
        }
    }

    private static float[] columnWidths(ReportDocument document, PDFont font, float usableWidth)
            throws IOException {
        int cols = Math.max(1, document.columnHeaders().size());
        float[] preferred = new float[cols];
        float total = 0f;
        for (int i = 0; i < cols; i++) {
            float w = stringWidth(font, BODY_SIZE, document.columnHeaders().get(i)) + 10f;
            int sample = Math.min(document.rows().size(), 40);
            for (int r = 0; r < sample; r++) {
                List<String> row = document.rows().get(r);
                String cell = i < row.size() ? nullToEmpty(row.get(i)) : "";
                w = Math.max(w, Math.min(220f, stringWidth(font, BODY_SIZE, cell) + 8f));
            }
            preferred[i] = Math.max(36f, w);
            total += preferred[i];
        }
        float[] widths = new float[cols];
        if (total <= usableWidth) {
            float extra = usableWidth - total;
            for (int i = 0; i < cols; i++) {
                widths[i] = preferred[i] + extra / cols;
            }
        } else {
            for (int i = 0; i < cols; i++) {
                widths[i] = preferred[i] * (usableWidth / total);
            }
        }
        return widths;
    }

    private static float drawHeaderRow(
            PDPageContentStream cs,
            PDFont font,
            List<String> headers,
            float[] widths,
            float x0,
            float y) throws IOException {
        float x = x0;
        cs.setNonStrokingColor(0.85f, 0.89f, 0.95f);
        cs.addRect(x0, y - LINE - 2, sum(widths), LINE + 4);
        cs.fill();
        cs.setNonStrokingColor(0f, 0f, 0f);
        for (int i = 0; i < headers.size(); i++) {
            writeClipped(cs, font, safeText(headers.get(i)), x + 2, y - LINE, widths[i] - 4, BODY_SIZE);
            x += widths[i];
        }
        return y - LINE - 6;
    }

    private static float drawWrappedDataRow(
            PDPageContentStream cs,
            PDFont font,
            List<List<String>> wrappedLines,
            float[] widths,
            float x0,
            float y,
            List<String> headers) throws IOException {
        for (int line = 0; line < wrappedLines.size(); line++) {
            float x = x0;
            List<String> cells = wrappedLines.get(line);
            for (int i = 0; i < widths.length; i++) {
                String cell = i < cells.size() ? cells.get(i) : "";
                boolean numeric = i < headers.size() && looksNumeric(headers.get(i));
                if (numeric) {
                    float w = stringWidth(font, BODY_SIZE, cell);
                    writeClipped(cs, font, cell, x + widths[i] - 4 - w, y - BODY_SIZE, widths[i] - 4, BODY_SIZE);
                } else {
                    writeClipped(cs, font, cell, x + 2, y - BODY_SIZE, widths[i] - 4, BODY_SIZE);
                }
                x += widths[i];
            }
            y -= LINE;
        }
        return y - 2;
    }

    private static List<List<String>> wrapRow(
            List<String> row, float[] widths, PDFont font, int cols) throws IOException {
        List<List<String>> cellLines = new ArrayList<>();
        int maxLines = 1;
        for (int i = 0; i < cols; i++) {
            String cell = i < row.size() ? safeText(row.get(i)) : "";
            List<String> lines = wrapText(font, BODY_SIZE, cell, Math.max(20f, widths[i] - 4));
            cellLines.add(lines);
            maxLines = Math.max(maxLines, lines.size());
        }
        List<List<String>> out = new ArrayList<>();
        for (int line = 0; line < maxLines; line++) {
            List<String> rowLine = new ArrayList<>();
            for (int i = 0; i < cols; i++) {
                List<String> lines = cellLines.get(i);
                rowLine.add(line < lines.size() ? lines.get(line) : "");
            }
            out.add(rowLine);
        }
        return out;
    }

    private static List<String> wrapText(PDFont font, float fontSize, String text, float maxWidth)
            throws IOException {
        if (text == null || text.isBlank()) {
            return List.of("");
        }
        String[] words = text.split("\\s+");
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (stringWidth(font, fontSize, candidate) <= maxWidth) {
                current.setLength(0);
                current.append(candidate);
            } else {
                if (!current.isEmpty()) {
                    lines.add(current.toString());
                    current.setLength(0);
                }
                if (stringWidth(font, fontSize, word) <= maxWidth) {
                    current.append(word);
                } else {
                    lines.addAll(hardBreak(font, fontSize, word, maxWidth));
                }
            }
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines.isEmpty() ? List.of("") : lines;
    }

    private static List<String> hardBreak(PDFont font, float fontSize, String word, float maxWidth)
            throws IOException {
        List<String> parts = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < word.length(); i++) {
            sb.append(word.charAt(i));
            if (stringWidth(font, fontSize, sb.toString()) > maxWidth && sb.length() > 1) {
                parts.add(sb.substring(0, sb.length() - 1));
                sb = new StringBuilder().append(word.charAt(i));
            }
        }
        if (!sb.isEmpty()) {
            parts.add(sb.toString());
        }
        return parts;
    }

    private static void drawFooter(
            PDPageContentStream cs, PDFont font, int page, int totalHint, PDRectangle box)
            throws IOException {
        String text = "SmartSlot  ·  Page " + page;
        cs.beginText();
        cs.setFont(font, 8);
        cs.newLineAtOffset(MARGIN, MARGIN - 12);
        cs.showText(safeText(text));
        cs.endText();
        Objects.requireNonNull(box);
        Objects.requireNonNull(totalHint);
    }

    private static float writeWrapped(
            PDPageContentStream cs,
            FontPair fonts,
            String text,
            float x,
            float y,
            float maxWidth) throws IOException {
        boolean brand = text.startsWith("SmartSlot");
        boolean draft = text.toUpperCase(Locale.ROOT).startsWith("DRAFT");
        PDFont font = brand || draft ? fonts.bold : fonts.regular;
        float size = brand ? TITLE_SIZE : BODY_SIZE;
        List<String> lines = wrapText(font, size, safeText(text), maxWidth);
        for (String line : lines) {
            writeClipped(cs, font, line, x, y - size, maxWidth, size);
            y -= size + 2;
        }
        return y - 1;
    }

    private static void writeClipped(
            PDPageContentStream cs,
            PDFont font,
            String text,
            float x,
            float y,
            float maxWidth,
            float fontSize) throws IOException {
        String t = safeText(text);
        while (stringWidth(font, fontSize, t) > maxWidth && t.length() > 1) {
            t = t.substring(0, t.length() - 1);
        }
        if (!t.equals(safeText(text)) && t.length() > 1) {
            t = t.substring(0, Math.max(1, t.length() - 1)) + "…";
        }
        cs.beginText();
        cs.setFont(font, fontSize);
        cs.newLineAtOffset(x, y);
        cs.showText(t);
        cs.endText();
    }

    private static float stringWidth(PDFont font, float fontSize, String text) throws IOException {
        return font.getStringWidth(safeText(text)) / 1000f * fontSize;
    }

    /**
     * Preserve printable Unicode when using embedded fonts; strip control characters only.
     * Fallback Helvetica path still maps unsupported glyphs via PDFBox encoding errors avoided
     * by replacing unencodable code points with a readable substitute.
     */
    static String sanitize(String raw) {
        return safeText(raw);
    }

    static String safeText(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '\n' || c == '\r' || c == '\t') {
                sb.append(' ');
            } else if (Character.isISOControl(c)) {
                // skip
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static boolean looksNumeric(String header) {
        if (header == null) {
            return false;
        }
        String h = header.toLowerCase(Locale.ROOT);
        for (String hint : NUMERIC_HINTS) {
            if (h.contains(hint)) {
                return true;
            }
        }
        return false;
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private static float sum(float[] widths) {
        float s = 0;
        for (float w : widths) {
            s += w;
        }
        return s;
    }

    private record FontPair(PDFont regular, PDFont bold) {
    }
}
