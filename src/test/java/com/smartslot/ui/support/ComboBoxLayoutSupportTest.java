package com.smartslot.ui.support;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;

import javax.swing.JComboBox;
import java.awt.GraphicsEnvironment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class ComboBoxLayoutSupportTest {

    @BeforeAll
    static void assumeGui() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void longItems_doNotExpandPreferredWidthBeyondConstraint() {
        JComboBox<String> combo = new JComboBox<>();
        combo.addItem("A".repeat(120) + " — Extremely Long Academic Term Name (ACTIVE)");
        ComboBoxLayoutSupport.constrainWidth(combo, 240);
        assertEquals(240, combo.getPreferredSize().width);
        assertTrue(combo.getMinimumSize().width <= 240);
        assertTrue(combo.getMaximumSize().width >= 240);
    }
}
