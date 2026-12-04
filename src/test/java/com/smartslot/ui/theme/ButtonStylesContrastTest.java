package com.smartslot.ui.theme;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.smartslot.ui.components.PrimaryButton;
import com.smartslot.ui.components.SecondaryButton;
import com.smartslot.ui.components.SidebarItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class ButtonStylesContrastTest {

    private final List<String> severeDetails = new ArrayList<>();
    private Handler captureHandler;
    private Logger flatLafLogger;

    @BeforeAll
    static void setupLaf() {
        FlatLightLaf.setup();
        UiTheme.applyFlatLafDefaults();
    }

    @BeforeEach
    void installLogCapture() {
        severeDetails.clear();
        // FlatLaf routes UnknownStyleException through LoggingFacadeImpl → Logger(FlatLaf.class).
        flatLafLogger = Logger.getLogger(FlatLaf.class.getName());
        captureHandler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (record.getLevel().intValue() < Level.SEVERE.intValue()) {
                    return;
                }
                StringBuilder sb = new StringBuilder();
                if (record.getMessage() != null) {
                    sb.append(record.getMessage());
                }
                if (record.getThrown() != null) {
                    if (!sb.isEmpty()) {
                        sb.append(" | ");
                    }
                    sb.append(record.getThrown());
                }
                severeDetails.add(sb.toString());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        flatLafLogger.addHandler(captureHandler);
        flatLafLogger.setLevel(Level.ALL);
    }

    @AfterEach
    void removeLogCapture() {
        if (flatLafLogger != null && captureHandler != null) {
            flatLafLogger.removeHandler(captureHandler);
        }
    }

    @Test
    void styleStrings_omitUnsupportedBorderAndFocusKeys() {
        assertFalse(ButtonStyles.containsUnsupportedBorderOrFocusStyles(ButtonStyles.primaryStyle()));
        assertFalse(ButtonStyles.containsUnsupportedBorderOrFocusStyles(ButtonStyles.secondaryStyle()));
        assertFalse(ButtonStyles.containsUnsupportedBorderOrFocusStyles(ButtonStyles.sidebarIdleStyle()));
        assertFalse(ButtonStyles.containsUnsupportedBorderOrFocusStyles(ButtonStyles.sidebarSelectedStyle()));
    }

    @Test
    void primaryStyle_coversHoverFocusPressedAndDisabled() {
        String style = ButtonStyles.primaryStyle();
        assertTrue(style.contains("background: #2563EB"));
        assertTrue(style.contains("hoverBackground: #1D4ED8"));
        assertTrue(style.contains("pressedBackground: #1E40AF"));
        assertTrue(style.contains("focusedBackground: #2563EB"));
        assertTrue(style.contains("foreground: #FFFFFF"));
        assertTrue(style.contains("disabledBackground: #E2E8F0"));
        assertTrue(style.contains("disabledText: #64748B"));
        assertFalse(style.contains("focusedBackground: #FFFFFF"));
        assertFalse(style.toLowerCase().contains("bordercolor"));
        assertFalse(style.toLowerCase().contains("focuswidth"));
    }

    @Test
    void sidebarSelectedStyle_keepsWhiteForegroundOnDarkHover() {
        String selected = ButtonStyles.sidebarSelectedStyle();
        assertTrue(selected.contains("background: #1E3A5F"));
        assertTrue(selected.contains("hoverBackground: #294B73"));
        assertTrue(selected.contains("hoverForeground: #FFFFFF"));
        assertTrue(selected.contains("foreground: #FFFFFF"));
        assertFalse(selected.toLowerCase().contains("hoverbackground: #f"));
        assertFalse(selected.contains("focusedBackground: #FFFFFF"));
    }

    @Test
    void dialogDefaults_remainReadableForYesOk() {
        assertEquals(UiTheme.PRIMARY_BLUE, UIManager.getColor("Button.default.background"));
        assertEquals(Color.WHITE, UIManager.getColor("Button.default.foreground"));
        assertEquals(UiTheme.PRIMARY_BLUE, UIManager.getColor("Button.default.focusedBackground"));
        assertEquals(UiTheme.PRESSED_BLUE, UIManager.getColor("Button.default.pressedBackground"));
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void realFlatLafButtons_applyStylesWithoutUnknownStyleExceptions() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                PrimaryButton primary = new PrimaryButton("Generate Timetable");
                SecondaryButton secondary = new SecondaryButton("Refresh");
                SidebarItem nav = new SidebarItem("Timetables", "timetables", e -> {
                });

                primary.updateUI();
                secondary.updateUI();
                nav.updateUI();
                nav.setSelected(true);
                nav.updateUI();
                assertTrue(nav.isItemSelected());
                assertEquals(ButtonStyles.sidebarSelectedStyle(),
                        nav.getClientProperty(FlatClientProperties.STYLE));
                nav.setSelected(false);
                nav.updateUI();

                assertEquals(ButtonStyles.primaryStyle(), primary.getClientProperty(FlatClientProperties.STYLE));
                assertEquals(ButtonStyles.secondaryStyle(), secondary.getClientProperty(FlatClientProperties.STYLE));
                assertEquals(ButtonStyles.sidebarIdleStyle(), nav.getClientProperty(FlatClientProperties.STYLE));
                assertNoUnknownStyleSevereLogs();
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
        assertNoUnknownStyleSevereLogs();
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void unsupportedBorderColorStyle_isDetectedByCapture() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        // Mute default console handlers so intentional UnknownStyleException does not pollute verify logs.
        Handler[] priorHandlers = flatLafLogger.getHandlers();
        Level priorLevel = flatLafLogger.getLevel();
        boolean priorUseParent = flatLafLogger.getUseParentHandlers();
        flatLafLogger.setUseParentHandlers(false);
        for (Handler handler : priorHandlers) {
            if (handler != captureHandler) {
                flatLafLogger.removeHandler(handler);
            }
        }

        AtomicReference<Throwable> failure = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    JButton probe = new JButton("probe");
                    probe.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                    probe.putClientProperty(
                            FlatClientProperties.STYLE,
                            "background: #2563EB; borderColor: #2563EB;");
                    probe.updateUI();
                } catch (Throwable ex) {
                    failure.set(ex);
                }
            });
        } finally {
            flatLafLogger.setUseParentHandlers(priorUseParent);
            flatLafLogger.setLevel(priorLevel);
            for (Handler handler : priorHandlers) {
                if (handler != captureHandler) {
                    flatLafLogger.addHandler(handler);
                }
            }
        }
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
        assertTrue(
                severeDetails.stream().anyMatch(m -> m.toLowerCase().contains("unknown style")
                        && m.toLowerCase().contains("bordercolor")),
                "Expected FlatLaf to report unknown style 'borderColor'; got=" + severeDetails);
    }

    private void assertNoUnknownStyleSevereLogs() {
        List<String> unknown = severeDetails.stream()
                .filter(m -> m.toLowerCase().contains("unknown style"))
                .toList();
        assertTrue(unknown.isEmpty(), "Unexpected FlatLaf UnknownStyleException logs: " + unknown);
    }
}
