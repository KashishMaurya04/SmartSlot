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

class ConflictAnalysisAdaptiveLayoutTest {

    @BeforeAll
    static void setupLaf() {
        FlatLightLaf.setup();
        UiTheme.applyFlatLafDefaults();
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void completeValidSchedule_hidesEmptyConflictLists() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicReference<SchedulingResult> selected = new AtomicReference<>();
        AtomicReference<Boolean> listsVisible = new AtomicReference<>();
        AtomicReference<String> text = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            ConflictAnalysisPanel panel = new ConflictAnalysisPanel(selected::get);
            selected.set(completeResult());
            panel.refresh();
            listsVisible.set(panel.listsVisibleForTest());
            text.set(panel.areaTextForTest());
        });

        assertFalse(listsVisible.get(), "empty conflict/repair lists should hide for complete valid schedule");
        assertTrue(text.get().contains("Complete schedule with zero hard violations"));
        assertTrue(text.get().toLowerCase().contains("no conflict"));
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
