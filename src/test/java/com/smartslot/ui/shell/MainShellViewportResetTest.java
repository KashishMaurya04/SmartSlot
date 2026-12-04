package com.smartslot.ui.shell;

import com.formdev.flatlaf.FlatLightLaf;
import com.smartslot.ui.theme.UiTheme;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class MainShellViewportResetTest {

    @BeforeAll
    static void setupLaf() {
        FlatLightLaf.setup();
        UiTheme.applyFlatLafDefaults();
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void showModule_resetsPrimaryWorkspaceScrollAndNotifiesAwareModules() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicReference<Throwable> failure = new AtomicReference<>();
        AtomicBoolean shown = new AtomicBoolean(false);
        SwingUtilities.invokeAndWait(() -> {
            try {
                ModuleViewportAwareProbe probe = new ModuleViewportAwareProbe(shown);
                MainShellFrame shell = new MainShellFrame(
                        "Tester",
                        () -> {
                        },
                        () -> {
                        },
                        JPanel::new,
                        java.util.Map.of(MainShellFrame.MODULE_TIMETABLES, probe),
                        null);
                shell.pack();
                int resetsBefore = shell.workspaceScrollResetCountForTest();

                shell.showModuleForTest(MainShellFrame.MODULE_TIMETABLES);
                assertEquals(resetsBefore + 1, shell.workspaceScrollResetCountForTest(),
                        "module entry must reset the primary workspace scroll");
                assertEquals(0, shell.workspaceScrollValueForTest());
                assertTrue(shown.get(), "ModuleViewportAware.onModuleShown must run");
                shell.dispose();
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }

    private static final class ModuleViewportAwareProbe extends JPanel implements ModuleViewportAware {
        private final AtomicBoolean shown;

        private ModuleViewportAwareProbe(AtomicBoolean shown) {
            this.shown = shown;
        }

        @Override
        public void onModuleShown() {
            shown.set(true);
        }
    }
}
