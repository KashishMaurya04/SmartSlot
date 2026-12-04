package com.smartslot.ui.scheduling;

import com.smartslot.app.AcademicServices;
import com.smartslot.dto.ReadinessIssue;
import com.smartslot.dto.SchedulingSnapshot;
import com.smartslot.model.AcademicTerm;
import com.smartslot.scheduler.input.SchedulingInputPreparer;
import com.smartslot.scheduler.input.TermSchedulingPolicy;
import com.smartslot.scheduler.model.CancellationToken;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingPurpose;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.optimize.LocalSearchOptimizer;
import com.smartslot.service.TimetableSchedulingService;
import com.smartslot.service.support.ScheduleContentFingerprint;
import com.smartslot.service.support.TermEditPolicy;
import com.smartslot.ui.components.PrimaryButton;
import com.smartslot.ui.components.SecondaryButton;
import com.smartslot.ui.components.SectionHeader;
import com.smartslot.ui.support.AsyncUi;
import com.smartslot.ui.support.ComboBoxLayoutSupport;
import com.smartslot.ui.support.NestedScrollSupport;
import com.smartslot.ui.theme.UiTheme;
import com.smartslot.util.AppClock;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/** Phase 5 timetable generation and saved-draft retrieval workspace. */
public final class TimetableGenerationPanel extends JPanel implements com.smartslot.ui.shell.ModuleViewportAware {

    private final AcademicServices academicServices;
    private final TimetableSchedulingService schedulingService;
    private final AppClock clock;
    /** Separate lanes avoid "already in progress" when tab refresh overlaps readiness load. */
    private final AtomicLong solveBusy = new AtomicLong(0L);
    private final AtomicLong metaBusy = new AtomicLong(0L);
    private final AtomicLong savedBusy = new AtomicLong(0L);
    private final AtomicBoolean suppressSavedTermEvents = new AtomicBoolean(false);
    private final AtomicLong savedListEpoch = new AtomicLong(0L);
    private final AtomicReference<CancellationToken> activeToken = new AtomicReference<>();
    private final AtomicReference<TimetableSchedulingService.PreparedRun> prepared = new AtomicReference<>();
    private final AtomicReference<SchedulingResult> greedyResult = new AtomicReference<>();
    private final AtomicReference<SchedulingResult> backtrackingResult = new AtomicReference<>();
    private final AtomicReference<SchedulingResult> selectedResult = new AtomicReference<>();
    private final AtomicReference<TimetableSchedulingService.AlgorithmChoice> selectedAlgorithm =
            new AtomicReference<>();
    private final AtomicReference<String> selectedContentFingerprint = new AtomicReference<>();
    private final AtomicReference<String> lastSavedContentFingerprint = new AtomicReference<>();
    private final AtomicBoolean saveInFlight = new AtomicBoolean(false);
    private final AtomicLong generationEpoch = new AtomicLong(0L);

    private final JComboBox<TermItem> termCombo = new JComboBox<>();
    private final JComboBox<PurposeItem> purposeCombo = new JComboBox<>();
    private final JComboBox<String> algorithmCombo =
            new JComboBox<>(new String[] {"Greedy", "Backtracking"});
    private final JSpinner timeoutSpinner = new JSpinner(new SpinnerNumberModel(10, 5, 120, 5));
    private final JCheckBox demoAck = new JCheckBox(
            "I acknowledge this is demonstration/planning output for an ended term calendar.");
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel selectionLabel = new JLabel("Selected result: none");
    private final JTextArea readinessArea = new JTextArea(5, 40);
    private final JTextArea resultArea = new JTextArea(10, 40);
    private final TimetableGridPanel gridPanel = new TimetableGridPanel();
    private final PrimaryButton generateButton = new PrimaryButton("Generate Timetable");
    private final SecondaryButton compareButton = new SecondaryButton("Compare Algorithms");
    private final SecondaryButton cancelButton = new SecondaryButton("Cancel");
    private final SecondaryButton saveButton = new SecondaryButton("Save Draft");
    private final SecondaryButton optimizeButton = new SecondaryButton("Optimize selected");
    private final SecondaryButton refreshTerms = new SecondaryButton("Refresh terms");
    private final JCheckBox parallelCompare = new JCheckBox("Parallel comparison");
    private final JCheckBox qualityAwareOrdering = new JCheckBox("Quality-aware candidate ordering");
    private final JRadioButton selectGreedy = new JRadioButton("Use Greedy result");
    private final JRadioButton selectBacktracking = new JRadioButton("Use Backtracking result");
    private final ButtonGroup selectionGroup = new ButtonGroup();
    private final AtomicReference<SchedulingResult> preOptimizeResult = new AtomicReference<>();

    private final JComboBox<TermItem> savedTermCombo = new JComboBox<>();
    private final DefaultTableModel savedModel = new DefaultTableModel(
            new Object[] {
                    "ID", "Name", "Version", "Status", "Algorithm", "Quality", "Created", "Sessions", "Periods"
            },
            0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable savedTable = new JTable(savedModel);
    private final TimetableGridPanel savedGridPanel = new TimetableGridPanel();
    private final JTextArea savedMetaArea = new JTextArea(4, 40);
    private final SecondaryButton refreshSavedButton = new SecondaryButton("Refresh");
    private final SecondaryButton openSavedButton = new SecondaryButton("Open / View");
    private final JLabel savedStatusLabel = new JLabel(" ");
    private JScrollPane savedTableScroll;
    private final JTabbedPane tabs = new JTabbedPane();

    public TimetableGenerationPanel(
            AcademicServices academicServices,
            TimetableSchedulingService schedulingService,
            AppClock clock) {
        super(new BorderLayout(0, 8));
        this.academicServices = Objects.requireNonNull(academicServices);
        this.schedulingService = Objects.requireNonNull(schedulingService);
        this.clock = Objects.requireNonNull(clock);
        setOpaque(false);
        setBorder(new EmptyBorder(16, 16, 16, 16));

        DefaultComboBoxModel<PurposeItem> purposeModel = new DefaultComboBoxModel<>();
        for (SchedulingPurpose purpose : SchedulingPurpose.values()) {
            purposeModel.addElement(new PurposeItem(purpose));
        }
        purposeCombo.setModel(purposeModel);
        ComboBoxLayoutSupport.constrainWidth(termCombo, 220);
        ComboBoxLayoutSupport.constrainWidth(purposeCombo, 200);
        ComboBoxLayoutSupport.constrainWidth(algorithmCombo, 140);
        ComboBoxLayoutSupport.constrainWidth(savedTermCombo, 240);

        selectionGroup.add(selectGreedy);
        selectionGroup.add(selectBacktracking);
        selectGreedy.setOpaque(false);
        selectBacktracking.setOpaque(false);
        selectGreedy.setEnabled(false);
        selectBacktracking.setEnabled(false);
        selectGreedy.addActionListener(e -> applySelectedAlgorithm(TimetableSchedulingService.AlgorithmChoice.GREEDY));
        selectBacktracking.addActionListener(e ->
                applySelectedAlgorithm(TimetableSchedulingService.AlgorithmChoice.BACKTRACKING));

        tabs.addTab("Generate Timetable", buildGenerateTab());
        tabs.addTab("Saved Timetables", buildSavedTab());
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedIndex() == 1) {
                syncSavedTermFromGenerate();
                refreshSavedList(false);
                resetPrimaryWorkspaceScroll();
            } else {
                gridPanel.resetScroll();
                resetPrimaryWorkspaceScroll();
            }
        });
        // Single page surface — shell provides the primary vertical scrollbar (no nested outer scroll).
        add(tabs, BorderLayout.CENTER);

        cancelButton.setEnabled(false);
        saveButton.setEnabled(false);
        generateButton.addActionListener(e -> runSolve(false));
        compareButton.addActionListener(e -> runSolve(true));
        optimizeButton.addActionListener(e -> runOptimize());
        optimizeButton.setEnabled(false);
        cancelButton.addActionListener(e -> {
            CancellationToken token = activeToken.get();
            if (token != null) {
                token.cancel();
            }
        });
        saveButton.addActionListener(e -> saveDraft());
        refreshTerms.addActionListener(e -> loadTerms());
        termCombo.addActionListener(e -> onTermOrPurposeChanged());
        purposeCombo.addActionListener(e -> onTermOrPurposeChanged());
        refreshSavedButton.addActionListener(e -> refreshSavedList(true));
        openSavedButton.addActionListener(e -> openSelectedSaved());
        savedTermCombo.addActionListener(e -> {
            if (!suppressSavedTermEvents.get()) {
                refreshSavedList(false);
            }
        });
        savedTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        savedTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateOpenEnabled();
            }
        });
        loadTerms();
    }

    @Override
    public void onModuleShown() {
        resetPrimaryWorkspaceScroll();
        if (tabs.getSelectedIndex() == 0) {
            gridPanel.resetScroll();
        }
    }

    private JPanel buildGenerateTab() {
        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);
        header.add(new SectionHeader(
                        "Generate Timetable",
                        "Preview is in-memory. Save Draft persists only complete validated results. "
                                + "Compare Algorithms requires an explicit Greedy or Backtracking selection before saving."),
                BorderLayout.NORTH);
        header.add(buildFormCard(), BorderLayout.CENTER);

        statusLabel.setForeground(UiTheme.TEXT_SECONDARY);
        statusLabel.setFont(UiTheme.font(12, Font.PLAIN));
        selectionLabel.setFont(UiTheme.font(12, Font.BOLD));
        selectionLabel.setForeground(UiTheme.TEXT_PRIMARY);
        demoAck.setOpaque(false);
        demoAck.setVisible(false);

        JPanel selectionRow = new JPanel(new GridBagLayout());
        selectionRow.setOpaque(false);
        GridBagConstraints sc = new GridBagConstraints();
        sc.insets = new Insets(2, 4, 2, 4);
        sc.anchor = GridBagConstraints.WEST;
        sc.gridx = 0;
        selectionRow.add(selectionLabel, sc);
        sc.gridx = 1;
        selectionRow.add(selectGreedy, sc);
        sc.gridx = 2;
        selectionRow.add(selectBacktracking, sc);

        JPanel statusBlock = new JPanel(new BorderLayout(0, 4));
        statusBlock.setOpaque(false);
        statusBlock.add(statusLabel, BorderLayout.NORTH);
        statusBlock.add(demoAck, BorderLayout.CENTER);
        statusBlock.add(selectionRow, BorderLayout.SOUTH);
        header.add(statusBlock, BorderLayout.SOUTH);

        readinessArea.setEditable(false);
        readinessArea.setLineWrap(true);
        readinessArea.setWrapStyleWord(true);
        readinessArea.setRows(6);
        readinessArea.setFont(UiTheme.font(12, Font.PLAIN));
        readinessArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Scheduling readiness"),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        readinessArea.setText("Select a term to load readiness metrics.");

        resultArea.setEditable(false);
        resultArea.setLineWrap(true);
        resultArea.setWrapStyleWord(true);
        resultArea.setRows(10);
        resultArea.setFont(UiTheme.font(12, Font.PLAIN));
        resultArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Result summary (selected preview)"),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        resultArea.setText(SchedulingResultFormatter.emptyStateMessage());

        JPanel textBlock = new JPanel(new BorderLayout(8, 8));
        textBlock.setOpaque(false);
        textBlock.add(readinessArea, BorderLayout.NORTH);
        textBlock.add(resultArea, BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(8, 8));
        body.setOpaque(false);
        body.add(header, BorderLayout.NORTH);
        body.add(textBlock, BorderLayout.CENTER);
        body.add(gridPanel, BorderLayout.SOUTH);
        root.add(body, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildSavedTab() {
        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel north = new JPanel(new BorderLayout(0, 8));
        north.setOpaque(false);
        north.add(new SectionHeader(
                        "Saved Timetables",
                        "Read-only historical drafts. Opening a saved timetable never regenerates or re-saves."),
                BorderLayout.NORTH);

        JPanel controls = new JPanel(new BorderLayout(8, 4));
        controls.setOpaque(false);
        JPanel termRow = new JPanel(new BorderLayout(8, 0));
        termRow.setOpaque(false);
        termRow.add(label("Academic term"), BorderLayout.WEST);
        termRow.add(savedTermCombo, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(refreshSavedButton);
        buttons.add(openSavedButton);
        controls.add(termRow, BorderLayout.CENTER);
        controls.add(buttons, BorderLayout.EAST);

        savedStatusLabel.setFont(UiTheme.font(12, Font.PLAIN));
        savedStatusLabel.setForeground(UiTheme.TEXT_SECONDARY);

        JPanel toolbarBlock = new JPanel(new BorderLayout(0, 4));
        toolbarBlock.setOpaque(false);
        toolbarBlock.add(controls, BorderLayout.NORTH);
        toolbarBlock.add(savedStatusLabel, BorderLayout.SOUTH);
        north.add(toolbarBlock, BorderLayout.CENTER);

        savedTable.setRowHeight(28);
        savedTable.setFont(UiTheme.font(12, Font.PLAIN));
        savedTable.getTableHeader().setFont(UiTheme.font(12, Font.BOLD));
        savedTable.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        savedTable.setFillsViewportHeight(true);
        installSavedTableTooltips();
        applySavedColumnWidths();
        savedTableScroll = new JScrollPane(savedTable);
        savedTableScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        NestedScrollSupport.installBoundaryPassthrough(savedTableScroll);
        resizeSavedTableViewport(2);

        JPanel listHost = new JPanel(new BorderLayout());
        listHost.setOpaque(false);
        listHost.setBorder(BorderFactory.createTitledBorder("Saved drafts"));
        listHost.add(savedTableScroll, BorderLayout.CENTER);
        north.add(listHost, BorderLayout.SOUTH);
        root.add(north, BorderLayout.NORTH);

        savedMetaArea.setEditable(false);
        savedMetaArea.setLineWrap(true);
        savedMetaArea.setWrapStyleWord(true);
        savedMetaArea.setRows(6);
        savedMetaArea.setFont(UiTheme.font(12, Font.PLAIN));
        savedMetaArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Selected timetable summary"),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        savedMetaArea.setText(
                "No draft open yet. Select a saved timetable above and click Open / View.");
        JScrollPane metaScroll = new JScrollPane(savedMetaArea);
        metaScroll.setBorder(BorderFactory.createEmptyBorder());
        NestedScrollSupport.installBoundaryPassthrough(metaScroll);
        metaScroll.setPreferredSize(new Dimension(100, 140));

        savedGridPanel.setFiltersEnabled(false);

        JPanel detail = new JPanel(new BorderLayout(0, 8));
        detail.setOpaque(false);
        detail.add(metaScroll, BorderLayout.NORTH);
        detail.add(savedGridPanel, BorderLayout.CENTER);
        root.add(detail, BorderLayout.CENTER);

        openSavedButton.setEnabled(false);
        return root;
    }

    private void installSavedTableTooltips() {
        savedTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                if (c instanceof JLabel label) {
                    String text = value == null ? "" : value.toString();
                    label.setToolTipText(text.isBlank() ? null : text);
                }
                return c;
            }
        });
    }

    private void applySavedColumnWidths() {
        TableColumnModel cols = savedTable.getColumnModel();
        int[] widths = {48, 110, 56, 70, 100, 64, 120, 64, 64};
        for (int i = 0; i < widths.length && i < cols.getColumnCount(); i++) {
            cols.getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    private void resizeSavedTableViewport(int rowCount) {
        if (savedTableScroll == null) {
            return;
        }
        int rows = Math.max(2, Math.min(rowCount, 6));
        int header = savedTable.getTableHeader() == null ? 28 : savedTable.getTableHeader().getPreferredSize().height;
        int height = header + (rows * savedTable.getRowHeight()) + 4;
        savedTableScroll.setPreferredSize(new Dimension(100, height));
        savedTableScroll.revalidate();
    }

    private JPanel buildFormCard() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(true);
        form.setBackground(UiTheme.CARD_BG);
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.WEST;

        gc.gridy = 0;
        gc.gridx = 0;
        gc.weightx = 0;
        form.add(label("Academic term"), gc);
        gc.gridx = 1;
        gc.weightx = 1;
        termCombo.setPrototypeDisplayValue(new TermItem(prototypeTerm()));
        form.add(termCombo, gc);
        gc.gridx = 2;
        gc.weightx = 0;
        form.add(label("Purpose"), gc);
        gc.gridx = 3;
        gc.weightx = 1;
        form.add(purposeCombo, gc);

        gc.gridy = 1;
        gc.gridx = 0;
        gc.weightx = 0;
        form.add(label("Algorithm"), gc);
        gc.gridx = 1;
        gc.weightx = 1;
        form.add(algorithmCombo, gc);
        gc.gridx = 2;
        gc.weightx = 0;
        form.add(label("Timeout (s)"), gc);
        gc.gridx = 3;
        gc.weightx = 1;
        timeoutSpinner.setToolTipText(
                "Greedy budget in seconds. Backtracking uses 3× this value (minimum 30s).");
        form.add(timeoutSpinner, gc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        actions.setOpaque(false);
        actions.add(refreshTerms);
        actions.add(generateButton);
        actions.add(compareButton);
        actions.add(optimizeButton);
        actions.add(cancelButton);
        actions.add(saveButton);

        parallelCompare.setOpaque(false);
        qualityAwareOrdering.setOpaque(false);
        qualityAwareOrdering.setToolTipText(
                "Optional soft preference among hard-feasible candidates. Baseline ordering remains available when unchecked.");
        parallelCompare.setToolTipText(
                "Run Greedy and Backtracking concurrently. Wall-clock may or may not be faster than sequential.");
        JPanel options = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        options.setOpaque(false);
        options.add(parallelCompare);
        options.add(qualityAwareOrdering);

        gc.gridy = 2;
        gc.gridx = 0;
        gc.gridwidth = 4;
        gc.weightx = 1;
        form.add(actions, gc);
        gc.gridy = 3;
        form.add(options, gc);
        form.setMinimumSize(new Dimension(480, 140));
        return form;
    }

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UiTheme.font(12, Font.BOLD));
        l.setForeground(UiTheme.TEXT_PRIMARY);
        return l;
    }

    private static AcademicTerm prototypeTerm() {
        AcademicTerm t = new AcademicTerm();
        t.setAcademicYear("2026-2027");
        t.setTermName("Semester I");
        t.setStatus(com.smartslot.model.enums.TermStatus.ACTIVE);
        return t;
    }

    private void loadTerms() {
        AsyncUi.run(
                academicServices.sessionManager(),
                metaBusy,
                () -> academicServices.academicTerms().listAll(),
                this::populateTerms,
                msg -> {
                    if (!isBusyCollision(msg)) {
                        JOptionPane.showMessageDialog(this, msg, "Timetables", JOptionPane.WARNING_MESSAGE);
                    }
                },
                null);
    }

    private void populateTerms(List<AcademicTerm> terms) {
        suppressSavedTermEvents.set(true);
        try {
            DefaultComboBoxModel<TermItem> model = new DefaultComboBoxModel<>();
            DefaultComboBoxModel<TermItem> savedModelTerms = new DefaultComboBoxModel<>();
            for (AcademicTerm t : terms) {
                model.addElement(new TermItem(t));
                savedModelTerms.addElement(new TermItem(t));
            }
            termCombo.setModel(model);
            savedTermCombo.setModel(savedModelTerms);
        } finally {
            suppressSavedTermEvents.set(false);
        }
        onTermOrPurposeChanged();
    }

    private void onTermOrPurposeChanged() {
        clearPreviewState("Term or purpose changed — previous preview cleared.");
        updatePurposeHints();
        loadReadiness();
    }

    private void clearPreviewState(String message) {
        generationEpoch.incrementAndGet();
        prepared.set(null);
        greedyResult.set(null);
        backtrackingResult.set(null);
        selectedResult.set(null);
        selectedAlgorithm.set(null);
        selectedContentFingerprint.set(null);
        selectionGroup.clearSelection();
        selectGreedy.setEnabled(false);
        selectBacktracking.setEnabled(false);
        selectionLabel.setText("Selected result: none");
        resultArea.setText(message + "\n\n" + SchedulingResultFormatter.emptyStateMessage());
        gridPanel.clearPreview(message);
        updateSaveEnabled();
    }

    private void updatePurposeHints() {
        TermItem item = (TermItem) termCombo.getSelectedItem();
        PurposeItem purposeItem = (PurposeItem) purposeCombo.getSelectedItem();
        if (item == null || purposeItem == null) {
            statusLabel.setText("Select an academic term to begin.");
            demoAck.setVisible(false);
            return;
        }
        AcademicTerm term = item.term();
        boolean ended = TermEditPolicy.isCalendarEnded(term, clock);
        TermSchedulingPolicy.Decision decision =
                TermSchedulingPolicy.evaluate(term, purposeItem.purpose(), clock);
        StringBuilder status = new StringBuilder();
        status.append(term.getStatus()).append(" · ").append(term.getStartDate())
                .append(" → ").append(term.getEndDate());
        if (ended) {
            status.append(" · calendar ended — demonstration/planning only");
            statusLabel.setForeground(UiTheme.WARNING);
        } else {
            status.append(" · active calendar");
            statusLabel.setForeground(UiTheme.TEXT_SECONDARY);
        }
        if (!decision.allowed()) {
            status.append(" · ").append(decision.denialReason());
            statusLabel.setForeground(UiTheme.ERROR);
        }
        statusLabel.setText(status.toString());
        boolean requireAck = ended && purposeItem.purpose() == SchedulingPurpose.EXPIRED_TERM_DEMONSTRATION;
        demoAck.setVisible(requireAck || (ended && purposeItem.purpose() == SchedulingPurpose.FUTURE_PLANNING));
        if (!demoAck.isVisible()) {
            demoAck.setSelected(false);
        }
    }

    private void loadReadiness() {
        TermItem item = (TermItem) termCombo.getSelectedItem();
        if (item == null || item.term().getId() == null) {
            readinessArea.setText("Select a term to load readiness metrics.");
            return;
        }
        long termId = item.term().getId();
        readinessArea.setText("Loading readiness…");
        AsyncUi.run(
                academicServices.sessionManager(),
                metaBusy,
                () -> {
                    SchedulingSnapshot snapshot = schedulingService.loadSnapshotForReadiness(termId);
                    SchedulingProblem problem = SchedulingInputPreparer.fromSnapshot(snapshot);
                    List<ReadinessIssue> issues = academicServices.readiness().analyzeTerm(termId);
                    return new Object[] {snapshot, problem, issues};
                },
                payload -> {
                    SchedulingSnapshot snapshot = (SchedulingSnapshot) payload[0];
                    SchedulingProblem problem = (SchedulingProblem) payload[1];
                    @SuppressWarnings("unchecked")
                    List<ReadinessIssue> issues = (List<ReadinessIssue>) payload[2];
                    readinessArea.setText(formatReadiness(snapshot, problem, issues));
                },
                msg -> {
                    if (isBusyCollision(msg)) {
                        readinessArea.setText("Loading readiness…");
                    } else {
                        readinessArea.setText("Unable to load readiness: " + msg);
                    }
                },
                null);
    }

    private static String formatReadiness(
            SchedulingSnapshot snapshot, SchedulingProblem problem, List<ReadinessIssue> issues) {
        StringBuilder sb = new StringBuilder();
        sb.append("Required sessions: ").append(problem.occurrences().size()).append('\n');
        sb.append("Required weekly periods: ").append(problem.requiredPeriods()).append('\n');
        sb.append("Active faculty: ").append(snapshot.getActiveFaculty().size()).append('\n');
        sb.append("Active batches: ").append(snapshot.getActiveBatches().size()).append('\n');
        sb.append("Active rooms: ").append(snapshot.getActiveRooms().size()).append('\n');
        sb.append("Teaching slots: ").append(snapshot.getOrderedTeachingSlots().size()).append('\n');
        if (issues == null || issues.isEmpty()) {
            sb.append("Readiness warnings: none");
        } else {
            sb.append("Readiness warnings:\n");
            for (ReadinessIssue issue : issues) {
                sb.append("  [").append(issue.getSeverity()).append("] ")
                        .append(issue.getCode()).append(" — ").append(issue.getMessage()).append('\n');
            }
        }
        return sb.toString();
    }

    private void runSolve(boolean compare) {
        TermItem item = (TermItem) termCombo.getSelectedItem();
        PurposeItem purposeItem = (PurposeItem) purposeCombo.getSelectedItem();
        if (item == null || purposeItem == null) {
            return;
        }
        SchedulingPurpose purpose = purposeItem.purpose();
        if (TermEditPolicy.isCalendarEnded(item.term(), clock)
                && purpose == SchedulingPurpose.EXPIRED_TERM_DEMONSTRATION
                && !demoAck.isSelected()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Acknowledge demonstration/planning context for an ended-term calendar before generating.",
                    "Timetables",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        CancellationToken token = new CancellationToken();
        activeToken.set(token);
        long epoch = generationEpoch.incrementAndGet();
        int seconds = ((Number) timeoutSpinner.getValue()).intValue();
        long greedyMs = seconds * 1_000L;
        long backtrackingMs = Math.max(30_000L, greedyMs * 3L);
        SchedulingConfiguration config = new SchedulingConfiguration(
                greedyMs,
                backtrackingMs,
                token,
                SchedulingConfiguration.QualityWeights.defaults(),
                true,
                qualityAwareOrdering.isSelected());
        boolean parallel = compare && parallelCompare.isSelected();
        setRunning(true);
        resultArea.setText(SchedulingResultFormatter.runningStateMessage());
        AsyncUi.run(
                academicServices.sessionManager(),
                solveBusy,
                () -> {
                    var prep = schedulingService.prepare(item.term().getId(), purpose);
                    if (token.isCancelled()) {
                        SchedulingResult cancelled = schedulingService.solve(
                                prep, TimetableSchedulingService.AlgorithmChoice.GREEDY, config);
                        return new Object[] {prep, cancelled, false, TimetableSchedulingService.AlgorithmChoice.GREEDY, epoch};
                    }
                    if (compare) {
                        var cmp = parallel
                                ? schedulingService.compareParallel(prep, config)
                                : schedulingService.compare(prep, config);
                        return new Object[] {prep, cmp, true, null, epoch};
                    }
                    TimetableSchedulingService.AlgorithmChoice choice =
                            "Backtracking".equals(algorithmCombo.getSelectedItem())
                                    ? TimetableSchedulingService.AlgorithmChoice.BACKTRACKING
                                    : TimetableSchedulingService.AlgorithmChoice.GREEDY;
                    SchedulingResult result = schedulingService.solve(prep, choice, config);
                    return new Object[] {prep, result, false, choice, epoch};
                },
                payload -> {
                    long resultEpoch = (Long) payload[4];
                    if (resultEpoch != generationEpoch.get()) {
                        return; // stale after term change / newer run
                    }
                    prepared.set((TimetableSchedulingService.PreparedRun) payload[0]);
                    boolean isCompare = Boolean.TRUE.equals(payload[2]);
                    if (isCompare) {
                        var cmp = (TimetableSchedulingService.ComparisonResult) payload[1];
                        greedyResult.set(cmp.greedy());
                        backtrackingResult.set(cmp.backtracking());
                        selectGreedy.setEnabled(true);
                        selectBacktracking.setEnabled(true);
                        selectionGroup.clearSelection();
                        selectedResult.set(null);
                        selectedAlgorithm.set(null);
                        selectedContentFingerprint.set(null);
                        selectionLabel.setText("Selected result: choose Greedy or Backtracking");
                        resultArea.setText(SchedulingResultFormatter.formatComparison(cmp, prepared.get())
                                + "\n\nSelect Greedy or Backtracking above before saving. "
                                + "Backtracking is not automatically higher quality than Greedy.");
                        gridPanel.clearPreview("Compare complete — select which algorithm result to preview and save.");
                        updateSaveEnabled();
                    } else {
                        SchedulingResult result = (SchedulingResult) payload[1];
                        TimetableSchedulingService.AlgorithmChoice choice =
                                (TimetableSchedulingService.AlgorithmChoice) payload[3];
                        greedyResult.set(choice == TimetableSchedulingService.AlgorithmChoice.GREEDY ? result : null);
                        backtrackingResult.set(
                                choice == TimetableSchedulingService.AlgorithmChoice.BACKTRACKING ? result : null);
                        selectGreedy.setEnabled(choice == TimetableSchedulingService.AlgorithmChoice.GREEDY);
                        selectBacktracking.setEnabled(
                                choice == TimetableSchedulingService.AlgorithmChoice.BACKTRACKING);
                        if (choice == TimetableSchedulingService.AlgorithmChoice.GREEDY) {
                            selectGreedy.setSelected(true);
                        } else {
                            selectBacktracking.setSelected(true);
                        }
                        applySelectedAlgorithm(choice);
                    }
                },
                msg -> {
                    if (epoch != generationEpoch.get()) {
                        return;
                    }
                    resultArea.setText("Generation failed:\n" + msg);
                    JOptionPane.showMessageDialog(this, msg, "Timetables", JOptionPane.WARNING_MESSAGE);
                },
                () -> setRunning(false));
    }

    private void applySelectedAlgorithm(TimetableSchedulingService.AlgorithmChoice choice) {
        SchedulingResult result = choice == TimetableSchedulingService.AlgorithmChoice.BACKTRACKING
                ? backtrackingResult.get()
                : greedyResult.get();
        if (result == null) {
            return;
        }
        preOptimizeResult.set(null);
        selectedAlgorithm.set(choice);
        selectedResult.set(result);
        selectedContentFingerprint.set(ScheduleContentFingerprint.fromAssignments(result.assignments()));
        String label = choice == TimetableSchedulingService.AlgorithmChoice.BACKTRACKING
                ? "Backtracking"
                : "Greedy";
        selectionLabel.setText("Selected result: " + label + " (save target)");
        TimetableSchedulingService.PreparedRun prep = prepared.get();
        if (greedyResult.get() != null && backtrackingResult.get() != null) {
            resultArea.setText(SchedulingResultFormatter.formatComparison(
                    new TimetableSchedulingService.ComparisonResult(greedyResult.get(), backtrackingResult.get()),
                    prep)
                    + "\n\n=== CURRENTLY SELECTED FOR PREVIEW / SAVE: " + label + " ===\n"
                    + SchedulingResultFormatter.formatResult(result, prep, label));
        } else {
            resultArea.setText(SchedulingResultFormatter.formatResult(result, prep, label));
        }
        gridPanel.showResult(prep, result);
        updateSaveEnabled();
    }

    private void runOptimize() {
        TimetableSchedulingService.PreparedRun prep = prepared.get();
        SchedulingResult baseline = selectedResult.get();
        if (prep == null || baseline == null || !baseline.isCompleteAndValid()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Optimization requires an explicitly selected complete valid schedule.",
                    "Timetables",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        CancellationToken token = new CancellationToken();
        activeToken.set(token);
        long epoch = generationEpoch.incrementAndGet();
        SchedulingConfiguration config = new SchedulingConfiguration(
                5_000L,
                5_000L,
                token,
                SchedulingConfiguration.QualityWeights.defaults(),
                true,
                qualityAwareOrdering.isSelected());
        LocalSearchOptimizer.OptimizationBudget budget =
                new LocalSearchOptimizer.OptimizationBudget(30, 300, 8_000L, token);
        setRunning(true);
        resultArea.setText("Optimizing selected schedule (bounded local search)...");
        AsyncUi.run(
                academicServices.sessionManager(),
                solveBusy,
                () -> schedulingService.optimizeSelected(prep, baseline, config, budget),
                report -> {
                    if (epoch != generationEpoch.get()) {
                        return;
                    }
                    preOptimizeResult.set(baseline);
                    selectedResult.set(report.optimized());
                    selectedContentFingerprint.set(
                            ScheduleContentFingerprint.fromAssignments(report.optimized().assignments()));
                    TimetableSchedulingService.AlgorithmChoice choice = selectedAlgorithm.get();
                    if (choice == TimetableSchedulingService.AlgorithmChoice.GREEDY) {
                        greedyResult.set(report.optimized());
                    } else if (choice == TimetableSchedulingService.AlgorithmChoice.BACKTRACKING) {
                        backtrackingResult.set(report.optimized());
                    }
                    StringBuilder sb = new StringBuilder();
                    sb.append("=== LOCAL SEARCH OPTIMIZATION ===\n");
                    sb.append("Improved: ").append(report.improved()).append('\n');
                    sb.append("Quality ").append(String.format("%.2f", report.qualityBefore()))
                            .append(" → ").append(String.format("%.2f", report.qualityAfter()))
                            .append(" (Δ ").append(String.format("%.2f", report.qualityDelta())).append(")\n");
                    sb.append("Iterations: ").append(report.iterations())
                            .append(" · Evaluations: ").append(report.evaluations())
                            .append(" · Accepted: ").append(report.acceptedImprovements()).append('\n');
                    sb.append("Runtime: ").append(report.durationMs()).append(" ms\n");
                    sb.append("Termination: ").append(report.terminationReason()).append('\n');
                    if (report.bestSoFarAfterLimit()) {
                        sb.append("Result is best-so-far after a search limit — not claimed globally optimal.\n");
                    }
                    sb.append('\n').append(SchedulingResultFormatter.formatResult(
                            report.optimized(), prep, "Optimized"));
                    resultArea.setText(sb.toString());
                    gridPanel.showResult(prep, report.optimized());
                    selectionLabel.setText("Selected result: optimized (from "
                            + (choice == null ? "unknown" : choice.name()) + ")");
                    updateSaveEnabled();
                },
                msg -> {
                    if (epoch != generationEpoch.get()) {
                        return;
                    }
                    resultArea.setText("Optimization failed:\n" + msg);
                },
                () -> setRunning(false));
    }

    private void saveDraft() {
        if (!saveInFlight.compareAndSet(false, true)) {
            return;
        }
        TimetableSchedulingService.PreparedRun prep = prepared.get();
        SchedulingResult result = selectedResult.get();
        TimetableSchedulingService.AlgorithmChoice algo = selectedAlgorithm.get();
        String contentFp = selectedContentFingerprint.get();
        if (prep == null || !SchedulingResultFormatter.saveDraftEligible(result) || algo == null) {
            saveInFlight.set(false);
            return;
        }
        if (contentFp != null && contentFp.equals(lastSavedContentFingerprint.get())) {
            saveInFlight.set(false);
            JOptionPane.showMessageDialog(
                    this,
                    "This preview was already saved in this session. Open it from Saved Timetables.",
                    "Timetables",
                    JOptionPane.INFORMATION_MESSAGE);
            updateSaveEnabled();
            return;
        }
        updateSaveEnabled();
        AsyncUi.run(
                academicServices.sessionManager(),
                solveBusy,
                () -> schedulingService.saveDraft(prep, result, algo, null),
                saved -> {
                    lastSavedContentFingerprint.set(contentFp);
                    updateSaveEnabled();
                    JOptionPane.showMessageDialog(
                            this,
                            "Draft timetable saved.\nID: " + saved.timetableId()
                                    + "\nVersion: " + saved.versionNumber()
                                    + "\nName: " + saved.name(),
                            "Timetables",
                            JOptionPane.INFORMATION_MESSAGE);
                },
                msg -> {
                    if (msg != null && msg.contains("equivalent timetable is already saved as id=")) {
                        Long existingId = extractExistingId(msg);
                        int choice = JOptionPane.showConfirmDialog(
                                this,
                                msg + "\n\nOpen the existing saved timetable now?",
                                "Duplicate schedule",
                                JOptionPane.YES_NO_OPTION,
                                JOptionPane.INFORMATION_MESSAGE);
                        if (choice == JOptionPane.YES_OPTION && existingId != null) {
                            openSavedById(existingId);
                        }
                    } else {
                        JOptionPane.showMessageDialog(this, msg, "Timetables", JOptionPane.WARNING_MESSAGE);
                    }
                },
                () -> {
                    saveInFlight.set(false);
                    updateSaveEnabled();
                });
    }

    private static Long extractExistingId(String message) {
        int idx = message.indexOf("id=");
        if (idx < 0) {
            return null;
        }
        StringBuilder digits = new StringBuilder();
        for (int i = idx + 3; i < message.length(); i++) {
            char ch = message.charAt(i);
            if (Character.isDigit(ch)) {
                digits.append(ch);
            } else {
                break;
            }
        }
        if (digits.isEmpty()) {
            return null;
        }
        return Long.parseLong(digits.toString());
    }

    private void syncSavedTermFromGenerate() {
        TermItem item = (TermItem) termCombo.getSelectedItem();
        if (item == null) {
            return;
        }
        suppressSavedTermEvents.set(true);
        try {
            for (int i = 0; i < savedTermCombo.getItemCount(); i++) {
                TermItem candidate = savedTermCombo.getItemAt(i);
                if (candidate != null
                        && candidate.term().getId() != null
                        && candidate.term().getId().equals(item.term().getId())) {
                    savedTermCombo.setSelectedIndex(i);
                    break;
                }
            }
        } finally {
            suppressSavedTermEvents.set(false);
        }
    }

    private void refreshSavedList(boolean showBusyDialog) {
        TermItem item = (TermItem) savedTermCombo.getSelectedItem();
        if (item == null || item.term().getId() == null) {
            savedModel.setRowCount(0);
            resizeSavedTableViewport(2);
            savedStatusLabel.setText("Select an academic term.");
            savedMetaArea.setText("Select an academic term.");
            return;
        }
        long termId = item.term().getId();
        long epoch = savedListEpoch.incrementAndGet();
        savedStatusLabel.setText("Loading saved timetables…");
        refreshSavedButton.setEnabled(false);
        AsyncUi.run(
                academicServices.sessionManager(),
                savedBusy,
                () -> schedulingService.listSavedTimetables(termId),
                rows -> {
                    if (epoch != savedListEpoch.get()) {
                        return;
                    }
                    savedModel.setRowCount(0);
                    for (TimetableSchedulingService.SavedTimetableSummary row : rows) {
                        savedModel.addRow(new Object[] {
                                row.timetableId(),
                                row.name(),
                                row.versionNumber(),
                                row.status(),
                                SavedTimetablePresentation.algorithmLabel(row.algorithmName()),
                                row.qualityScore() == null ? "—" : row.qualityScore(),
                                SavedTimetablePresentation.formatCreated(row.createdAt()),
                                row.scheduledSessions() == null ? "—" : row.scheduledSessions(),
                                row.scheduledPeriods()
                        });
                    }
                    resizeSavedTableViewport(rows.size());
                    if (rows.isEmpty()) {
                        savedStatusLabel.setText("No historical drafts for this term.");
                        savedMetaArea.setText(
                                "No historical drafts found for this term. Generate and Save Draft on the Generate tab first.");
                        savedGridPanel.clearPreview(
                                "No historical draft selected. Open a saved timetable to view its weekly grid.");
                    } else {
                        savedStatusLabel.setText(
                                rows.size() + " historical draft(s) listed. Select a row, then Open / View.");
                        savedMetaArea.setText(
                                "Draft list ready. Select a row above and click Open / View to load the historical summary and grid.");
                    }
                    updateOpenEnabled();
                },
                msg -> {
                    if (epoch != savedListEpoch.get()) {
                        return;
                    }
                    if (isBusyCollision(msg)) {
                        savedStatusLabel.setText(
                                showBusyDialog
                                        ? "Another saved-list operation is already running."
                                        : "Refresh already running…");
                        refreshSavedButton.setEnabled(true);
                        return;
                    }
                    savedStatusLabel.setText("Unable to load saved timetables.");
                    savedMetaArea.setText("Unable to load saved timetables: " + msg);
                    if (showBusyDialog) {
                        JOptionPane.showMessageDialog(this, msg, "Saved Timetables", JOptionPane.WARNING_MESSAGE);
                    }
                },
                () -> refreshSavedButton.setEnabled(true));
    }

    private void updateOpenEnabled() {
        openSavedButton.setEnabled(savedTable.getSelectedRow() >= 0);
    }

    private void openSelectedSaved() {
        int row = savedTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        Object idValue = savedModel.getValueAt(row, 0);
        if (!(idValue instanceof Number number)) {
            return;
        }
        openSavedById(number.longValue());
    }

    private void openSavedById(long timetableId) {
        long epoch = savedListEpoch.get();
        savedMetaArea.setText("Loading timetable " + timetableId + "…");
        openSavedButton.setEnabled(false);
        refreshSavedButton.setEnabled(false);
        AsyncUi.run(
                academicServices.sessionManager(),
                savedBusy,
                () -> schedulingService.loadSavedTimetable(timetableId),
                detail -> {
                    if (epoch != savedListEpoch.get()) {
                        return;
                    }
                    var s = detail.summary();
                    String createdDisplay = SavedTimetablePresentation.formatCreated(s.createdAt());
                    String createdTip = SavedTimetablePresentation.createdTooltip(s.createdAt());
                    savedMetaArea.setText(
                            "Saved timetable (historical — not regenerated)\n"
                                    + "ID: " + s.timetableId()
                                    + "\nName: " + s.name()
                                    + "\nVersion: " + s.versionNumber()
                                    + "\nStatus: " + s.status()
                                    + "\nAlgorithm: "
                                    + SavedTimetablePresentation.algorithmLabel(s.algorithmName())
                                    + "\nPersisted quality: "
                                    + (s.qualityScore() == null ? "—" : s.qualityScore())
                                    + "\nCreated: " + createdDisplay
                                    + (createdTip == null ? "" : " (" + createdTip + ")")
                                    + "\nScheduled sessions (solver metadata): "
                                    + (s.scheduledSessions() == null ? "—" : s.scheduledSessions())
                                    + "\nPersisted periods: " + s.scheduledPeriods()
                                    + "\nSolver run ID: "
                                    + (s.solverRunId() == null ? "—" : s.solverRunId())
                                    + "\n\nQuality breakdowns and live solver metrics are not reconstructed."
                                    + "\nFiltered grid counts below may differ from these global totals.");
                    savedMetaArea.setToolTipText(createdTip);
                    savedGridPanel.showPersisted(
                            detail.snapshot(),
                            detail.entries(),
                            s.qualityScore() == null ? "—" : s.qualityScore().toPlainString(),
                            s.scheduledSessions(),
                            s.scheduledPeriods() == null ? detail.entries().size() : s.scheduledPeriods());
                    savedGridPanel.resetScroll();
                },
                msg -> {
                    if (epoch != savedListEpoch.get()) {
                        return;
                    }
                    if (isBusyCollision(msg)) {
                        savedStatusLabel.setText("Wait for the current saved-list operation to finish.");
                        updateOpenEnabled();
                        refreshSavedButton.setEnabled(true);
                        return;
                    }
                    savedMetaArea.setText("Unable to open saved timetable: " + msg);
                    JOptionPane.showMessageDialog(this, msg, "Saved Timetables", JOptionPane.WARNING_MESSAGE);
                },
                () -> {
                    updateOpenEnabled();
                    refreshSavedButton.setEnabled(true);
                });
    }

    private void setRunning(boolean running) {
        generateButton.setEnabled(!running);
        compareButton.setEnabled(!running);
        optimizeButton.setEnabled(!running
                && selectedResult.get() != null
                && selectedResult.get().isCompleteAndValid());
        cancelButton.setEnabled(running);
        refreshTerms.setEnabled(!running);
        termCombo.setEnabled(!running);
        purposeCombo.setEnabled(!running);
        algorithmCombo.setEnabled(!running);
        timeoutSpinner.setEnabled(!running);
        parallelCompare.setEnabled(!running);
        qualityAwareOrdering.setEnabled(!running);
        selectGreedy.setEnabled(!running && greedyResult.get() != null);
        selectBacktracking.setEnabled(!running && backtrackingResult.get() != null);
        updateSaveEnabled();
    }

    private void updateSaveEnabled() {
        boolean eligible = !saveInFlight.get()
                && SchedulingResultFormatter.saveDraftEligible(selectedResult.get())
                && selectedAlgorithm.get() != null
                && (selectedContentFingerprint.get() == null
                        || !selectedContentFingerprint.get().equals(lastSavedContentFingerprint.get()));
        saveButton.setEnabled(eligible && generateButton.isEnabled());
        if (generateButton.isEnabled()) {
            optimizeButton.setEnabled(
                    selectedResult.get() != null && selectedResult.get().isCompleteAndValid());
        }
    }

    private static boolean isBusyCollision(String message) {
        return message != null && message.contains("already in progress");
    }

    private void resetPrimaryWorkspaceScroll() {
        SwingUtilities.invokeLater(() -> {
            for (Component c = getParent(); c != null; c = c.getParent()) {
                if (c instanceof JScrollPane scroll
                        && scroll.getClientProperty("smartslot.primaryWorkspaceScroll") == Boolean.TRUE) {
                    scroll.getVerticalScrollBar().setValue(0);
                    scroll.getHorizontalScrollBar().setValue(0);
                    return;
                }
            }
            // Fallback: first ancestor scroll pane (shell host) when property not yet set.
            for (Component c = getParent(); c != null; c = c.getParent()) {
                if (c instanceof JScrollPane scroll) {
                    scroll.getVerticalScrollBar().setValue(0);
                    scroll.getHorizontalScrollBar().setValue(0);
                    return;
                }
            }
        });
    }

    public SchedulingResult lastResult() {
        return selectedResult.get();
    }

    /** Immutable problem retained from the last prepared run (for conflict repair search). */
    public SchedulingProblem lastProblem() {
        TimetableSchedulingService.PreparedRun prep = prepared.get();
        return prep == null ? null : prep.problem();
    }

    Dimension preferredControlSizeForTest() {
        return buildFormCard().getPreferredSize();
    }

    boolean isDemoAckVisibleForTest() {
        return demoAck.isVisible();
    }

    String resultTextForTest() {
        return resultArea.getText();
    }

    String selectionLabelForTest() {
        return selectionLabel.getText();
    }

    void selectPurposeForTest(SchedulingPurpose purpose) {
        for (int i = 0; i < purposeCombo.getItemCount(); i++) {
            if (purposeCombo.getItemAt(i).purpose() == purpose) {
                purposeCombo.setSelectedIndex(i);
                break;
            }
        }
    }

    void applyTermForTest(AcademicTerm term) {
        suppressSavedTermEvents.set(true);
        try {
            termCombo.setModel(new DefaultComboBoxModel<>(new TermItem[] {new TermItem(term)}));
            savedTermCombo.setModel(new DefaultComboBoxModel<>(new TermItem[] {new TermItem(term)}));
        } finally {
            suppressSavedTermEvents.set(false);
        }
        onTermOrPurposeChanged();
    }

    Dimension savedActionsPreferredSizeForTest() {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(new SecondaryButton("Refresh"));
        buttons.add(new SecondaryButton("Open / View"));
        return buttons.getPreferredSize();
    }

    int savedTermComboPreferredWidthForTest() {
        return savedTermCombo.getPreferredSize().width;
    }

    int savedTableViewportHeightForTest() {
        return savedTableScroll == null ? -1 : savedTableScroll.getPreferredSize().height;
    }

    void resizeSavedTableViewportForTest(int rows) {
        resizeSavedTableViewport(rows);
    }

    boolean metaBusyReleasedForTest() {
        return metaBusy.get() == 0L;
    }

    boolean savedBusyReleasedForTest() {
        return savedBusy.get() == 0L;
    }

    boolean solveBusyReleasedForTest() {
        return solveBusy.get() == 0L;
    }

    private record TermItem(AcademicTerm term) {
        @Override
        public String toString() {
            return term.getAcademicYear() + " — " + term.getTermName() + " (" + term.getStatus() + ")";
        }
    }

    private record PurposeItem(SchedulingPurpose purpose) {
        @Override
        public String toString() {
            return purpose.displayLabel();
        }
    }
}
