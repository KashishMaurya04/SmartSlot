package com.smartslot.ui.support;

import com.formdev.flatlaf.FlatLightLaf;
import com.smartslot.ui.theme.UiTheme;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;

import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class AdaptiveTableSupportTest {

    @BeforeAll
    static void setupLaf() {
        FlatLightLaf.setup();
        UiTheme.applyFlatLafDefaults();
    }

    @Test
    void preferredHeight_scalesWithVisibleRowsAndCaps() {
        JTable table = new JTable(new DefaultTableModel(0, 2));
        table.setRowHeight(28);
        int header = AdaptiveTableSupport.preferredViewportHeight(table, 0, 14);
        int one = AdaptiveTableSupport.preferredViewportHeight(table, 1, 14);
        int eight = AdaptiveTableSupport.preferredViewportHeight(table, 8, 14);
        int fifteen = AdaptiveTableSupport.preferredViewportHeight(table, 15, 14);
        int large = AdaptiveTableSupport.preferredViewportHeight(table, 200, 14);

        assertTrue(header < one);
        assertTrue(one < eight);
        assertEquals(AdaptiveTableSupport.preferredViewportHeight(table, 14, 14), fifteen);
        assertEquals(fifteen, large);
        assertTrue(eight > one * 2);
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void apply_updatesPreferredSizeWhenRowsChange() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicInteger heightZero = new AtomicInteger();
        AtomicInteger heightOne = new AtomicInteger();
        AtomicInteger heightEight = new AtomicInteger();
        AtomicInteger heightFiltered = new AtomicInteger();
        AtomicReference<Throwable> failure = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            try {
                DefaultTableModel model = new DefaultTableModel(new Object[] {"A", "B"}, 0);
                JTable table = new JTable(model);
                table.setRowHeight(28);
                JScrollPane scroll = new JScrollPane(table);
                AdaptiveTableSupport.apply(table, scroll, 14, () -> 14);

                JFrame frame = new JFrame();
                frame.add(scroll);
                frame.pack();

                AdaptiveTableSupport.refreshViewport(table, scroll, 14);
                heightZero.set(scroll.getPreferredSize().height);

                for (int i = 0; i < 1; i++) {
                    model.addRow(new Object[] {"r" + i, "x"});
                }
                AdaptiveTableSupport.refreshViewport(table, scroll, 14);
                heightOne.set(scroll.getPreferredSize().height);

                for (int i = 1; i < 8; i++) {
                    model.addRow(new Object[] {"r" + i, "x"});
                }
                AdaptiveTableSupport.refreshViewport(table, scroll, 14);
                heightEight.set(scroll.getPreferredSize().height);

                table.setRowSorter(new javax.swing.table.TableRowSorter<>(model));
                ((javax.swing.table.TableRowSorter<?>) table.getRowSorter())
                        .setRowFilter(javax.swing.RowFilter.regexFilter("r0"));
                AdaptiveTableSupport.refreshViewport(table, scroll, 14);
                heightFiltered.set(scroll.getPreferredSize().height);

                frame.dispose();
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }

        assertTrue(heightZero.get() > 0);
        assertTrue(heightOne.get() > heightZero.get(), "one-row taller than empty");
        assertTrue(heightEight.get() > heightOne.get(), "eight-row taller than one");
        assertTrue(heightFiltered.get() < heightEight.get(), "filter reduces height");
        assertTrue(Math.abs(heightFiltered.get() - heightOne.get()) < 8,
                "filtered single row matches one-row height");
    }

    @Test
    void preferredScrollableViewportSize_respectsMaxRows() {
        DefaultTableModel model = new DefaultTableModel(20, 1);
        JTable table = new JTable(model);
        table.setRowHeight(20);
        Dimension d = AdaptiveTableSupport.preferredScrollableViewportSize(table, 10);
        int expected = AdaptiveTableSupport.preferredViewportHeight(table, 20, 10);
        assertEquals(expected, d.height);
    }
}
