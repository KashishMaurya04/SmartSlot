package com.smartslot.service.report;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * UTF-8 CSV exporter with RFC4180-style escaping and spreadsheet formula-injection mitigation.
 */
public final class CsvReportExporter {

    private static final DateTimeFormatter GENERATED =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private CsvReportExporter() {
    }

    public static void export(ReportDocument document, Path target) throws IOException {
        Objects.requireNonNull(document, "document");
        Objects.requireNonNull(target, "target");
        try (Writer writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF'); // Excel-friendly BOM
            writeLine(writer, List.of("# SmartSlot report", document.title()));
            writeLine(writer, List.of("# Generated",
                    document.generatedAt().withNano(0).format(GENERATED)));
            for (String meta : document.metadataLines()) {
                writeLine(writer, List.of("#", meta));
            }
            for (String summary : document.summaryLines()) {
                writeLine(writer, List.of("# Summary", summary));
            }
            if (document.hasTabularData()) {
                writeLine(writer, document.columnHeaders());
                for (List<String> row : document.rows()) {
                    writeLine(writer, pad(row, document.columnHeaders().size()));
                }
            } else {
                writeLine(writer, List.of("#", document.emptyMessage()));
            }
        }
    }

    public static String escapeField(String raw) {
        String value = raw == null ? "" : raw;
        value = neutralizeFormula(value);
        boolean needsQuotes = value.indexOf(',') >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0;
        if (value.indexOf('"') >= 0) {
            value = value.replace("\"", "\"\"");
            needsQuotes = true;
        }
        return needsQuotes ? "\"" + value + "\"" : value;
    }

    static String neutralizeFormula(String value) {
        if (value.isEmpty()) {
            return value;
        }
        char c = value.charAt(0);
        if (c == '=' || c == '+' || c == '-' || c == '@' || c == '\t' || c == '\r') {
            return "'" + value;
        }
        return value;
    }

    private static void writeLine(Writer writer, List<String> fields) throws IOException {
        List<String> escaped = new ArrayList<>(fields.size());
        for (String f : fields) {
            escaped.add(escapeField(f));
        }
        writer.write(String.join(",", escaped));
        writer.write("\r\n");
    }

    private static List<String> pad(List<String> row, int width) {
        List<String> out = new ArrayList<>(width);
        for (int i = 0; i < width; i++) {
            out.add(i < row.size() ? (row.get(i) == null ? "" : row.get(i)) : "");
        }
        return out;
    }
}
