package com.smartslot.ui.scheduling;

import com.formdev.flatlaf.FlatLightLaf;
import com.smartslot.scheduler.model.QualityScore;
import com.smartslot.scheduler.model.QualityScoreBreakdown;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.model.SolverMetrics;
import com.smartslot.scheduler.model.SolverOutcome;
import com.smartslot.ui.theme.UiTheme;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class ConflictAnalysisPanelSyncTest {

    @BeforeAll
    static void setupLaf() {
        FlatLightLaf.setup();
        UiTheme.applyFlatLafDefaults();
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void refresh_loadsSelectedPreviewAndDistinguishesCompleteSchedule() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicReference<SchedulingResult> selected = new AtomicReference<>();
        AtomicReference<String> text = new AtomicReference<>();
        AtomicReference<Integer> completeHeight = new AtomicReference<>();
        AtomicReference<Integer> emptyHeight = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            ConflictAnalysisPanel panel = new ConflictAnalysisPanel(selected::get);
            assertTrue(panel.areaTextForTest().contains("No live solver result"));
            emptyHeight.set(panel.textScrollForTest().getPreferredSize().height);

            selected.set(completeResult());
            panel.refresh();
            text.set(panel.areaTextForTest());
            completeHeight.set(panel.textScrollForTest().getPreferredSize().height);
        });

        String body = text.get();
        assertTrue(body.contains("live selected preview"));
        assertTrue(body.contains("Complete schedule with zero hard violations"));
        assertFalse(body.contains("No live solver result is available yet."));
        assertTrue(body.contains("not a historical saved draft"));
        assertTrue(completeHeight.get() > 0);
        assertTrue(completeHeight.get() < 420,
                "complete valid schedule should stay compact; height=" + completeHeight.get());
        assertTrue(emptyHeight.get() > 0);
    }

    private static SchedulingResult completeResult() {
        QualityScoreBreakdown breakdown = new QualityScoreBreakdown(10, 10, 10, 10, 10, 10);
        SolverMetrics metrics = new SolverMetrics(
                "GREEDY", 58, 58, 63, 63, 0, 0, 74.7, 57L, 1L, 0L, 0L, false, false);
        return new SchedulingResult(
                SolverOutcome.COMPLETE,
                List.of(),
                List.of(),
                List.of(),
                QualityScore.finale(74.7, breakdown),
                metrics,
                List.of());
    }
}
