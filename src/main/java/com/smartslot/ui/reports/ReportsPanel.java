package com.smartslot.ui.reports;

import com.smartslot.app.AcademicServices;
import com.smartslot.model.AcademicTerm;
import com.smartslot.service.TimetableSchedulingService;
import com.smartslot.service.TimetableSchedulingService.SavedTimetableSummary;
import com.smartslot.service.report.CsvReportExporter;
import com.smartslot.service.report.PdfReportExporter;
import com.smartslot.service.report.ReportDocument;
import com.smartslot.service.report.ReportPrintSupport;
import com.smartslot.service.report.ReportRequest;
import com.smartslot.service.report.ReportType;
import com.smartslot.service.report.ReportViewMode;
import com.smartslot.service.report.ReportingService;
import com.smartslot.service.support.TimetableLabelFormatter;
import com.smartslot.ui.components.EmptyStatePanel;
import com.smartslot.ui.components.PrimaryButton;
import com.smartslot.ui.components.SecondaryButton;
import com.smartslot.ui.components.SectionHeader;
import com.smartslot.ui.shell.ModuleViewportAware;
import com.smartslot.ui.support.AsyncUi;
import com.smartslot.ui.support.NestedScrollSupport;
import com.smartslot.ui.support.ReportTablePresentation;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Reports & Analytics workspace — full-width compact filters, shared ReportDocument preview/export.
 * EDT construction; generation/export off-EDT via {@link AsyncUi}.
 */
public final class ReportsPanel extends JPanel implements ModuleViewportAware {

    private static final String CARD_EMPTY = "empty";
    private static final String CARD_RESULT = "result";

    private final AcademicServices services;
    private final TimetableSchedulingService schedulingService;
    private final ReportingService reportingService;
    private final AtomicLong busy = new AtomicLong();

    private final JComboBox<IdLabel> reportTypeBox = new JComboBox<>();
    private final JComboBox<IdLabel> termBox = new JComboBox<>();
    private final JComboBox<IdLabel> timetableBox = new JComboBox<>();
    private final JComboBox<IdLabel> viewModeBox = new JComboBox<>();
    private final JComboBox<IdLabel> batchBox = new JComboBox<>();
    private final JComboBox<IdLabel> facultyBox = new JComboBox<>();
    private final JComboBox<IdLabel> roomBox = new JComboBox<>();
    private final JComboBox<IdLabel> departmentBox = new JComboBox<>();
    private final JTextField leaveFromField = new JTextField(10);
    private final JTextField leaveToField = new JTextField(10);

    private final FilterSlot reportTypeSlot = slot("Report type", reportTypeBox);
    private final FilterSlot termSlot = slot("Academic term", termBox);
    private final FilterSlot timetableSlot = slot("Saved timetable", timetableBox);
    private final FilterSlot viewModeSlot = slot("Timetable view", viewModeBox);
    private final FilterSlot batchSlot = slot("Batch", batchBox);
    private final FilterSlot facultySlot = slot("Faculty", facultyBox);
    private final FilterSlot roomSlot = slot("Room", roomBox);
    private final FilterSlot departmentSlot = slot("Department", departmentBox);
    private final FilterSlot leaveFromSlot = slot("Leave from (YYYY-MM-DD)", leaveFromField);
    private final FilterSlot leaveToSlot = slot("Leave to (YYYY-MM-DD)", leaveToField);

    private final JPanel filterGrid = new JPanel(new GridBagLayout());
    private final List<FilterSlot> filterOrder = new ArrayList<>();

    private final PrimaryButton generateBtn = new PrimaryButton("Generate preview");
    private final SecondaryButton csvBtn = new SecondaryButton("Export CSV");
    private final SecondaryButton pdfBtn = new SecondaryButton("Export PDF");
    private final SecondaryButton printBtn = new SecondaryButton("Print…");
    private final SecondaryButton refreshBtn = new SecondaryButton("Refresh filters");

    private final JLabel statusLabel = new JLabel("Select a report type and applicable filters, then click Generate preview.");
    private final JPanel summaryPanel = new JPanel(new BorderLayout(0, 4));
    private final JPanel metricsGrid = new JPanel(new GridLayout(0, 2, 8, 4));
    private final JLabel summaryNotes = new JLabel();
    private final DefaultTableModel tableModel = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JScrollPane tableScroll;
    private final EmptyStatePanel emptyState = new EmptyStatePanel(
            "No report generated",
            "Select a report type and applicable filters, then click Generate preview.");
    private final JPanel resultHost = new JPanel(new CardLayout());
    private final CardLayout resultCards = (CardLayout) resultHost.getLayout();

    private ReportDocument current;
    private long previewGeneration;
    private boolean suppress;

    public ReportsPanel(
            AcademicServices services,
            TimetableSchedulingService schedulingService,
            ReportingService reportingService) {
        super(new BorderLayout(0, 0));
        this.services = services;
        this.schedulingService = schedulingService;
        this.reportingService = reportingService;
        setOpaque(false);
        setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(new SectionHeader(
                "Reports & Analytics",
                "Read-only printable and exportable views of saved timetables, workload, utilization and more."),
                BorderLayout.NORTH);
        top.add(buildConfigCard(), BorderLayout.CENTER);

        JPanel belowConfig = new JPanel(new BorderLayout(0, 6));
        belowConfig.setOpaque(false);
        belowConfig.add(buildActionToolbar(), BorderLayout.NORTH);
        statusLabel.setFont(UiTheme.font(12, Font.PLAIN));
        statusLabel.setForeground(UiTheme.TEXT_SECONDARY);
        belowConfig.add(statusLabel, BorderLayout.SOUTH);
        top.add(belowConfig, BorderLayout.SOUTH);

        summaryPanel.setOpaque(true);
        summaryPanel.setBackground(UiTheme.CARD_BG);
        summaryPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Summary"),
                new EmptyBorder(6, 10, 8, 10)));
        metricsGrid.setOpaque(false);
        summaryNotes.setFont(UiTheme.font(11, Font.PLAIN));
        summaryNotes.setForeground(UiTheme.TEXT_SECONDARY);
        summaryPanel.add(metricsGrid, BorderLayout.CENTER);
        summaryPanel.add(summaryNotes, BorderLayout.SOUTH);

        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(false);
        tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createTitledBorder("Preview"));
        NestedScrollSupport.installBoundaryPassthrough(tableScroll);

        JPanel resultPanel = new JPanel(new BorderLayout(0, 8));
        resultPanel.setOpaque(false);
        resultPanel.add(summaryPanel, BorderLayout.NORTH);
        resultPanel.add(tableScroll, BorderLayout.CENTER);

        JPanel emptyWrap = new JPanel(new BorderLayout());
        emptyWrap.setName(CARD_EMPTY);
        emptyWrap.setOpaque(true);
        emptyWrap.setBackground(UiTheme.CARD_BG);
        emptyWrap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                new EmptyBorder(12, 12, 12, 12)));
        emptyWrap.add(emptyState, BorderLayout.CENTER);

        resultPanel.setName(CARD_RESULT);
        resultHost.setOpaque(false);
        resultHost.add(emptyWrap, CARD_EMPTY);
        resultHost.add(resultPanel, CARD_RESULT);
        resultCards.show(resultHost, CARD_EMPTY);

        add(top, BorderLayout.NORTH);
        add(resultHost, BorderLayout.CENTER);

        for (ReportType t : ReportType.values()) {
            reportTypeBox.addItem(new IdLabel((long) t.ordinal(), t.displayName(), t));
        }
        for (ReportViewMode m : ReportViewMode.values()) {
            viewModeBox.addItem(new IdLabel((long) m.ordinal(), m.label(), m));
        }

        generateBtn.addActionListener(e -> generate());
        refreshBtn.addActionListener(e -> reloadFilters());
        csvBtn.addActionListener(e -> exportCsv());
        pdfBtn.addActionListener(e -> exportPdf());
        printBtn.addActionListener(e -> printReport());

        reportTypeBox.addActionListener(e -> {
            if (!suppress) {
                invalidatePreview("Report type changed — regenerate preview.");
                updateFilterVisibility();
            }
        });
        termBox.addActionListener(e -> {
            if (!suppress) {
                reloadTimetables();
                invalidatePreview("Academic term changed — regenerate preview.");
            }
        });
        timetableBox.addActionListener(e -> {
            if (!suppress) {
                invalidatePreview("Timetable selection changed — regenerate preview.");
            }
        });
        viewModeBox.addActionListener(e -> {
            if (!suppress) {
                invalidatePreview("View mode changed — regenerate preview.");
            }
        });
        for (JComboBox<IdLabel> box : List.of(batchBox, facultyBox, roomBox, departmentBox)) {
            box.addActionListener(e -> {
                if (!suppress) {
                    invalidatePreview("Filter changed — regenerate preview.");
                }
            });
        }
        leaveFromField.getDocument().addDocumentListener(simpleInvalidate());
        leaveToField.getDocument().addDocumentListener(simpleInvalidate());

        setExportEnabled(false);
        updateFilterVisibility();
        SwingUtilities.invokeLater(this::reloadFilters);
    }

    @Override
    public void onModuleShown() {
        reloadFilters();
    }

    private JPanel buildConfigCard() {
        JPanel card = new JPanel(new BorderLayout());
        card.setOpaque(true);
        card.setBackground(UiTheme.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                new EmptyBorder(12, 12, 8, 12)));

        filterOrder.addAll(List.of(
                reportTypeSlot, termSlot, timetableSlot, viewModeSlot,
                batchSlot, facultySlot, roomSlot, departmentSlot,
                leaveFromSlot, leaveToSlot));

        filterGrid.setOpaque(false);
        rebuildFilterGrid();
        card.add(filterGrid, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildActionToolbar() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        row.setOpaque(false);
        row.add(generateBtn);
        row.add(csvBtn);
        row.add(pdfBtn);
        row.add(printBtn);
        row.add(refreshBtn);
        return row;
    }

    private void rebuildFilterGrid() {
        filterGrid.removeAll();
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 8);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        List<FilterSlot> visible = new ArrayList<>();
        for (FilterSlot slot : filterOrder) {
            if (slot.visible) {
                visible.add(slot);
            }
        }
        int columns = 2;
        int i = 0;
        for (FilterSlot slot : visible) {
            int row = i / columns;
            int col = i % columns;
            c.gridx = col * 2;
            c.gridy = row;
            c.weightx = 0;
            filterGrid.add(slot.label, c);
            c.gridx = col * 2 + 1;
            c.weightx = 1;
            slot.field.setMinimumSize(new Dimension(120, 28));
            slot.field.setPreferredSize(new Dimension(220, 28));
            filterGrid.add(slot.field, c);
            i++;
        }
        // Trailing filler so the last odd item does not stretch oddly
        c.gridx = 0;
        c.gridy = (visible.size() + columns - 1) / columns;
        c.weightx = 1;
        c.weighty = 0;
        c.gridwidth = columns * 2;
        filterGrid.add(Box.createVerticalStrut(0), c);
        filterGrid.revalidate();
        filterGrid.repaint();
    }

    private void updateFilterVisibility() {
        ReportType type = selectedReportType();
        Set<FilterKey> keys = relevantFilters(type);
        reportTypeSlot.visible = true;
        termSlot.visible = keys.contains(FilterKey.TERM);
        timetableSlot.visible = keys.contains(FilterKey.TIMETABLE);
        viewModeSlot.visible = keys.contains(FilterKey.VIEW_MODE);
        batchSlot.visible = keys.contains(FilterKey.BATCH);
        facultySlot.visible = keys.contains(FilterKey.FACULTY);
        roomSlot.visible = keys.contains(FilterKey.ROOM);
        departmentSlot.visible = keys.contains(FilterKey.DEPARTMENT);
        leaveFromSlot.visible = keys.contains(FilterKey.LEAVE_FROM);
        leaveToSlot.visible = keys.contains(FilterKey.LEAVE_TO);
        rebuildFilterGrid();
    }

    static Set<FilterKey> relevantFilters(ReportType type) {
        return switch (type) {
            case TIMETABLE -> EnumSet.of(
                    FilterKey.TERM, FilterKey.TIMETABLE, FilterKey.VIEW_MODE,
                    FilterKey.BATCH, FilterKey.FACULTY, FilterKey.ROOM);
            case FACULTY_WORKLOAD -> EnumSet.of(
                    FilterKey.TERM, FilterKey.TIMETABLE, FilterKey.DEPARTMENT, FilterKey.FACULTY);
            case ROOM_UTILIZATION -> EnumSet.of(
                    FilterKey.TERM, FilterKey.TIMETABLE, FilterKey.ROOM);
            case ALGORITHM_PERFORMANCE -> EnumSet.of(
                    FilterKey.TERM, FilterKey.TIMETABLE);
            case CONFLICT_QUALITY -> EnumSet.of(
                    FilterKey.TERM, FilterKey.TIMETABLE);
            case LEAVE_SUBSTITUTION -> EnumSet.of(
                    FilterKey.TERM, FilterKey.FACULTY, FilterKey.LEAVE_FROM, FilterKey.LEAVE_TO);
        };
    }

    private void reloadFilters() {
        suppress = true;
        try {
            Long preserveTerm = selectedId(termBox);
            Long preserveTt = selectedId(timetableBox);
            termBox.removeAllItems();
            for (AcademicTerm t : services.academicTerms().listAll()) {
                String label = t.getAcademicYear() + " / " + t.getTermName() + " (" + t.getId() + ")";
                termBox.addItem(new IdLabel(t.getId(), label, t));
            }
            services.workingTermContext().getSelectedTermId().ifPresentOrElse(
                    id -> selectId(termBox, id),
                    () -> {
                        if (preserveTerm != null) {
                            selectId(termBox, preserveTerm);
                        }
                    });
            reloadTimetables(preserveTt);
            refillAll(batchBox, services.batches().listAll().stream()
                    .map(b -> new IdLabel(b.getId(), b.getCode() + " — " + b.getName(), b)).toList());
            refillAll(facultyBox, services.faculty().listAll().stream()
                    .map(f -> new IdLabel(f.getId(), f.getFacultyCode() + " — " + f.getFullName(), f)).toList());
            refillAll(roomBox, services.rooms().listAll().stream()
                    .map(r -> new IdLabel(r.getId(), r.getCode() + " — " + r.getName(), r)).toList());
            refillAll(departmentBox, services.departments().listAll().stream()
                    .map(d -> new IdLabel(d.getId(), d.getCode() + " — " + d.getName(), d)).toList());
        } catch (RuntimeException ex) {
            setStatus("Could not load filters: " + sanitize(ex.getMessage()), true);
        } finally {
            suppress = false;
            updateFilterVisibility();
        }
    }

    private void reloadTimetables() {
        reloadTimetables(selectedId(timetableBox));
    }

    private void reloadTimetables(Long preserve) {
        timetableBox.removeAllItems();
        Long termId = selectedId(termBox);
        if (termId == null) {
            return;
        }
        try {
            for (SavedTimetableSummary s : schedulingService.listSavedTimetables(termId)) {
                timetableBox.addItem(new IdLabel(
                        s.timetableId(),
                        TimetableLabelFormatter.formatSummary(s),
                        s));
            }
            if (preserve != null) {
                selectId(timetableBox, preserve);
            }
        } catch (RuntimeException ex) {
            setStatus("Could not load timetables: " + sanitize(ex.getMessage()), true);
        }
    }

    private void generate() {
        ReportRequest request;
        try {
            request = buildRequest();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, sanitize(ex.getMessage()), "Reports", JOptionPane.WARNING_MESSAGE);
            return;
        }
        long gen = ++previewGeneration;
        setStatus("Generating report…", false);
        setExportEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> reportingService.generate(request),
                doc -> {
                    if (gen != previewGeneration) {
                        return;
                    }
                    showDocument(doc);
                },
                msg -> {
                    if (gen != previewGeneration) {
                        return;
                    }
                    clearTable();
                    current = null;
                    setExportEnabled(false);
                    showEmptyCard();
                    setStatus(sanitize(msg), true);
                    clearSummary();
                },
                () -> generateBtn.setEnabled(busy.get() == 0L));
    }

    private ReportRequest buildRequest() {
        ReportType type = selectedReportType();
        Long termId = selectedId(termBox);
        if (termId == null) {
            throw new IllegalStateException("Select an academic term.");
        }
        Long tt = timetableSlot.visible ? selectedId(timetableBox) : null;
        ReportViewMode mode = ReportViewMode.BATCH;
        IdLabel view = (IdLabel) viewModeBox.getSelectedItem();
        if (view != null && view.payload() instanceof ReportViewMode m) {
            mode = m;
        }
        return new ReportRequest(
                type,
                termId,
                tt,
                mode,
                batchSlot.visible ? optionalFilter(batchBox) : null,
                facultySlot.visible ? optionalFilter(facultyBox) : null,
                roomSlot.visible ? optionalFilter(roomBox) : null,
                departmentSlot.visible ? optionalFilter(departmentBox) : null,
                leaveFromSlot.visible ? parseDate(leaveFromField.getText()) : null,
                leaveToSlot.visible ? parseDate(leaveToField.getText()) : null);
    }

    private void showDocument(ReportDocument doc) {
        current = doc;
        populateSummary(doc);

        tableModel.setRowCount(0);
        tableModel.setColumnCount(0);
        if (doc.hasTabularData()) {
            for (String h : doc.columnHeaders()) {
                tableModel.addColumn(h);
            }
            for (List<String> row : doc.rows()) {
                Object[] cells = new Object[doc.columnHeaders().size()];
                for (int i = 0; i < cells.length; i++) {
                    String value = i < row.size() ? row.get(i) : "";
                    cells[i] = value;
                }
                tableModel.addRow(cells);
            }
            ReportTablePresentation.apply(table, tableScroll);
            resultCards.show(resultHost, CARD_RESULT);
            setExportEnabled(true);
            setStatus("Preview ready · " + doc.rows().size() + " row(s).", false);
        } else {
            resultCards.show(resultHost, CARD_RESULT);
            setExportEnabled(false);
            setStatus(doc.emptyMessage(), false);
        }
    }

    private void populateSummary(ReportDocument doc) {
        metricsGrid.removeAll();
        List<String> metrics = doc.summaryLines();
        if (metrics.isEmpty() && doc.empty()) {
            metricsGrid.add(metricLabel("Status", "No rows"));
            metricsGrid.add(metricLabel("Detail", doc.emptyMessage()));
        } else {
            for (String line : metrics) {
                String[] parts = splitMetric(line);
                metricsGrid.add(metricLabel(parts[0], parts[1]));
            }
        }
        StringBuilder notes = new StringBuilder();
        notes.append(doc.title());
        if (!doc.subtitle().isBlank()) {
            notes.append(" · ").append(doc.subtitle());
        }
        notes.append(" · Generated ")
                .append(doc.generatedAt().withNano(0).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        if (doc.draftLabeled()) {
            notes.append(" · DRAFT");
        }
        for (String meta : doc.metadataLines()) {
            if (meta == null) {
                continue;
            }
            String lower = meta.toLowerCase();
            if (lower.contains("limitation")
                    || lower.contains("not claimed")
                    || lower.contains("historical")
                    || lower.contains("current independent")
                    || lower.contains("draft timetable")) {
                notes.append(" · ").append(meta);
            }
        }
        summaryNotes.setText("<html><body style='width:100%'>" + escapeHtml(notes.toString()) + "</body></html>");
        summaryPanel.revalidate();
        summaryPanel.repaint();
    }

    private static String[] splitMetric(String line) {
        if (line == null) {
            return new String[] {"Metric", ""};
        }
        int idx = line.indexOf(':');
        if (idx > 0 && idx < line.length() - 1) {
            return new String[] {line.substring(0, idx).trim(), line.substring(idx + 1).trim()};
        }
        return new String[] {"Note", line};
    }

    private static JLabel metricLabel(String label, String value) {
        JLabel l = new JLabel("<html><b>" + escapeHtml(label) + ":</b> "
                + escapeHtml(value == null ? "" : value) + "</html>");
        l.setFont(UiTheme.font(12, Font.PLAIN));
        l.setBorder(new EmptyBorder(2, 0, 2, 8));
        return l;
    }

    private static String escapeHtml(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void clearSummary() {
        metricsGrid.removeAll();
        summaryNotes.setText("");
        summaryPanel.revalidate();
        summaryPanel.repaint();
    }

    private void invalidatePreview(String reason) {
        previewGeneration++;
        current = null;
        clearTable();
        clearSummary();
        showEmptyCard();
        setExportEnabled(false);
        setStatus(reason, false);
    }

    private void showEmptyCard() {
        resultCards.show(resultHost, CARD_EMPTY);
    }

    private void clearTable() {
        tableModel.setRowCount(0);
        tableModel.setColumnCount(0);
    }

    private void exportCsv() {
        if (current == null || !current.hasTabularData()) {
            return;
        }
        Path path = chooseFile("csv", "CSV files", "smartslot-report.csv");
        if (path == null) {
            return;
        }
        try {
            CsvReportExporter.export(current, path);
            setStatus("CSV written: " + path, false);
            JOptionPane.showMessageDialog(this, "CSV exported successfully.", "Reports", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, sanitize(ex.getMessage()), "CSV export failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void exportPdf() {
        if (current == null || !current.hasTabularData()) {
            return;
        }
        Path path = chooseFile("pdf", "PDF files", "smartslot-report.pdf");
        if (path == null) {
            return;
        }
        try {
            PdfReportExporter.export(current, path);
            setStatus("PDF written: " + path, false);
            JOptionPane.showMessageDialog(this, "PDF exported successfully.", "Reports", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, sanitize(ex.getMessage()), "PDF export failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void printReport() {
        if (current == null) {
            return;
        }
        try {
            boolean printed = ReportPrintSupport.printWithDialog(current);
            setStatus(printed ? "Print job submitted." : "Print cancelled.", false);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, sanitize(ex.getMessage()), "Print failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Path chooseFile(String ext, String description, String defaultName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export report");
        chooser.setSelectedFile(new File(defaultName));
        chooser.setFileFilter(new FileNameExtensionFilter(description, ext));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File file = chooser.getSelectedFile();
        Path path = file.toPath();
        if (!path.getFileName().toString().toLowerCase().endsWith("." + ext)) {
            path = path.resolveSibling(path.getFileName().toString() + "." + ext);
        }
        if (Files.exists(path)) {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Overwrite existing file?\n" + path,
                    "Confirm overwrite",
                    JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) {
                return null;
            }
        }
        return path;
    }

    private void setExportEnabled(boolean enabled) {
        csvBtn.setEnabled(enabled);
        pdfBtn.setEnabled(enabled);
        printBtn.setEnabled(enabled && current != null);
    }

    private void setStatus(String text, boolean error) {
        statusLabel.setText(text == null ? "" : text);
        statusLabel.setForeground(error ? UiTheme.ERROR : UiTheme.TEXT_SECONDARY);
    }

    private ReportType selectedReportType() {
        IdLabel item = (IdLabel) reportTypeBox.getSelectedItem();
        if (item != null && item.payload() instanceof ReportType t) {
            return t;
        }
        return ReportType.TIMETABLE;
    }

    private static Long selectedId(JComboBox<IdLabel> box) {
        IdLabel item = (IdLabel) box.getSelectedItem();
        return item == null ? null : item.id();
    }

    private static Long optionalFilter(JComboBox<IdLabel> box) {
        IdLabel item = (IdLabel) box.getSelectedItem();
        if (item == null || item.id() == null || item.id() == 0L) {
            return null;
        }
        return item.id();
    }

    private static void selectId(JComboBox<IdLabel> box, long id) {
        for (int i = 0; i < box.getItemCount(); i++) {
            IdLabel item = box.getItemAt(i);
            if (item != null && item.id() != null && item.id() == id) {
                box.setSelectedIndex(i);
                return;
            }
        }
    }

    private static void refillAll(JComboBox<IdLabel> box, List<IdLabel> items) {
        DefaultComboBoxModel<IdLabel> model = new DefaultComboBoxModel<>();
        model.addElement(new IdLabel(0L, "(All)", null));
        for (IdLabel item : items) {
            model.addElement(item);
        }
        box.setModel(model);
    }

    private static LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return LocalDate.parse(text.trim());
    }

    private static String sanitize(String msg) {
        if (msg == null || msg.isBlank()) {
            return "An unexpected error occurred.";
        }
        return msg.length() > 400 ? msg.substring(0, 400) + "…" : msg;
    }

    private javax.swing.event.DocumentListener simpleInvalidate() {
        return new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                if (!suppress) {
                    invalidatePreview("Filter changed — regenerate preview.");
                }
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                if (!suppress) {
                    invalidatePreview("Filter changed — regenerate preview.");
                }
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                if (!suppress) {
                    invalidatePreview("Filter changed — regenerate preview.");
                }
            }
        };
    }

    private static FilterSlot slot(String label, JComponent field) {
        JLabel l = new JLabel(label);
        l.setForeground(UiTheme.TEXT_SECONDARY);
        return new FilterSlot(l, field);
    }

    // ---- package-visible test hooks ----

    JPanel filterGridForTest() {
        return filterGrid;
    }

    boolean isEmptyStateShowingForTest() {
        for (Component c : resultHost.getComponents()) {
            if (c.isVisible() && CARD_EMPTY.equals(c.getName())) {
                return true;
            }
        }
        return false;
    }

    boolean isResultCardShowingForTest() {
        for (Component c : resultHost.getComponents()) {
            if (c.isVisible() && CARD_RESULT.equals(c.getName())) {
                return true;
            }
        }
        return false;
    }

    boolean isExportEnabledForTest() {
        return csvBtn.isEnabled() && pdfBtn.isEnabled();
    }

    void selectReportTypeForTest(ReportType type) {
        for (int i = 0; i < reportTypeBox.getItemCount(); i++) {
            IdLabel item = reportTypeBox.getItemAt(i);
            if (item.payload() == type) {
                reportTypeBox.setSelectedIndex(i);
                return;
            }
        }
    }

    boolean isFilterVisibleForTest(FilterKey key) {
        return switch (key) {
            case TERM -> termSlot.visible;
            case TIMETABLE -> timetableSlot.visible;
            case VIEW_MODE -> viewModeSlot.visible;
            case BATCH -> batchSlot.visible;
            case FACULTY -> facultySlot.visible;
            case ROOM -> roomSlot.visible;
            case DEPARTMENT -> departmentSlot.visible;
            case LEAVE_FROM -> leaveFromSlot.visible;
            case LEAVE_TO -> leaveToSlot.visible;
        };
    }

    void showDocumentForTest(ReportDocument doc) {
        showDocument(doc);
    }

    void invalidatePreviewForTest(String reason) {
        invalidatePreview(reason);
    }

    enum FilterKey {
        TERM, TIMETABLE, VIEW_MODE, BATCH, FACULTY, ROOM, DEPARTMENT, LEAVE_FROM, LEAVE_TO
    }

    private static final class FilterSlot {
        final JLabel label;
        final JComponent field;
        boolean visible = true;

        FilterSlot(JLabel label, JComponent field) {
            this.label = label;
            this.field = field;
        }
    }

    private record IdLabel(Long id, String label, Object payload) {
        @Override
        public String toString() {
            return label;
        }
    }
}
