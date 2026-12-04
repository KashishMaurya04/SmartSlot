package com.smartslot.ui.management;

import com.formdev.flatlaf.FlatLightLaf;
import com.smartslot.ui.theme.UiTheme;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class ManagementPagePanelLayoutTest {

    @BeforeAll
    static void setupLaf() {
        FlatLightLaf.setup();
        UiTheme.applyFlatLafDefaults();
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void tableHeight_tracksVisibleRows_andActionsStayBelow() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicInteger h0 = new AtomicInteger();
        AtomicInteger h1 = new AtomicInteger();
        AtomicInteger h8 = new AtomicInteger();
        AtomicInteger h15 = new AtomicInteger();
        AtomicInteger hLarge = new AtomicInteger();
        AtomicInteger hFiltered = new AtomicInteger();
        AtomicReference<Boolean> actionsBelow = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            try {
                ManagementPagePanel page = new ManagementPagePanel(
                        "Rooms", "Test", "No rooms");
                Model model = new Model();
                JTable table = new JTable(model);
                page.bindTable(table, model);

                JScrollPane scroll = page.tableScrollForTest();
                JPanel actionBar = page.actionBarForTest();
                assertFalse(table.getFillsViewportHeight());

                setRows(model, 0);
                page.showTable(table::getRowCount);
                h0.set(scroll.getPreferredSize().height);

                setRows(model, 1);
                page.showTable(table::getRowCount);
                h1.set(scroll.getPreferredSize().height);

                setRows(model, 8);
                page.showTable(table::getRowCount);
                h8.set(scroll.getPreferredSize().height);

                setRows(model, 15);
                page.showTable(table::getRowCount);
                h15.set(scroll.getPreferredSize().height);

                setRows(model, 60);
                page.showTable(table::getRowCount);
                hLarge.set(scroll.getPreferredSize().height);

                assertTrue(actionBar.getY() >= scroll.getY(), "action bar below or at table y-origin in card");
                actionsBelow.set(Boolean.TRUE);

                page.getSearchField().setText("Room-0");
                page.applyFilter();
                hFiltered.set(scroll.getPreferredSize().height);
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }

        assertTrue(h1.get() > h0.get());
        assertTrue(h8.get() > h1.get());
        assertTrue(h15.get() > h8.get());
        assertTrue(hLarge.get() <= h15.get() + 40, "large sets should cap near max visible rows");
        assertTrue(hFiltered.get() < h8.get(), "search filter should shrink viewport");
        assertTrue(Boolean.TRUE.equals(actionsBelow.get()));
    }

    private static void setRows(Model model, int count) {
        List<String> rows = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            rows.add("Room-" + i);
        }
        model.setRows(rows);
    }

    private static final class Model extends AbstractTableModel {
        private final List<String> rows = new ArrayList<>();

        void setRows(List<String> next) {
            rows.clear();
            rows.addAll(next);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return 2;
        }

        @Override
        public String getColumnName(int column) {
            return column == 0 ? "Code" : "Type";
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            return columnIndex == 0 ? rows.get(rowIndex) : "CLASSROOM";
        }
    }
}
