package com.smartslot.ui.scheduling;

import com.formdev.flatlaf.FlatLightLaf;
import com.smartslot.scheduler.repair.ConflictDemoScenarios;
import com.smartslot.ui.theme.UiTheme;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class ConflictRepairableScenarioEdtTest {

    @BeforeAll
    static void setupLaf() {
        FlatLightLaf.setup();
        UiTheme.applyFlatLafDefaults();
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void repairableRoomClash_findsRepair_andSimulateGatedUntilSelection() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                ConflictAnalysisPanel panel = new ConflictAnalysisPanel(() -> null);
                // Force demonstration source by selecting via refresh after setting demo combo is internal;
                // exercise repair engine path through public test seams after loading demo scenario textually.
                ConflictDemoScenarios.DemoScenario demo = ConflictDemoScenarios.byId("REPAIRABLE_ROOM_CLASH");
                assertTrue(demo != null && !demo.result().violations().isEmpty());

                // Build a panel that loads live null then inject diagnoses via findRepairs on demo problem:
                ConflictAnalysisPanel wired = new ConflictAnalysisPanel(
                        demo::result,
                        demo::problem,
                        null);
                wired.refresh();
                assertTrue(wired.findRepairsEnabledForTest() || wired.listsVisibleForTest()
                        || wired.areaTextForTest().contains("Hard"));
                assertFalse(wired.simulateEnabledForTest(), "Simulate disabled until a repair is selected");

                wired.selectFirstConflictForTest();
                wired.findRepairsForTest();
                assertTrue(wired.repairCountForTest() >= 1,
                        "REPAIRABLE_ROOM_CLASH must yield ≥1 ranked repair");
                assertTrue(wired.simulateEnabledForTest(), "Simulate enabled after repair selection");
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }
}
