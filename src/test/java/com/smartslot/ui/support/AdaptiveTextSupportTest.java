package com.smartslot.ui.support;

import com.formdev.flatlaf.FlatLightLaf;
import com.smartslot.ui.theme.UiTheme;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;

import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GraphicsEnvironment;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class AdaptiveTextSupportTest {

    @BeforeAll
    static void setupLaf() {
        FlatLightLaf.setup();
        UiTheme.applyFlatLafDefaults();
    }

    @Test
    void countWrappedLines_growsWithContent() {
        Font font = UiTheme.font(12, Font.PLAIN);
        // FontMetrics requires a component in some environments; use a throwaway area.
        JTextArea probe = new JTextArea();
        probe.setFont(font);
        FontMetrics fm = probe.getFontMetrics(font);
        int shortLines = AdaptiveTextSupport.countWrappedLines("Outcome: COMPLETE", fm, 400);
        int longLines = AdaptiveTextSupport.countWrappedLines(
                "line1\nline2\nline3\nline4\nline5\nline6\nline7\nline8", fm, 400);
        assertTrue(shortLines >= 1);
        assertTrue(longLines > shortLines);
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void refresh_shortTextIsCompact_longTextTaller() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicInteger shortH = new AtomicInteger();
        AtomicInteger longH = new AtomicInteger();
        AtomicReference<Throwable> failure = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            try {
                JTextArea area = new JTextArea();
                area.setFont(UiTheme.font(12, Font.PLAIN));
                area.setLineWrap(true);
                area.setWrapStyleWord(true);
                JScrollPane scroll = new JScrollPane(area);
                scroll.setSize(480, 200);
                AdaptiveTextSupport.install(area, scroll);

                area.setText("Complete schedule with zero hard violations.\nQuality: 74.7");
                AdaptiveTextSupport.refresh(area, scroll);
                shortH.set(scroll.getPreferredSize().height);

                StringBuilder longText = new StringBuilder();
                for (int i = 0; i < 40; i++) {
                    longText.append("Conflict explanation line ").append(i)
                            .append(" with enough wrapping content to force height growth.\n");
                }
                area.setText(longText.toString());
                AdaptiveTextSupport.refresh(area, scroll);
                longH.set(scroll.getPreferredSize().height);
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
        assertTrue(shortH.get() >= 72);
        assertTrue(longH.get() > shortH.get() + 40, "long content must grow preferred height");
    }
}
