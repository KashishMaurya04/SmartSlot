package com.smartslot.ui.support;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.GraphicsEnvironment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class NestedScrollSupportTest {

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void configurePrimary_setsSensibleIncrements() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");
        JScrollPane scroll = new JScrollPane(new JPanel());
        NestedScrollSupport.configurePrimary(scroll);
        assertEquals(24, scroll.getVerticalScrollBar().getUnitIncrement());
        assertEquals(96, scroll.getVerticalScrollBar().getBlockIncrement());
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void installBoundaryPassthrough_setsNestedIncrements() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");
        JScrollPane nested = new JScrollPane(new JPanel());
        NestedScrollSupport.installBoundaryPassthrough(nested);
        assertEquals(16, nested.getVerticalScrollBar().getUnitIncrement());
        assertEquals(64, nested.getVerticalScrollBar().getBlockIncrement());
    }
}
