package com.smartslot.ui.scheduling;

import com.smartslot.scheduler.model.CancellationToken;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.repair.ConflictDemoScenarios;
import com.smartslot.scheduler.repair.ConflictDiagnoser;
import com.smartslot.scheduler.repair.ConflictDiagnosis;
import com.smartslot.scheduler.repair.DiagnosisPresentation;
import com.smartslot.scheduler.repair.RankedRepairEngine;
import com.smartslot.scheduler.repair.RepairPresentation;
import com.smartslot.scheduler.repair.RepairRecommendation;
import com.smartslot.scheduler.repair.RepairSearchBudget;
import com.smartslot.session.SessionManager;
import com.smartslot.ui.components.SecondaryButton;
import com.smartslot.ui.components.SectionHeader;
import com.smartslot.ui.support.AdaptiveListSupport;
import com.smartslot.ui.support.AdaptiveTextSupport;
import com.smartslot.ui.support.AsyncUi;
import com.smartslot.ui.support.NestedScrollSupport;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * Conflict diagnosis, ranked repairs, and in-memory what-if simulation.
 * Demonstration scenarios never touch the database.
 */
public final class ConflictAnalysisPanel extends JPanel {

    private final Supplier<SchedulingResult> liveResultSupplier;
    private final Supplier<SchedulingProblem> liveProblemSupplier;
    private final SessionManager sessionManager;
    private final AtomicLong busy = new AtomicLong(0L);

    private final JComboBox<SourceItem> sourceCombo = new JComboBox<>();
    private final JComboBox<DemoItem> demoCombo = new JComboBox<>();
    private final JLabel bannerLabel = new JLabel(" ");
    private final JLabel summaryLabel = new JLabel(" ");
    private final DefaultListModel<ConflictDiagnosis> conflictModel = new DefaultListModel<>();
    private final JList<ConflictDiagnosis> conflictList = new JList<>(conflictModel);
    private final DefaultListModel<RepairRecommendation> repairModel = new DefaultListModel<>();
    private final JList<RepairRecommendation> repairList = new JList<>(repairModel);
    private final JTextArea detailArea = new JTextArea();
    private final JScrollPane detailScroll;
    private final JScrollPane conflictScroll;
    private final JScrollPane repairScroll;
    private final JPanel listsRow = new JPanel();
    private final SecondaryButton refreshButton = new SecondaryButton("Refresh");
    private final SecondaryButton findRepairsButton = new SecondaryButton("Find ranked repairs");
    private final SecondaryButton simulateButton = new SecondaryButton("Simulate selected repair");
    private final SecondaryButton discardButton = new SecondaryButton("Discard simulation");

    private final AtomicReference<SchedulingResult> sourceResult = new AtomicReference<>();
    private final AtomicReference<SchedulingProblem> sourceProblem = new AtomicReference<>();
    private final AtomicReference<SchedulingResult> simulatedResult = new AtomicReference<>();
    private final AtomicReference<Boolean> demonstrationMode = new AtomicReference<>(false);

    public ConflictAnalysisPanel(Supplier<SchedulingResult> resultSupplier) {
        this(resultSupplier, () -> null, null);
    }

    public ConflictAnalysisPanel(
            Supplier<SchedulingResult> resultSupplier,
            Supplier<SchedulingProblem> problemSupplier,
            SessionManager sessionManager) {
        super(new BorderLayout(0, 8));
        this.liveResultSupplier = Objects.requireNonNullElse(resultSupplier, () -> null);
        this.liveProblemSupplier = Objects.requireNonNullElse(problemSupplier, () -> null);
        this.sessionManager = sessionManager;
        setOpaque(false);
        setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.setAlignmentX(Component.LEFT_ALIGNMENT);
        north.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        north.add(new SectionHeader(
                        "Conflict analysis",
                        "Diagnose hard conflicts, unscheduled sessions, and ranked in-memory repairs. "
                                + "Demonstration scenarios never write to the database."),
                BorderLayout.CENTER);
        stack.add(north);
        stack.add(Box.createVerticalStrut(8));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        controls.setOpaque(false);
        controls.setAlignmentX(Component.LEFT_ALIGNMENT);
        sourceCombo.addItem(new SourceItem("LIVE", "Live selected preview"));
        sourceCombo.addItem(new SourceItem("DEMO", "Demonstration scenario"));
        demoCombo.setEnabled(false);
        for (ConflictDemoScenarios.DemoScenario s : ConflictDemoScenarios.all()) {
            demoCombo.addItem(new DemoItem(s));
        }
        controls.add(new JLabel("Source:"));
        controls.add(sourceCombo);
        controls.add(new JLabel("Scenario:"));
        controls.add(demoCombo);
        stack.add(controls);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.add(refreshButton);
        actions.add(findRepairsButton);
        actions.add(simulateButton);
        actions.add(discardButton);
        stack.add(actions);
        stack.add(Box.createVerticalStrut(6));

        bannerLabel.setFont(UiTheme.font(12, Font.BOLD));
        bannerLabel.setForeground(UiTheme.PRIMARY_NAVY);
        bannerLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(bannerLabel);
        summaryLabel.setFont(UiTheme.font(12, Font.PLAIN));
        summaryLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(summaryLabel);
        stack.add(Box.createVerticalStrut(6));

        conflictList.setCellRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel label = new JLabel(DiagnosisPresentation.listLabel(value));
            label.setOpaque(true);
            label.setBackground(isSelected ? UiTheme.CELL_THEORY : UiTheme.CARD_BG);
            label.setBorder(new EmptyBorder(4, 6, 4, 6));
            return label;
        });
        conflictList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        conflictList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showConflictDetail(conflictList.getSelectedValue());
                updateRepairActionEnablement();
            }
        });

        repairList.setCellRenderer((list, value, index, isSelected, cellHasFocus) -> {
            String text = value == null ? "" : RepairPresentation.listLabel(value, sourceProblem.get());
            JLabel label = new JLabel(text);
            label.setOpaque(true);
            label.setBackground(isSelected ? UiTheme.CELL_THEORY : UiTheme.CARD_BG);
            label.setBorder(new EmptyBorder(4, 6, 4, 6));
            return label;
        });
        repairList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        repairList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showRepairDetail(repairList.getSelectedValue());
                updateRepairActionEnablement();
            }
        });
        updateRepairActionEnablement();

        detailArea.setEditable(false);
        detailArea.setFont(UiTheme.font(12, Font.PLAIN));
        detailArea.setLineWrap(true);
        detailArea.setWrapStyleWord(true);
        detailArea.setBackground(UiTheme.CARD_BG);
        detailArea.setBorder(new EmptyBorder(8, 10, 8, 10));
        detailScroll = new JScrollPane(detailArea);
        detailScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        detailScroll.getViewport().setBackground(UiTheme.CARD_BG);
        NestedScrollSupport.installBoundaryPassthrough(detailScroll);
        AdaptiveTextSupport.install(detailArea, detailScroll);

        conflictScroll = new JScrollPane(conflictList);
        conflictScroll.setBorder(BorderFactory.createTitledBorder("Conflicts"));
        NestedScrollSupport.installBoundaryPassthrough(conflictScroll);
        AdaptiveListSupport.apply(conflictList, conflictScroll, 8);

        repairScroll = new JScrollPane(repairList);
        repairScroll.setBorder(BorderFactory.createTitledBorder("Ranked repairs"));
        NestedScrollSupport.installBoundaryPassthrough(repairScroll);
        AdaptiveListSupport.apply(repairList, repairScroll, 8);

        listsRow.setOpaque(false);
        listsRow.setLayout(new BoxLayout(listsRow, BoxLayout.X_AXIS));
        listsRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        conflictScroll.setAlignmentY(Component.TOP_ALIGNMENT);
        repairScroll.setAlignmentY(Component.TOP_ALIGNMENT);
        listsRow.add(conflictScroll);
        listsRow.add(Box.createHorizontalStrut(8));
        listsRow.add(repairScroll);
        stack.add(listsRow);
        stack.add(Box.createVerticalStrut(6));
        detailScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        stack.add(detailScroll);

        add(stack, BorderLayout.NORTH);

        sourceCombo.addActionListener(e -> onSourceChanged());
        demoCombo.addActionListener(e -> {
            if (isDemoSource()) {
                loadCurrentSource();
            }
        });
        refreshButton.addActionListener(e -> loadCurrentSource());
        findRepairsButton.addActionListener(e -> findRepairs());
        simulateButton.addActionListener(e -> simulateSelected());
        discardButton.addActionListener(e -> discardSimulation());

        addAncestorListener(new AncestorListener() {
            @Override
            public void ancestorAdded(AncestorEvent event) {
                if (isShowing()) {
                    SwingUtilities.invokeLater(() -> {
                        loadCurrentSource();
                        AdaptiveTextSupport.refresh(detailArea, detailScroll);
                    });
                }
            }

            @Override
            public void ancestorRemoved(AncestorEvent event) {
            }

            @Override
            public void ancestorMoved(AncestorEvent event) {
            }
        });
        loadCurrentSource();
    }

    private boolean isDemoSource() {
        SourceItem item = (SourceItem) sourceCombo.getSelectedItem();
        return item != null && "DEMO".equals(item.id());
    }

    private void onSourceChanged() {
        demoCombo.setEnabled(isDemoSource());
        discardSimulation();
        loadCurrentSource();
    }

    private void loadCurrentSource() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::loadCurrentSource);
            return;
        }
        simulatedResult.set(null);
        repairModel.clear();
        if (isDemoSource()) {
            DemoItem demo = (DemoItem) demoCombo.getSelectedItem();
            if (demo == null) {
                showEmpty("Select a demonstration scenario.");
                return;
            }
            demonstrationMode.set(true);
            bannerLabel.setText(ConflictDemoScenarios.BANNER);
            sourceResult.set(demo.scenario().result());
            sourceProblem.set(demo.scenario().problem());
            publishDiagnoses(demo.scenario().result(), demo.scenario().description());
            updateRepairActionEnablement();
            return;
        }
        demonstrationMode.set(false);
        bannerLabel.setText("Live selected preview — not a historical reconstruction.");
        SchedulingResult live = liveResultSupplier.get();
        SchedulingProblem problem = liveProblemSupplier.get();
        sourceResult.set(live);
        sourceProblem.set(problem);
        if (live == null) {
            showEmpty("""
                    No live solver result is available yet.

                    Generate or compare algorithms in Timetables, explicitly select Greedy or Backtracking \
                    when comparing, then return here. Or switch Source to a demonstration scenario.
                    """);
            return;
        }
        publishDiagnoses(live, null);
        updateRepairActionEnablement();
    }

    private void publishDiagnoses(SchedulingResult result, String extra) {
        conflictModel.clear();
        List<ConflictDiagnosis> diagnoses = ConflictDiagnoser.diagnose(result);
        for (ConflictDiagnosis d : diagnoses) {
            conflictModel.addElement(d);
        }
        StringBuilder summary = new StringBuilder();
        summary.append("Outcome: ").append(result.outcome())
                .append(" · Hard: ").append(result.violations().size())
                .append(" · Unscheduled: ").append(result.unscheduled().size());
        if (result.qualityScore() != null) {
            summary.append(" · Quality: ").append(result.qualityScore().displayText());
        }
        if (Boolean.TRUE.equals(demonstrationMode.get())) {
            summary.append(" · DEMO");
        }
        summaryLabel.setText(summary.toString());

        StringBuilder detail = new StringBuilder();
        if (!Boolean.TRUE.equals(demonstrationMode.get())) {
            detail.append("Source: live selected preview (not a historical saved draft)\n");
        }
        detail.append("Outcome: ").append(result.outcome()).append('\n');
        detail.append("Hard violations: ").append(result.violations().size()).append('\n');
        detail.append("Unscheduled sessions: ").append(result.unscheduled().size()).append('\n');
        if (result.isCompleteAndValid()) {
            detail.append("Complete schedule with zero hard violations.\n");
            detail.append("All required sessions are scheduled and the selected preview validates cleanly.\n");
            detail.append("\nNo conflict list or repair recommendations are needed for this source.\n");
        }
        if (extra != null) {
            detail.append('\n').append(extra).append('\n');
        }
        if (diagnoses.isEmpty()) {
            if (!result.isCompleteAndValid()) {
                detail.append("\nNo structured hard conflicts were diagnosed for this source.\n");
            }
            detailArea.setText(detail.toString());
            listsRow.setVisible(false);
        } else {
            listsRow.setVisible(true);
            detailArea.setText(detail.toString());
            conflictList.setSelectedIndex(0);
            showConflictDetail(conflictList.getSelectedValue());
        }
        AdaptiveListSupport.refreshViewport(conflictList, conflictScroll, 8);
        AdaptiveListSupport.refreshViewport(repairList, repairScroll, 8);
        detailArea.setCaretPosition(0);
        AdaptiveTextSupport.refresh(detailArea, detailScroll);
        revalidate();
    }

    private void showEmpty(String message) {
        conflictModel.clear();
        repairModel.clear();
        listsRow.setVisible(false);
        summaryLabel.setText(" ");
        detailArea.setText(message);
        AdaptiveListSupport.refreshViewport(conflictList, conflictScroll, 8);
        AdaptiveListSupport.refreshViewport(repairList, repairScroll, 8);
        AdaptiveTextSupport.refresh(detailArea, detailScroll);
        revalidate();
    }

    private void showConflictDetail(ConflictDiagnosis d) {
        if (d == null) {
            return;
        }
        boolean repairFound = !repairModel.isEmpty();
        String text = DiagnosisPresentation.detailText(
                d, sourceProblem.get(), sourceResult.get(), repairFound);
        SchedulingResult sim = simulatedResult.get();
        if (sim != null) {
            text += "\n--- Simulation active (in-memory) ---\n"
                    + "Simulated hard violations: " + sim.violations().size() + "\n"
                    + "Simulated unscheduled: " + sim.unscheduled().size() + "\n";
            if (sim.qualityScore() != null) {
                text += "Simulated quality: " + sim.qualityScore().displayText() + "\n";
            }
        }
        detailArea.setText(text);
        detailArea.setCaretPosition(0);
        AdaptiveTextSupport.refresh(detailArea, detailScroll);
    }

    private void showRepairDetail(RepairRecommendation r) {
        if (r == null) {
            return;
        }
        detailArea.setText(RepairPresentation.detailText(r, sourceProblem.get()));
        detailArea.setCaretPosition(0);
        AdaptiveTextSupport.refresh(detailArea, detailScroll);
    }

    private void findRepairs() {
        SchedulingResult source = sourceResult.get();
        SchedulingProblem problem = sourceProblem.get();
        if (source == null || problem == null) {
            detailArea.setText("Cannot search repairs — source result or scheduling problem is missing.\n"
                    + "Live mode needs a generated preview with retained problem input.");
            AdaptiveTextSupport.refresh(detailArea, detailScroll);
            return;
        }
        ConflictDiagnosis focus = conflictList.getSelectedValue();
        CancellationToken token = new CancellationToken();
        findRepairsButton.setEnabled(false);
        if (sessionManager == null) {
            try {
                publishRepairs(RankedRepairEngine.recommend(
                        problem,
                        source,
                        focus,
                        SchedulingConfiguration.defaults(),
                        new RepairSearchBudget(12, 40, 5_000L, token)));
            } finally {
                findRepairsButton.setEnabled(true);
            }
            return;
        }
        AsyncUi.run(
                sessionManager,
                busy,
                () -> RankedRepairEngine.recommend(
                        problem,
                        source,
                        focus,
                        SchedulingConfiguration.defaults(),
                        new RepairSearchBudget(12, 40, 5_000L, token)),
                this::publishRepairs,
                err -> {
                    detailArea.setText("Repair search failed: " + err);
                    AdaptiveTextSupport.refresh(detailArea, detailScroll);
                },
                () -> findRepairsButton.setEnabled(true));
    }

    private void publishRepairs(List<RepairRecommendation> recs) {
        repairModel.clear();
        listsRow.setVisible(true);
        if (recs == null || recs.isEmpty()) {
            detailArea.setText("""
                    No feasible repair found within the search budget.

                    This is an honest bounded-search result for the selected focus — not a claim of \
                    global infeasibility. Try another conflict focus, a larger budget, or the \
                    repairable room-clash demonstration scenario.
                    """);
            AdaptiveListSupport.refreshViewport(repairList, repairScroll, 8);
            AdaptiveTextSupport.refresh(detailArea, detailScroll);
            updateRepairActionEnablement();
            return;
        }
        for (RepairRecommendation r : recs) {
            repairModel.addElement(r);
        }
        AdaptiveListSupport.refreshViewport(repairList, repairScroll, 8);
        repairList.setSelectedIndex(0);
        showRepairDetail(repairList.getSelectedValue());
        updateRepairActionEnablement();
    }

    private void updateRepairActionEnablement() {
        boolean hasSource = sourceResult.get() != null && sourceProblem.get() != null;
        boolean hasConflict = conflictList.getSelectedValue() != null
                || (sourceResult.get() != null && !sourceResult.get().violations().isEmpty())
                || (sourceResult.get() != null && !sourceResult.get().unscheduled().isEmpty());
        findRepairsButton.setEnabled(hasSource && (hasConflict || conflictModel.getSize() > 0));
        simulateButton.setEnabled(repairList.getSelectedValue() != null);
        discardButton.setEnabled(simulatedResult.get() != null || repairList.getSelectedValue() != null);
    }

    private void simulateSelected() {
        RepairRecommendation r = repairList.getSelectedValue();
        if (r == null) {
            detailArea.setText("Select a ranked repair to simulate.");
            AdaptiveTextSupport.refresh(detailArea, detailScroll);
            return;
        }
        SchedulingResult candidate = r.candidateResult();
        simulatedResult.set(candidate);
        StringBuilder sb = new StringBuilder();
        sb.append("WHAT-IF SIMULATION (in-memory only — original schedule unchanged)\n");
        if (Boolean.TRUE.equals(demonstrationMode.get())) {
            sb.append(ConflictDemoScenarios.BANNER).append('\n');
        }
        sb.append("Repair: ").append(r.repairType()).append(" on ").append(r.affectedSessionKey()).append('\n');
        SchedulingResult before = sourceResult.get();
        sb.append("Before hard/unscheduled: ")
                .append(before == null ? "?" : before.violations().size()).append('/')
                .append(before == null ? "?" : before.unscheduled().size()).append('\n');
        sb.append("After hard/unscheduled: ")
                .append(candidate.violations().size()).append('/')
                .append(candidate.unscheduled().size()).append('\n');
        sb.append("Quality ").append(RepairPresentation.qualityText(r.qualityBefore()))
                .append(" → ").append(RepairPresentation.qualityText(r.qualityAfter()))
                .append(" (Δ ").append(RepairPresentation.qualityDeltaText(r.qualityBefore(), r.qualityAfter()))
                .append(")\n");
        if (!candidate.isCompleteAndValid()) {
            sb.append("\nRemaining issues — do not label this fully valid.\n");
        } else {
            sb.append("\nSimulated result independently validates as complete with zero hard violations.\n");
        }
        detailArea.setText(sb.toString());
        AdaptiveTextSupport.refresh(detailArea, detailScroll);
    }

    private void discardSimulation() {
        simulatedResult.set(null);
        if (sourceResult.get() != null) {
            ConflictDiagnosis d = conflictList.getSelectedValue();
            if (d != null) {
                showConflictDetail(d);
            }
        }
        updateRepairActionEnablement();
    }

    boolean simulateEnabledForTest() {
        return simulateButton.isEnabled();
    }

    boolean findRepairsEnabledForTest() {
        return findRepairsButton.isEnabled();
    }

    void findRepairsForTest() {
        findRepairs();
    }

    void selectFirstConflictForTest() {
        if (conflictModel.getSize() > 0) {
            conflictList.setSelectedIndex(0);
        }
    }

    int repairCountForTest() {
        return repairModel.getSize();
    }

    public void refresh() {
        loadCurrentSource();
    }

    String areaTextForTest() {
        return detailArea.getText();
    }

    JScrollPane textScrollForTest() {
        return detailScroll;
    }

    JScrollPane conflictScrollForTest() {
        return conflictScroll;
    }

    JScrollPane repairScrollForTest() {
        return repairScroll;
    }

    boolean listsVisibleForTest() {
        return listsRow.isVisible();
    }

    private record SourceItem(String id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record DemoItem(ConflictDemoScenarios.DemoScenario scenario) {
        @Override
        public String toString() {
            return scenario.title();
        }
    }
}
