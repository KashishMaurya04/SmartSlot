package com.smartslot.ui.scheduling;

import com.smartslot.scheduler.model.ConflictExplanation;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.ui.components.SecondaryButton;
import com.smartslot.ui.components.SectionHeader;
import com.smartslot.ui.support.AdaptiveTextSupport;
import com.smartslot.ui.support.NestedScrollSupport;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * Displays structured conflict explanations from the currently selected live scheduling preview.
 * Content-adaptive text height — short complete schedules stay compact; long explanations scroll.
 */
public final class ConflictAnalysisPanel extends JPanel {

    private final Supplier<SchedulingResult> resultSupplier;
    private final JTextArea area = new JTextArea();
    private final JScrollPane textScroll;
    private final AtomicReference<SchedulingResult> displayed = new AtomicReference<>();

    public ConflictAnalysisPanel(Supplier<SchedulingResult> resultSupplier) {
        super(new BorderLayout(0, 8));
        this.resultSupplier = Objects.requireNonNullElse(resultSupplier, () -> null);
        setOpaque(false);
        setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));

        JPanel north = new JPanel(new BorderLayout());
        north.setOpaque(false);
        north.setAlignmentX(Component.LEFT_ALIGNMENT);
        north.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        north.add(new SectionHeader(
                        "Conflict analysis",
                        "Live preview only — reflects the currently selected Greedy or Backtracking result. "
                                + "Historical saved drafts are not reconstructed here."),
                BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        SecondaryButton refreshButton = new SecondaryButton("Refresh from last run");
        refreshButton.addActionListener(e -> refresh());
        actions.add(refreshButton);
        north.add(actions, BorderLayout.EAST);
        stack.add(north);
        stack.add(Box.createVerticalStrut(8));

        area.setEditable(false);
        area.setFont(UiTheme.font(12, Font.PLAIN));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(UiTheme.CARD_BG);
        area.setBorder(new EmptyBorder(8, 10, 8, 10));

        textScroll = new JScrollPane(area);
        textScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        textScroll.getViewport().setBackground(UiTheme.CARD_BG);
        NestedScrollSupport.installBoundaryPassthrough(textScroll);
        AdaptiveTextSupport.install(area, textScroll);
        textScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        textScroll.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        stack.add(textScroll);

        add(stack, BorderLayout.NORTH);

        addAncestorListener(new AncestorListener() {
            @Override
            public void ancestorAdded(AncestorEvent event) {
                if (isShowing()) {
                    SwingUtilities.invokeLater(() -> {
                        refresh();
                        AdaptiveTextSupport.refresh(area, textScroll);
                    });
                }
            }

            @Override
            public void ancestorRemoved(AncestorEvent event) {
                // no-op
            }

            @Override
            public void ancestorMoved(AncestorEvent event) {
                // no-op
            }
        });
        refresh();
    }

    public void refresh() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::refresh);
            return;
        }
        SchedulingResult result = resultSupplier.get();
        displayed.set(result);
        if (result == null) {
            area.setText("""
                    No live solver result is available yet.

                    Generate or compare algorithms in Timetables, explicitly select Greedy or Backtracking \
                    when comparing, then return here. Manual refresh remains available as a fallback.

                    Conflict analysis shows the selected live preview only. It does not reconstruct \
                    historical saved-timetable solver metrics.
                    """);
            AdaptiveTextSupport.refresh(area, textScroll);
            revalidate();
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Source: live selected preview (not a historical saved draft)\n");
        sb.append("Outcome: ").append(result.outcome()).append('\n');
        sb.append("Hard violations: ").append(result.violations().size()).append('\n');
        sb.append("Unscheduled sessions: ").append(result.unscheduled().size()).append('\n');
        sb.append("Required periods: ").append(result.metrics().requiredPeriods())
                .append(" · Scheduled: ").append(result.metrics().scheduledPeriods()).append('\n');
        if (result.qualityScore() != null) {
            sb.append("Quality: ").append(result.qualityScore().displayText()).append('\n');
            if (result.qualityScore().breakdown() != null) {
                var b = result.qualityScore().breakdown();
                sb.append(String.format(
                        "Quality breakdown — student gaps %.1f · faculty gaps %.1f · subject spread %.1f · daily %.1f · rooms %.1f · flexible load %.1f%n",
                        b.studentGaps(), b.facultyGaps(), b.subjectSpread(),
                        b.dailyBalance(), b.roomUtilization(), b.flexibleFacultyBalance()));
            }
        }
        sb.append("Search rollbacks (state undos): ").append(result.metrics().backtracks()).append("\n\n");

        if (result.isCompleteAndValid()) {
            sb.append("Complete schedule with zero hard violations.\n");
            sb.append("All required sessions are scheduled and the selected preview validates cleanly.\n");
        } else if (!result.violations().isEmpty()) {
            sb.append("Unsuccessful / invalid assignments detected — do not treat this as a complete timetable.\n");
        } else if (result.metrics().unscheduledSessions() > 0) {
            sb.append("Partial schedule — existing assignments may be collision-free, but demand is incomplete.\n");
        } else {
            sb.append("Solver finished without a complete validated timetable.\n");
        }
        sb.append('\n');

        if (result.explanations().isEmpty()) {
            if (result.isCompleteAndValid()) {
                sb.append("No conflict explanations — none expected for a complete valid preview.\n");
            } else {
                sb.append("No detailed conflict explanations were produced for this run.\n");
            }
        }
        for (ConflictExplanation e : result.explanations()) {
            sb.append('[').append(e.severity()).append("] ")
                    .append(e.constraintId()).append(" — ").append(e.summary()).append('\n');
            sb.append(e.detail()).append('\n');
            for (String action : e.suggestedActions()) {
                sb.append("  • ").append(action).append('\n');
            }
            sb.append('\n');
        }

        // Stale-result protection: only publish if still the same reference the supplier returned.
        if (displayed.get() == result) {
            area.setText(sb.toString());
            area.setCaretPosition(0);
            AdaptiveTextSupport.refresh(area, textScroll);
            revalidate();
        }
    }

    String areaTextForTest() {
        return area.getText();
    }

    JScrollPane textScrollForTest() {
        return textScroll;
    }
}
