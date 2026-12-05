package com.smartslot.service.report;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Presentation-neutral report payload shared by preview, CSV, PDF and print.
 */
public record ReportDocument(
        ReportType type,
        String title,
        String subtitle,
        List<String> metadataLines,
        List<String> summaryLines,
        List<String> columnHeaders,
        List<List<String>> rows,
        LocalDateTime generatedAt,
        boolean draftLabeled,
        boolean empty,
        String emptyMessage) {

    public ReportDocument {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(title, "title");
        subtitle = subtitle == null ? "" : subtitle;
        metadataLines = List.copyOf(metadataLines == null ? List.of() : metadataLines);
        summaryLines = List.copyOf(summaryLines == null ? List.of() : summaryLines);
        columnHeaders = List.copyOf(columnHeaders == null ? List.of() : columnHeaders);
        rows = rows == null ? List.of() : rows.stream().map(List::copyOf).toList();
        Objects.requireNonNull(generatedAt, "generatedAt");
        emptyMessage = emptyMessage == null ? "No rows for the selected filters." : emptyMessage;
    }

    public boolean hasTabularData() {
        return !empty && !rows.isEmpty();
    }

    public static ReportDocument empty(
            ReportType type,
            String title,
            String subtitle,
            List<String> metadata,
            String message,
            LocalDateTime generatedAt,
            boolean draftLabeled) {
        return new ReportDocument(
                type,
                title,
                subtitle,
                metadata,
                List.of(),
                List.of(),
                List.of(),
                generatedAt,
                draftLabeled,
                true,
                message);
    }
}
