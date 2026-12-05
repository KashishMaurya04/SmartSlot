package com.smartslot.ui.management;

import com.smartslot.app.AcademicServices;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyLeave;
import com.smartslot.model.Timetable;
import com.smartslot.model.enums.TimetableStatus;
import com.smartslot.service.SubstitutionService;
import com.smartslot.service.leave.AffectedSession;
import com.smartslot.service.leave.LeaveImpactReport;
import com.smartslot.service.substitution.EligibleSubstitute;
import com.smartslot.service.substitution.RejectedSubstitute;
import com.smartslot.service.substitution.SubstituteSearchResult;
import com.smartslot.service.substitution.SubstitutionDemoScenarios;
import com.smartslot.service.substitution.SubstitutionExplainability;
import com.smartslot.model.TimeSlot;
import com.smartslot.ui.components.PrimaryButton;
import com.smartslot.ui.components.SecondaryButton;
import com.smartslot.ui.components.SectionHeader;
import com.smartslot.ui.shell.ModuleViewportAware;
import com.smartslot.ui.support.AdaptiveTableSupport;
import com.smartslot.ui.support.AdaptiveTextSupport;
import com.smartslot.ui.support.AsyncUi;
import com.smartslot.ui.support.NestedScrollSupport;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Leave impact and substitute recommendations.
 * <p>
 * Data is reloaded on module show and via Refresh — construction-time load alone is insufficient
 * because the working academic term is selected asynchronously after shell open.
 */
public final class SubstitutionManagementPanel extends JPanel implements ModuleViewportAware {

    private final AcademicServices services;
    private final AtomicLong busy = new AtomicLong(0L);
    private final AtomicLong loadGeneration = new AtomicLong(0L);

    private final JComboBox<LeaveOption> leaveBox = new JComboBox<>();
    private final JTextField dateField = new JTextField(12);
    private final JComboBox<SourceOption> sourceBox = new JComboBox<>(SourceOption.values());
    private final JComboBox<TimetableOption> draftBox = new JComboBox<>();
    private final JComboBox<DemoOption> demoScenarioBox = new JComboBox<>();
    private final JLabel activeTimetableLabel = new JLabel(" ");
    private final JLabel modeBanner = new JLabel(" ");
    private final JLabel modeDetailLabel = new JLabel(" ");
    private final JLabel operationalNoteLabel = new JLabel(" ");
    private final JLabel statusLabel = new JLabel(" ");
    /** Row 1: approved leave + date — separate from source/draft to prevent FlowLayout wrap clipping. */
    private final JPanel leaveDateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    /** Row 2: timetable source (always) + draft / demo / ACTIVE identity. */
    private final JPanel sourceDraftRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    private final JPanel draftFieldPanel;
    private final JPanel demoFieldPanel;
    private final JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    private final JPanel writeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    private final SessionTable sessionTable = new SessionTable();
    private final CandidateTable candidateTable = new CandidateTable();
    private final JTextArea rejectedArea = new JTextArea();
    private final JPanel sessionScroll;
    private final JPanel candidateScroll;
    private final JScrollPane rejectedScroll;
    private final PrimaryButton simulateBtn = new PrimaryButton("Analyze impact");
    private final SecondaryButton refreshBtn = new SecondaryButton("Refresh data");
    private final SecondaryButton suggestBtn = new SecondaryButton("Suggest substitute");
    private final SecondaryButton acceptBtn = new SecondaryButton("Accept");
    private final SecondaryButton rejectBtn = new SecondaryButton("Reject");
    private final SecondaryButton cancelBtn = new SecondaryButton("Cancel");

    private List<FacultyLeave> approvedLeaves = List.of();
    private List<Timetable> timetables = List.of();
    private Map<Long, Faculty> facultyById = Map.of();
    private boolean operationalModeAvailable;
    private boolean simulationOnly = true;
    private boolean catalogReady;
    private boolean loadFailed;
    private long lastSubstitutionId;
    private boolean suppressListeners;
    private Long preserveLeaveId;
    private Long preserveDraftId;
    private SubstitutionDemoScenarios.DemoScenario activeDemo;
    private Map<Long, String> subjectNames = Map.of();
    private Map<Long, String> batchNames = Map.of();
    private Map<Long, TimeSlot> slotsById = Map.of();

    public SubstitutionManagementPanel(AcademicServices services) {
        super(new BorderLayout());
        this.services = services;
        setOpaque(false);
        setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        header.add(new SectionHeader(
                        "Substitutions",
                        "Analyze affected sessions and rank substitutes. Operational writes require an ACTIVE timetable."),
                BorderLayout.CENTER);
        stack.add(header);
        stack.add(Box.createVerticalStrut(8));

        leaveBox.setPrototypeDisplayValue(new LeaveOption(
                0L, "FAC000 — Prototype Faculty Name · Full day · 2026-01-01 … 2026-01-03"));
        leaveBox.setMaximumSize(new Dimension(420, leaveBox.getPreferredSize().height));
        draftBox.setPrototypeDisplayValue(new TimetableOption(
                0L, "Prototype Draft Name v9 (DRAFT) · q=99.99 · id 999"));
        draftBox.setMaximumSize(new Dimension(480, draftBox.getPreferredSize().height));
        sourceBox.setMaximumSize(new Dimension(220, sourceBox.getPreferredSize().height));
        dateField.setColumns(12);
        dateField.setMaximumSize(new Dimension(140, dateField.getPreferredSize().height));
        modeDetailLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        operationalNoteLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));


        leaveDateRow.setOpaque(false);
        leaveDateRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        leaveDateRow.add(labeled("Approved leave", leaveBox));
        leaveDateRow.add(labeled("Date (YYYY-MM-DD)", dateField));
        stack.add(leaveDateRow);
        stack.add(Box.createVerticalStrut(4));

        sourceDraftRow.setOpaque(false);
        sourceDraftRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        sourceDraftRow.add(labeled("Timetable source", sourceBox));
        draftFieldPanel = labeled("Draft timetable", draftBox);
        sourceDraftRow.add(draftFieldPanel);
        demoScenarioBox.setPrototypeDisplayValue(new DemoOption(
                "POS_ELIGIBLE", "Leave with eligible substitutes (prototype width)"));
        for (SubstitutionDemoScenarios.DemoScenario s : SubstitutionDemoScenarios.all()) {
            demoScenarioBox.addItem(new DemoOption(s.id(), s.title()));
        }
        demoFieldPanel = labeled("Demonstration scenario", demoScenarioBox);
        demoFieldPanel.setVisible(false);
        sourceDraftRow.add(demoFieldPanel);
        activeTimetableLabel.setFont(UiTheme.font(12, Font.PLAIN));
        activeTimetableLabel.setForeground(UiTheme.TEXT_SECONDARY);
        activeTimetableLabel.setVisible(false);
        sourceDraftRow.add(activeTimetableLabel);
        stack.add(sourceDraftRow);
        stack.add(Box.createVerticalStrut(4));

        actionRow.setOpaque(false);
        actionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        actionRow.add(simulateBtn);
        actionRow.add(refreshBtn);
        stack.add(actionRow);
        stack.add(Box.createVerticalStrut(4));
        fitControlRows();

        modeBanner.setFont(UiTheme.font(13, Font.BOLD));
        modeBanner.setForeground(UiTheme.PRIMARY_BLUE);
        modeBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(modeBanner);
        stack.add(Box.createVerticalStrut(2));
        modeDetailLabel.setFont(UiTheme.font(12, Font.PLAIN));
        modeDetailLabel.setForeground(UiTheme.TEXT_SECONDARY);
        modeDetailLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(modeDetailLabel);
        stack.add(Box.createVerticalStrut(2));
        operationalNoteLabel.setFont(UiTheme.font(12, Font.PLAIN));
        operationalNoteLabel.setForeground(UiTheme.TEXT_SECONDARY);
        operationalNoteLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(operationalNoteLabel);
        stack.add(Box.createVerticalStrut(2));

        statusLabel.setFont(UiTheme.font(12, Font.PLAIN));
        statusLabel.setForeground(UiTheme.TEXT_SECONDARY);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(statusLabel);
        stack.add(Box.createVerticalStrut(8));

        sessionScroll = wrapTable("Affected sessions", sessionTable.table);
        candidateScroll = wrapTable("Eligible substitutes (ranked)", candidateTable.table);
        AdaptiveTableSupport.apply(sessionTable.table, (JScrollPane) sessionScroll.getClientProperty("scroll"));
        AdaptiveTableSupport.apply(candidateTable.table, (JScrollPane) candidateScroll.getClientProperty("scroll"));
        sessionScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        candidateScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(sessionScroll);
        stack.add(Box.createVerticalStrut(8));
        stack.add(candidateScroll);
        stack.add(Box.createVerticalStrut(8));

        rejectedArea.setEditable(false);
        rejectedArea.setFont(UiTheme.font(12, Font.PLAIN));
        rejectedArea.setLineWrap(true);
        rejectedArea.setWrapStyleWord(true);
        rejectedArea.setBackground(UiTheme.CARD_BG);
        rejectedArea.setBorder(new EmptyBorder(8, 10, 8, 10));
        rejectedScroll = new JScrollPane(rejectedArea);
        rejectedScroll.setBorder(BorderFactory.createTitledBorder("Status / rejected substitutes"));
        NestedScrollSupport.installBoundaryPassthrough(rejectedScroll);
        AdaptiveTextSupport.install(rejectedArea, rejectedScroll);
        rejectedScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(rejectedScroll);
        stack.add(Box.createVerticalStrut(8));

        writeRow.setOpaque(false);
        writeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        writeRow.add(suggestBtn);
        writeRow.add(acceptBtn);
        writeRow.add(rejectBtn);
        writeRow.add(cancelBtn);
        stack.add(writeRow);

        add(stack, BorderLayout.NORTH);

        sessionTable.table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !suppressListeners) {
                loadCandidatesForSelection();
            }
        });
        simulateBtn.addActionListener(e -> simulate());
        refreshBtn.addActionListener(e -> reloadData());
        leaveBox.addActionListener(e -> {
            if (!suppressListeners) {
                onLeaveSelected();
            }
        });
        dateField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onInputsChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onInputsChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onInputsChanged();
            }
        });
        sourceBox.addActionListener(e -> {
            if (!suppressListeners) {
                clearResults(false);
                activeDemo = null;
                populateDraftBox(preserveDraftId);
                updateModeAndActions();
                updateStatusFromCatalog();
            }
        });
        draftBox.addActionListener(e -> {
            if (!suppressListeners) {
                clearResults(false);
                updateModeAndActions();
            }
        });
        demoScenarioBox.addActionListener(e -> {
            if (!suppressListeners) {
                clearResults(false);
                syncDemoLeaveDate();
                updateModeAndActions();
            }
        });
        suggestBtn.addActionListener(e -> suggest());
        acceptBtn.addActionListener(e -> acceptSub());
        rejectBtn.addActionListener(e -> rejectSub());
        cancelBtn.addActionListener(e -> cancelSub());

        suppressListeners = true;
        sourceBox.setSelectedItem(SourceOption.SIMULATION_DRAFT);
        draftBox.setModel(new DefaultComboBoxModel<>(new TimetableOption[] {
                new TimetableOption(null, "(select draft)")
        }));
        suppressListeners = false;
        setStatus("Open this module or click Refresh data to load approved leaves and drafts.", false);
        updateModeAndActions();
        // Initial load is deferred to onModuleShown(): working term is selected asynchronously
        // after shell construction, so constructor-time load often saw termId=0 and empty drafts.
    }

    @Override
    public void onModuleShown() {
        reloadData();
    }

    /** Reload approved leaves and term timetables (EDT-safe entry). */
    public void reloadData() {
        preserveLeaveId = selectedLeaveId();
        preserveDraftId = selectedDraftId();
        catalogReady = false;
        loadFailed = false;
        setStatus("Loading approved leaves and timetables…", false);
        updateModeAndActions();

        long generation = loadGeneration.incrementAndGet();
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    List<FacultyLeave> approved = SubstitutionCatalogSupport.approvedLeavesOnly(
                            services.facultyLeaves().listAll());
                    List<Faculty> faculty = services.faculty().listAll();
                    Long termId = services.workingTermContext().getSelectedTermId().orElse(null);
                    boolean operational = false;
                    List<Timetable> list = List.of();
                    if (termId != null && termId > 0L) {
                        operational = services.substitutions().isOperationalMode(termId);
                        list = services.substitutions().listTimetablesForTerm(termId);
                    }
                    return new CatalogSnapshot(approved, faculty, termId, operational, list);
                },
                snapshot -> {
                    if (generation != loadGeneration.get()) {
                        return;
                    }
                    applyCatalog(snapshot);
                },
                msg -> {
                    if (generation != loadGeneration.get()) {
                        return;
                    }
                    loadFailed = true;
                    catalogReady = false;
                    setStatus("Data loading failed: " + sanitize(msg), true);
                    rejectedArea.setText(
                            "Could not load Substitutions catalog.\n"
                                    + sanitize(msg)
                                    + "\n\nUse Refresh data after the database is available.");
                    AdaptiveTextSupport.refresh(rejectedArea, rejectedScroll);
                    updateModeAndActions();
                },
                () -> {});
    }

    private void applyCatalog(CatalogSnapshot snapshot) {
        Map<Long, Faculty> map = new HashMap<>();
        for (Faculty f : snapshot.faculty()) {
            map.put(f.getId(), f);
        }
        facultyById = map;
        approvedLeaves = snapshot.approvedLeaves();
        timetables = snapshot.timetables() == null ? List.of() : snapshot.timetables();
        operationalModeAvailable = snapshot.operational();
        catalogReady = true;
        loadFailed = false;

        suppressListeners = true;
        try {
            LeaveOption[] leaveOptions = approvedLeaves.stream()
                    .map(l -> new LeaveOption(l, SubstitutionCatalogSupport.facultyOf(map, l.getFacultyId())))
                    .toArray(LeaveOption[]::new);
            leaveBox.setModel(new DefaultComboBoxModel<>(leaveOptions));
            if (leaveOptions.length > 0) {
                int idx = indexOfLeave(leaveOptions, preserveLeaveId);
                leaveBox.setSelectedIndex(idx >= 0 ? idx : 0);
                FacultyLeave selected = leaveForOption((LeaveOption) leaveBox.getSelectedItem());
                LocalDate init = SubstitutionCatalogSupport.initialDateForLeave(selected);
                dateField.setText(init == null ? "" : init.toString());
            } else {
                dateField.setText("");
            }

            if (!operationalModeAvailable) {
                sourceBox.setSelectedItem(SourceOption.SIMULATION_DRAFT);
            }
            populateDraftBox(preserveDraftId);
        } finally {
            suppressListeners = false;
        }

        clearResults(false);
        updateStatusFromCatalog();
        updateModeAndActions();
    }

    private void populateDraftBox(Long preferredId) {
        List<Timetable> eligible = SubstitutionCatalogSupport.simulationEligibleTimetables(timetables);
        List<TimetableOption> options = new ArrayList<>();
        options.add(new TimetableOption(null, "(select draft)"));
        TimetableOption preferred = null;
        TimetableOption firstDraft = null;
        for (Timetable t : eligible) {
            TimetableOption opt = new TimetableOption(t.getId(), SubstitutionCatalogSupport.formatDraftLabel(t));
            options.add(opt);
            if (preferredId != null && preferredId.equals(t.getId())) {
                preferred = opt;
            }
            if (firstDraft == null && t.getStatus() == TimetableStatus.DRAFT) {
                firstDraft = opt;
            }
        }
        draftBox.setModel(new DefaultComboBoxModel<>(options.toArray(TimetableOption[]::new)));
        if (sourceBox.getSelectedItem() == SourceOption.SIMULATION_DRAFT) {
            if (preferred != null) {
                draftBox.setSelectedItem(preferred);
            } else if (firstDraft != null) {
                draftBox.setSelectedItem(firstDraft);
            }
        }
    }

    private void updateStatusFromCatalog() {
        Long termId = services.workingTermContext().getSelectedTermId().orElse(null);
        StringBuilder detail = new StringBuilder();
        if (termId == null || termId <= 0L) {
            setStatus("No working academic term selected. Choose a term on the Dashboard, then Refresh data.", true);
            detail.append("Draft timetables cannot load until a working academic term is selected.\n");
            detail.append("Approved leaves load independently of timetable activation.\n");
        } else if (approvedLeaves.isEmpty()) {
            setStatus("No eligible APPROVED leaves found. Approve a leave in Faculty Leaves, then Refresh data.", true);
            detail.append("PENDING, REJECTED and CANCELLED leaves are excluded from this selector.\n");
            detail.append("Historical APPROVED leaves remain eligible for draft simulation.\n");
        } else if (sourceBox.getSelectedItem() == SourceOption.SIMULATION_DRAFT
                && SubstitutionCatalogSupport.simulationEligibleTimetables(timetables).isEmpty()) {
            setStatus("No DRAFT/ARCHIVED timetables for the working term. Generate or save a draft first.", true);
            detail.append("Simulation does not require an ACTIVE timetable, but it does need a saved draft.\n");
            detail.append("Operational writes stay disabled until an ACTIVE timetable exists.\n");
        } else {
            setStatus(
                    "Ready: " + approvedLeaves.size() + " approved leave(s), "
                            + SubstitutionCatalogSupport.simulationEligibleTimetables(timetables).size()
                            + " simulation timetable(s). Select inputs and Analyze impact.",
                    false);
            detail.append("Context: ")
                    .append(simulationOnly ? "DRAFT SIMULATION — no database writes." : "OPERATIONAL.")
                    .append('\n');
            if (simulationOnly) {
                detail.append("No ACTIVE timetable for this term (or Simulation source selected).\n");
            }
        }
        rejectedArea.setText(detail.toString());
        AdaptiveTextSupport.refresh(rejectedArea, rejectedScroll);
    }

    private void onLeaveSelected() {
        LeaveOption option = (LeaveOption) leaveBox.getSelectedItem();
        FacultyLeave leave = leaveForOption(option);
        LocalDate init = SubstitutionCatalogSupport.initialDateForLeave(leave);
        suppressListeners = true;
        try {
            dateField.setText(init == null ? "" : init.toString());
        } finally {
            suppressListeners = false;
        }
        clearResults(false);
        updateModeAndActions();
    }

    private void onInputsChanged() {
        if (suppressListeners) {
            return;
        }
        clearResults(false);
        updateModeAndActions();
    }

    private void clearResults(boolean wipeStatusBanner) {
        sessionTable.setRows(List.of());
        candidateTable.clear();
        lastSubstitutionId = 0L;
        if (wipeStatusBanner) {
            rejectedArea.setText("");
            AdaptiveTextSupport.refresh(rejectedArea, rejectedScroll);
        }
    }

    private void updateModeAndActions() {
        Long termId = services.workingTermContext().getSelectedTermId().orElse(null);
        SourceOption source = (SourceOption) sourceBox.getSelectedItem();
        boolean demoSelected = source == SourceOption.DEMONSTRATION;
        boolean simulationSelected = source == SourceOption.SIMULATION_DRAFT;
        boolean operationalSelected = source == SourceOption.OPERATIONAL_ACTIVE;
        simulationOnly = demoSelected || !operationalModeAvailable || simulationSelected;

        draftFieldPanel.setVisible(simulationSelected);
        demoFieldPanel.setVisible(demoSelected);
        if (demoSelected) {
            activeTimetableLabel.setVisible(false);
            leaveBox.setEnabled(false);
            dateField.setEditable(false);
            syncDemoLeaveDate();
        } else if (simulationSelected) {
            activeTimetableLabel.setVisible(false);
            leaveBox.setEnabled(true);
            dateField.setEditable(true);
        } else {
            leaveBox.setEnabled(true);
            dateField.setEditable(true);
            Timetable active = findActiveTimetable();
            if (active == null) {
                activeTimetableLabel.setText("No ACTIVE timetable — select Simulation (draft) or Demonstration.");
            } else {
                activeTimetableLabel.setText("ACTIVE: " + SubstitutionCatalogSupport.formatDraftLabel(active));
            }
            activeTimetableLabel.setVisible(true);
        }

        if (demoSelected) {
            modeBanner.setText("Demonstration Mode");
            modeBanner.setForeground(UiTheme.PRIMARY_BLUE);
            modeDetailLabel.setText(
                    "Using sample data to demonstrate substitute eligibility and ranking. No changes will be saved.");
            modeDetailLabel.setForeground(UiTheme.TEXT_SECONDARY);
            operationalNoteLabel.setText(
                    "Synthetic demonstration records are separate from MySQL leave and substitution rows.");
            operationalNoteLabel.setForeground(UiTheme.TEXT_SECONDARY);
        } else if (operationalSelected && !operationalModeAvailable) {
            modeBanner.setText("Operational mode unavailable");
            modeBanner.setForeground(UiTheme.WARNING);
            modeDetailLabel.setText(
                    "An activated timetable is required to manage operational substitutions.");
            modeDetailLabel.setForeground(UiTheme.TEXT_SECONDARY);
            operationalNoteLabel.setText(
                    "Choose Draft Simulation or Demonstration Mode. Timetable activation is not performed automatically.");
            operationalNoteLabel.setForeground(UiTheme.TEXT_SECONDARY);
        } else if (simulationSelected || simulationOnly) {
            modeBanner.setText("Draft Simulation Mode");
            modeBanner.setForeground(UiTheme.PRIMARY_BLUE);
            modeDetailLabel.setText(
                    "Analyzing saved timetable data. Results are for preview only and will not modify existing records.");
            modeDetailLabel.setForeground(UiTheme.TEXT_SECONDARY);
            if (!operationalModeAvailable) {
                operationalNoteLabel.setText(
                        "Operational substitutions require an activated timetable.");
            } else {
                operationalNoteLabel.setText(
                        "Switch to Operational only when an ACTIVE timetable is selected and writes are intended.");
            }
            operationalNoteLabel.setForeground(UiTheme.TEXT_SECONDARY);
        } else {
            modeBanner.setText("Operational Mode");
            modeBanner.setForeground(UiTheme.SUCCESS);
            modeDetailLabel.setText(
                    "Writes are enabled against the ACTIVE timetable. Suggest / Accept / Reject will persist.");
            modeDetailLabel.setForeground(UiTheme.TEXT_SECONDARY);
            operationalNoteLabel.setText(" ");
        }

        boolean analyzeOk;
        if (demoSelected) {
            analyzeOk = busy.get() == 0L && selectedDemoScenario() != null;
        } else if (operationalSelected && !operationalModeAvailable) {
            analyzeOk = false;
        } else {
            analyzeOk = catalogReady
                    && !loadFailed
                    && busy.get() == 0L
                    && SubstitutionCatalogSupport.isAnalyzeSelectionComplete(
                            selectedLeave(),
                            parseDateOrNull(),
                            simulationSelected,
                            selectedDraftId(),
                            termId);
        }
        simulateBtn.setEnabled(analyzeOk);
        refreshBtn.setEnabled(busy.get() == 0L);

        boolean writes = catalogReady && !simulationOnly && !demoSelected;
        suggestBtn.setEnabled(writes);
        acceptBtn.setEnabled(writes && lastSubstitutionId > 0);
        rejectBtn.setEnabled(writes && lastSubstitutionId > 0);
        cancelBtn.setEnabled(writes && lastSubstitutionId > 0);

        fitControlRows();
        leaveDateRow.revalidate();
        sourceDraftRow.revalidate();
        actionRow.revalidate();
        writeRow.revalidate();
        revalidate();
    }

    private void syncDemoLeaveDate() {
        SubstitutionDemoScenarios.DemoScenario demo = selectedDemoScenario();
        if (demo == null) {
            return;
        }
        suppressListeners = true;
        try {
            dateField.setText(demo.analysisDate().toString());
        } finally {
            suppressListeners = false;
        }
    }

    private SubstitutionDemoScenarios.DemoScenario selectedDemoScenario() {
        DemoOption opt = (DemoOption) demoScenarioBox.getSelectedItem();
        if (opt == null) {
            return null;
        }
        return SubstitutionDemoScenarios.byId(opt.id());
    }

    private Timetable findActiveTimetable() {
        for (Timetable t : timetables) {
            if (t.getStatus() == TimetableStatus.ACTIVE) {
                return t;
            }
        }
        return null;
    }

    private void fitControlRows() {
        for (JPanel row : List.of(leaveDateRow, sourceDraftRow, actionRow, writeRow)) {
            Dimension pref = row.getPreferredSize();
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Math.max(36, pref.height)));
        }
    }

    private void simulate() {
        if (!simulateBtn.isEnabled()) {
            return;
        }
        if (sourceBox.getSelectedItem() == SourceOption.DEMONSTRATION) {
            simulateDemonstration();
            return;
        }
        if (sourceBox.getSelectedItem() == SourceOption.OPERATIONAL_ACTIVE && !operationalModeAvailable) {
            JOptionPane.showMessageDialog(
                    this,
                    "No ACTIVE timetable is available. Choose Simulation (draft) or Demonstration.",
                    "Substitutions",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        long termId;
        try {
            termId = requireTerm();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Substitutions", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        FacultyLeave leave = selectedLeave();
        LocalDate date = parseDateOrNull();
        String dateError = SubstitutionCatalogSupport.validateAnalysisDate(leave, date);
        if (dateError != null) {
            JOptionPane.showMessageDialog(this, dateError, "Substitutions", JOptionPane.WARNING_MESSAGE);
            return;
        }
        SubstitutionService.TimetableSource source = sourceBox.getSelectedItem() == SourceOption.OPERATIONAL_ACTIVE
                ? SubstitutionService.TimetableSource.OPERATIONAL_ACTIVE
                : SubstitutionService.TimetableSource.SIMULATION_DRAFT;
        Long draftId = selectedDraftId();
        if (source == SubstitutionService.TimetableSource.SIMULATION_DRAFT && draftId == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Select a draft timetable for simulation.",
                    "Substitutions",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        activeDemo = null;
        subjectNames = Map.of();
        batchNames = Map.of();
        slotsById = Map.of();
        setBusy(true);
        setStatus("Analyzing affected sessions…", false);
        long generation = loadGeneration.incrementAndGet();
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> services.substitutions().analyzeLeaveImpact(leave.getId(), date, termId, source, draftId),
                report -> applyImpactReport(generation, leave, date, source, draftId, report),
                msg -> {
                    if (generation != loadGeneration.get()) {
                        return;
                    }
                    setStatus("Analysis failed: " + sanitize(msg), true);
                    JOptionPane.showMessageDialog(this, sanitize(msg), "Substitutions", JOptionPane.WARNING_MESSAGE);
                },
                () -> setBusy(false));
    }

    private void simulateDemonstration() {
        SubstitutionDemoScenarios.DemoScenario demo = selectedDemoScenario();
        if (demo == null) {
            JOptionPane.showMessageDialog(
                    this, "Select a demonstration scenario.", "Substitutions", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        setBusy(true);
        setStatus("Running demonstration analysis (in-memory)…", false);
        long generation = loadGeneration.incrementAndGet();
        AsyncUi.run(
                services.sessionManager(),
                busy,
                demo::analyze,
                report -> {
                    if (generation != loadGeneration.get()) {
                        return;
                    }
                    activeDemo = demo;
                    subjectNames = demo.subjectNames();
                    batchNames = demo.batchNames();
                    slotsById = demo.slotsById();
                    facultyById = new HashMap<>();
                    for (Faculty f : demo.faculty()) {
                        facultyById.put(f.getId(), f);
                    }
                    applyImpactReport(
                            generation,
                            demo.leave(),
                            demo.analysisDate(),
                            null,
                            null,
                            report);
                    rejectedArea.setText(
                            SubstitutionDemoScenarios.BANNER + "\n"
                                    + demo.description() + "\n\n"
                                    + rejectedArea.getText());
                    AdaptiveTextSupport.refresh(rejectedArea, rejectedScroll);
                },
                msg -> {
                    if (generation != loadGeneration.get()) {
                        return;
                    }
                    setStatus("Demonstration analysis failed: " + sanitize(msg), true);
                },
                () -> setBusy(false));
    }

    private void applyImpactReport(
            long generation,
            FacultyLeave leave,
            LocalDate date,
            SubstitutionService.TimetableSource source,
            Long draftId,
            LeaveImpactReport report) {
        if (generation != loadGeneration.get()) {
            return;
        }
        List<AffectedSession> sessions = report.affectedSessions();
        sessionTable.setRows(sessions);
        candidateTable.clear();
        String identity = analysisIdentity(leave, date, source, draftId);
        if (sessions.isEmpty()) {
            setStatus("No affected sessions for " + date + " — empty impact (not a ranking result).", false);
            rejectedArea.setText(
                    identity
                            + "Empty affected-session result: no scheduled teaching sessions overlap this leave "
                            + "on " + date + ".\n"
                            + "This does not verify substitute ranking.\n");
        } else {
            setStatus("Found " + sessions.size() + " affected session group(s). Select a row to rank substitutes.", false);
            rejectedArea.setText(
                    identity
                            + "Found " + sessions.size() + " affected session group(s). "
                            + "Select a row to rank substitute candidates for that session only.\n");
        }
        AdaptiveTextSupport.refresh(rejectedArea, rejectedScroll);
    }

    private void loadCandidatesForSelection() {
        int row = sessionTable.table.getSelectedRow();
        if (row < 0) {
            return;
        }
        AffectedSession session = sessionTable.get(row);
        if (sourceBox.getSelectedItem() == SourceOption.DEMONSTRATION) {
            loadDemoCandidates(session);
            return;
        }
        long termId = services.workingTermContext().getSelectedTermId().orElse(0L);
        FacultyLeave leave = selectedLeave();
        LocalDate date = parseDateOrNull();
        if (leave == null || termId == 0L || date == null) {
            return;
        }
        SubstitutionService.TimetableSource source = sourceBox.getSelectedItem() == SourceOption.OPERATIONAL_ACTIVE
                ? SubstitutionService.TimetableSource.OPERATIONAL_ACTIVE
                : SubstitutionService.TimetableSource.SIMULATION_DRAFT;
        Long draftId = selectedDraftId();

        setBusy(true);
        setStatus("Ranking substitute candidates…", false);
        long generation = loadGeneration.incrementAndGet();
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> services.substitutions().findSubstitutes(
                        leave.getId(), date, session.sessionGroupId(), termId, source, draftId),
                result -> publishCandidateResult(generation, session, leave, result),
                msg -> {
                    if (generation != loadGeneration.get()) {
                        return;
                    }
                    setStatus("Substitute search failed: " + sanitize(msg), true);
                    JOptionPane.showMessageDialog(this, sanitize(msg), "Substitutions", JOptionPane.WARNING_MESSAGE);
                },
                () -> setBusy(false));
    }

    private void loadDemoCandidates(AffectedSession session) {
        SubstitutionDemoScenarios.DemoScenario demo = activeDemo != null ? activeDemo : selectedDemoScenario();
        if (demo == null) {
            return;
        }
        setBusy(true);
        setStatus("Ranking demonstration substitutes…", false);
        long generation = loadGeneration.incrementAndGet();
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> demo.findSubstitutes(session),
                result -> publishCandidateResult(generation, session, demo.leave(), result),
                msg -> {
                    if (generation != loadGeneration.get()) {
                        return;
                    }
                    setStatus("Demonstration substitute search failed: " + sanitize(msg), true);
                },
                () -> setBusy(false));
    }

    private void publishCandidateResult(
            long generation,
            AffectedSession session,
            FacultyLeave leave,
            SubstituteSearchResult result) {
        if (generation != loadGeneration.get()) {
            return;
        }
        candidateTable.setRows(result.eligible());
        Faculty original = leave == null ? null : facultyById.get(leave.getFacultyId());
        StringBuilder text = new StringBuilder();
        if (activeDemo != null) {
            text.append(SubstitutionDemoScenarios.BANNER).append("\n\n");
        }
        text.append(SubstitutionExplainability.sessionSummary(
                session, original, subjectNames, batchNames, slotsById));
        text.append('\n').append(SubstitutionExplainability.rankingExplanation()).append('\n');
        text.append(SubstitutionExplainability.eligibleBlock(result.eligible(), session.entries().size()));
        text.append('\n').append(SubstitutionExplainability.rejectedBlock(result.rejected()));
        if (result.eligible().isEmpty()) {
            setStatus("Affected session has no eligible substitute (not global infeasibility).", false);
        } else {
            setStatus(result.eligible().size() + " ranked eligible substitute(s) for the selected session.", false);
        }
        rejectedArea.setText(text.toString());
        AdaptiveTextSupport.refresh(rejectedArea, rejectedScroll);
    }

    private void suggest() {
        if (simulationOnly || sourceBox.getSelectedItem() == SourceOption.DEMONSTRATION) {
            JOptionPane.showMessageDialog(
                    this,
                    "Suggest is disabled in simulation and demonstration modes.",
                    "Substitutions",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int sRow = sessionTable.table.getSelectedRow();
        int cRow = candidateTable.table.getSelectedRow();
        if (sRow < 0 || cRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a session and a substitute.", "Substitutions", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        AffectedSession session = sessionTable.get(sRow);
        EligibleSubstitute sub = candidateTable.get(cRow);
        long termId = requireTerm();
        FacultyLeave leave = selectedLeave();
        LocalDate date = parseDateOrNull();
        if (leave == null || date == null) {
            return;
        }

        setBusy(true);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> services.substitutions().suggest(
                        leave.getId(), date, session.sessionGroupId(), sub.facultyId(), termId),
                ids -> {
                    lastSubstitutionId = ids.isEmpty() ? 0L : ids.getFirst();
                    updateModeAndActions();
                    JOptionPane.showMessageDialog(
                            this,
                            "Suggested " + ids.size() + " period row(s).",
                            "Substitutions",
                            JOptionPane.INFORMATION_MESSAGE);
                },
                msg -> JOptionPane.showMessageDialog(this, sanitize(msg), "Substitutions", JOptionPane.WARNING_MESSAGE),
                () -> setBusy(false));
    }

    private void acceptSub() {
        transition("Accepted", () -> services.substitutions().accept(lastSubstitutionId));
    }

    private void rejectSub() {
        transition("Rejected", () -> services.substitutions().reject(lastSubstitutionId));
    }

    private void cancelSub() {
        transition("Cancelled", () -> services.substitutions().cancel(lastSubstitutionId));
    }

    private void transition(String label, Runnable action) {
        if (simulationOnly || lastSubstitutionId <= 0) {
            return;
        }
        setBusy(true);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    action.run();
                    return null;
                },
                ignored -> JOptionPane.showMessageDialog(this, label + ".", "Substitutions", JOptionPane.INFORMATION_MESSAGE),
                msg -> JOptionPane.showMessageDialog(this, sanitize(msg), "Substitutions", JOptionPane.WARNING_MESSAGE),
                () -> setBusy(false));
    }

    private long requireTerm() {
        long termId = services.workingTermContext().getSelectedTermId().orElse(0L);
        if (termId == 0L) {
            throw new com.smartslot.exception.ValidationException("Select a working academic term on the dashboard.");
        }
        return termId;
    }

    private FacultyLeave selectedLeave() {
        return leaveForOption((LeaveOption) leaveBox.getSelectedItem());
    }

    private FacultyLeave leaveForOption(LeaveOption option) {
        if (option == null) {
            return null;
        }
        return SubstitutionCatalogSupport.findLeave(approvedLeaves, option.id());
    }

    private Long selectedLeaveId() {
        LeaveOption opt = (LeaveOption) leaveBox.getSelectedItem();
        return opt == null ? null : opt.id();
    }

    private Long selectedDraftId() {
        TimetableOption opt = (TimetableOption) draftBox.getSelectedItem();
        return opt == null ? null : opt.id();
    }

    private LocalDate parseDateOrNull() {
        String text = dateField.getText() == null ? "" : dateField.getText().trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (Exception ex) {
            return null;
        }
    }

    private void setBusy(boolean on) {
        if (!on) {
            updateModeAndActions();
        } else {
            simulateBtn.setEnabled(false);
            refreshBtn.setEnabled(false);
        }
    }

    private void setStatus(String text, boolean warn) {
        statusLabel.setText(text == null ? " " : text);
        statusLabel.setForeground(warn ? UiTheme.WARNING : UiTheme.TEXT_SECONDARY);
    }

    private static String sanitize(String message) {
        if (message == null || message.isBlank()) {
            return "The operation failed.";
        }
        String trimmed = message.trim();
        if (trimmed.length() > 400) {
            return trimmed.substring(0, 400) + "…";
        }
        return trimmed;
    }

    private static int indexOfLeave(LeaveOption[] options, Long id) {
        if (id == null) {
            return -1;
        }
        for (int i = 0; i < options.length; i++) {
            if (options[i].id() == id) {
                return i;
            }
        }
        return -1;
    }

    // --- test seams ---

    public int toolbarPreferredHeightForTest() {
        fitControlRows();
        return leaveDateRow.getPreferredSize().height
                + sourceDraftRow.getPreferredSize().height
                + actionRow.getPreferredSize().height;
    }

    public Dimension analyzeButtonSizeForTest() {
        return simulateBtn.getPreferredSize();
    }

    public JScrollPane sessionScrollForTest() {
        return (JScrollPane) sessionScroll.getClientProperty("scroll");
    }

    public int approvedLeaveCountForTest() {
        return leaveBox.getItemCount();
    }

    public int draftOptionCountForTest() {
        return Math.max(0, draftBox.getItemCount() - 1);
    }

    public boolean analyzeEnabledForTest() {
        return simulateBtn.isEnabled();
    }

    public String statusTextForTest() {
        return statusLabel.getText();
    }

    public String dateTextForTest() {
        return dateField.getText();
    }

    public boolean sourceSelectorVisibleForTest() {
        return sourceBox.isVisible() && sourceDraftRow.isVisible();
    }

    public boolean draftSelectorVisibleForTest() {
        return draftFieldPanel.isVisible() && draftBox.isVisible();
    }

    public java.awt.Rectangle sourceBoxBoundsInPanelForTest() {
        return javax.swing.SwingUtilities.convertRectangle(
                sourceBox.getParent(), sourceBox.getBounds(), this);
    }

    public java.awt.Rectangle draftBoxBoundsInPanelForTest() {
        return javax.swing.SwingUtilities.convertRectangle(
                draftBox.getParent(), draftBox.getBounds(), this);
    }

    public Long selectedDraftIdForTest() {
        return selectedDraftId();
    }

    public boolean writeActionsEnabledForTest() {
        return suggestBtn.isEnabled() || acceptBtn.isEnabled() || rejectBtn.isEnabled() || cancelBtn.isEnabled();
    }

    public void applyCatalogForTest(CatalogSnapshot snapshot) {
        applyCatalog(snapshot);
    }

    public void layoutForTest(int width, int height) {
        setSize(width, height);
        doLayout();
        leaveDateRow.doLayout();
        sourceDraftRow.doLayout();
        actionRow.doLayout();
        fitControlRows();
        validate();
    }

    private String analysisIdentity(
            FacultyLeave leave,
            LocalDate date,
            SubstitutionService.TimetableSource source,
            Long draftId) {
        StringBuilder sb = new StringBuilder();
        Faculty faculty = leave == null ? null : facultyById.get(leave.getFacultyId());
        sb.append("Analysis context\n");
        sb.append("  Faculty: ")
                .append(faculty == null
                        ? ("id " + (leave == null ? "?" : leave.getFacultyId()))
                        : (faculty.getFacultyCode() + " — " + faculty.getFullName()))
                .append('\n');
        sb.append("  Leave ID: ").append(leave == null ? "?" : leave.getId()).append('\n');
        sb.append("  Date: ").append(date).append('\n');
        if (source == null && activeDemo != null) {
            sb.append("  Mode: Demonstration scenario (").append(activeDemo.id()).append(")\n");
        } else if (source == SubstitutionService.TimetableSource.SIMULATION_DRAFT) {
            sb.append("  Mode: Simulation (draft)\n");
            Timetable draft = findTimetable(draftId);
            sb.append("  Draft: ")
                    .append(draft == null
                            ? ("id " + draftId)
                            : SubstitutionCatalogSupport.formatDraftLabel(draft))
                    .append('\n');
        } else {
            sb.append("  Mode: Operational (ACTIVE)\n");
            Timetable active = findActiveTimetable();
            sb.append("  ACTIVE timetable: ")
                    .append(active == null ? "(none)" : SubstitutionCatalogSupport.formatDraftLabel(active))
                    .append('\n');
        }
        sb.append('\n');
        return sb.toString();
    }

    private Timetable findTimetable(Long id) {
        if (id == null) {
            return null;
        }
        for (Timetable t : timetables) {
            if (id.equals(t.getId())) {
                return t;
            }
        }
        return null;
    }

    public record CatalogSnapshot(
            List<FacultyLeave> approvedLeaves,
            List<Faculty> faculty,
            Long termId,
            boolean operational,
            List<Timetable> timetables) {
    }

    private static JPanel wrapTable(String title, JTable table) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(UiTheme.font(12, Font.BOLD));
        panel.add(label, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        NestedScrollSupport.installBoundaryPassthrough(scroll);
        panel.add(scroll, BorderLayout.CENTER);
        panel.putClientProperty("scroll", scroll);
        return panel;
    }

    private static JPanel labeled(String label, Component field) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        panel.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(UiTheme.font(12, Font.PLAIN));
        l.setForeground(UiTheme.TEXT_SECONDARY);
        panel.add(l);
        panel.add(field);
        return panel;
    }

    private enum SourceOption {
        OPERATIONAL_ACTIVE("Operational (ACTIVE)"),
        SIMULATION_DRAFT("Simulation (draft)"),
        DEMONSTRATION("Demonstration scenario");

        private final String label;

        SourceOption(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private record DemoOption(String id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record LeaveOption(long id, String label) {
        LeaveOption(FacultyLeave leave, Faculty faculty) {
            this(leave.getId(), SubstitutionCatalogSupport.formatLeaveLabel(leave, faculty));
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private record TimetableOption(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private final class SessionTable {
        private final Model model = new Model();
        private final JTable table = new JTable(model);

        SessionTable() {
            table.setRowHeight(26);
            table.setFillsViewportHeight(false);
        }

        void setRows(List<AffectedSession> rows) {
            model.rows = new ArrayList<>(rows);
            model.fireTableDataChanged();
        }

        AffectedSession get(int viewRow) {
            return model.rows.get(viewRow);
        }

        private final class Model extends AbstractTableModel {
            private List<AffectedSession> rows = List.of();
            private final String[] cols = {"Date", "Session group", "Subject", "Batch", "Periods"};

            @Override
            public int getRowCount() {
                return rows.size();
            }

            @Override
            public int getColumnCount() {
                return cols.length;
            }

            @Override
            public String getColumnName(int column) {
                return cols[column];
            }

            @Override
            public Object getValueAt(int rowIndex, int columnIndex) {
                AffectedSession s = rows.get(rowIndex);
                return switch (columnIndex) {
                    case 0 -> s.calendarDate();
                    case 1 -> s.sessionGroupId();
                    case 2 -> subjectNames.getOrDefault(s.subjectId(), "id " + s.subjectId());
                    case 3 -> batchNames.getOrDefault(s.batchId(), "id " + s.batchId());
                    case 4 -> s.entries().size();
                    default -> "";
                };
            }
        }
    }

    private static final class CandidateTable {
        private final Model model = new Model();
        private final JTable table = new JTable(model);

        CandidateTable() {
            table.setRowHeight(26);
            table.setFillsViewportHeight(false);
        }

        void setRows(List<EligibleSubstitute> rows) {
            model.rows = new ArrayList<>(rows);
            model.fireTableDataChanged();
        }

        void clear() {
            model.rows = List.of();
            model.fireTableDataChanged();
        }

        EligibleSubstitute get(int viewRow) {
            return model.rows.get(viewRow);
        }

        private static final class Model extends AbstractTableModel {
            private List<EligibleSubstitute> rows = List.of();
            private final String[] cols = {
                "Code", "Name", "Projected load", "Remaining", "Subs today", "Same dept"
            };

            @Override
            public int getRowCount() {
                return rows.size();
            }

            @Override
            public int getColumnCount() {
                return cols.length;
            }

            @Override
            public String getColumnName(int column) {
                return cols[column];
            }

            @Override
            public Object getValueAt(int rowIndex, int columnIndex) {
                EligibleSubstitute e = rows.get(rowIndex);
                return switch (columnIndex) {
                    case 0 -> e.facultyCode();
                    case 1 -> e.fullName();
                    case 2 -> e.projectedWeeklyPeriods();
                    case 3 -> e.remainingCapacity() == Integer.MAX_VALUE ? "∞" : e.remainingCapacity();
                    case 4 -> e.existingSubstitutionsOnDate();
                    case 5 -> e.sameDepartment() ? "Yes" : "No";
                    default -> "";
                };
            }
        }
    }
}
