package com.smartslot.ui.management;

import com.smartslot.ui.components.EmptyStatePanel;
import com.smartslot.ui.components.ErrorPanel;
import com.smartslot.ui.components.LoadingPanel;
import com.smartslot.ui.components.PrimaryButton;
import com.smartslot.ui.components.SecondaryButton;
import com.smartslot.ui.components.SectionHeader;
import com.smartslot.ui.support.AdaptiveTableSupport;
import com.smartslot.ui.support.NestedScrollSupport;
import com.smartslot.ui.support.VisibleCardPanel;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.Objects;
import java.util.function.IntSupplier;

/**
 * Shared management page chrome: content-adaptive table, actions immediately below the table,
 * top-aligned card so unused workspace background remains outside the content.
 */
public final class ManagementPagePanel extends JPanel {

    private final JTextField searchField = new JTextField(18);
    private final JPanel filterHost = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    private final JLabel countLabel = new JLabel("0 records");
    private final VisibleCardPanel body = new VisibleCardPanel();
    private final LoadingPanel loadingPanel = new LoadingPanel("Loading…");
    private final EmptyStatePanel emptyPanel;
    private final ErrorPanel errorPanel;
    private final JPanel tableHost = new JPanel(new BorderLayout());
    private final JPanel actionBar = new JPanel(new BorderLayout(8, 0));
    private final PrimaryButton addButton = new PrimaryButton("Add");
    private final SecondaryButton editButton = new SecondaryButton("Edit");
    private final SecondaryButton deactivateButton = new SecondaryButton("Deactivate");
    private final SecondaryButton refreshButton = new SecondaryButton("Refresh");
    private JTable table;
    private JScrollPane tableScroll;
    private TableRowSorter<? extends AbstractTableModel> sorter;

    public ManagementPagePanel(String title, String description, String emptyMessage) {
        super(new BorderLayout(0, 8));
        setOpaque(false);
        setBorder(new EmptyBorder(16, 16, 16, 16));
        emptyPanel = new EmptyStatePanel("No records", emptyMessage);
        errorPanel = new ErrorPanel("Unable to load records.", "An unexpected error occurred.");

        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);
        header.add(new SectionHeader(title, description), BorderLayout.NORTH);
        filterHost.setOpaque(false);
        filterHost.add(labeled("Search", searchField));
        header.add(filterHost, BorderLayout.CENTER);

        JPanel contentCard = new JPanel(new BorderLayout(0, 8));
        contentCard.setOpaque(true);
        contentCard.setBackground(UiTheme.CARD_BG);
        contentCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                new EmptyBorder(12, 12, 12, 12)));

        body.setOpaque(false);
        body.addCard(loadingPanel, "loading");
        body.addCard(emptyPanel, "empty");
        body.addCard(errorPanel, "error");
        body.addCard(tableHost, "table");
        contentCard.add(body, BorderLayout.NORTH);

        actionBar.setOpaque(false);
        actionBar.setBorder(new EmptyBorder(4, 0, 0, 0));
        actionBar.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        countLabel.setFont(UiTheme.font(12, Font.PLAIN));
        countLabel.setForeground(UiTheme.TEXT_SECONDARY);
        actionBar.add(countLabel);
        actionBar.add(addButton);
        actionBar.add(editButton);
        actionBar.add(deactivateButton);
        actionBar.add(refreshButton);
        contentCard.add(actionBar, BorderLayout.SOUTH);

        JPanel stack = new JPanel(new BorderLayout(0, 8));
        stack.setOpaque(false);
        stack.add(header, BorderLayout.NORTH);
        stack.add(contentCard, BorderLayout.SOUTH);
        add(stack, BorderLayout.NORTH);

        editButton.setEnabled(false);
        deactivateButton.setEnabled(false);
        showLoading();
    }

    public void addFilterControl(String label, JComboBox<?> combo) {
        filterHost.add(labeled(label, combo));
    }

    public void bindTable(JTable table, AbstractTableModel model) {
        this.table = Objects.requireNonNull(table);
        table.setRowHeight(28);
        table.setFillsViewportHeight(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean selected = table.getSelectedRow() >= 0;
                editButton.setEnabled(selected);
                deactivateButton.setEnabled(selected);
            }
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        installTruncationTooltips(table);
        tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        tableScroll.getViewport().setBackground(UiTheme.CARD_BG);
        NestedScrollSupport.installBoundaryPassthrough(tableScroll);
        AdaptiveTableSupport.apply(table, tableScroll);
        tableHost.removeAll();
        tableHost.add(tableScroll, BorderLayout.NORTH);
        tableHost.revalidate();
    }

    public void applyPreferredColumnWidths(int... widths) {
        if (table == null || widths == null) {
            return;
        }
        TableColumnModel cols = table.getColumnModel();
        for (int i = 0; i < widths.length && i < cols.getColumnCount(); i++) {
            cols.getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    public void applyFilter() {
        if (sorter == null) {
            return;
        }
        String query = searchField.getText() == null ? "" : searchField.getText().trim();
        if (query.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(query)));
        }
        updateCount(table == null ? 0 : table.getRowCount());
        refreshTableViewport();
    }

    public void showLoading() {
        loadingPanel.start();
        body.showCard("loading");
        relayout();
    }

    public void showEmpty() {
        loadingPanel.stop();
        body.showCard("empty");
        updateCount(0);
        relayout();
    }

    public void showError(String message) {
        loadingPanel.stop();
        errorPanel.setContent(
                "Unable to load records.",
                message == null ? "An unexpected error occurred." : message);
        body.showCard("error");
        relayout();
    }

    public void showTable(IntSupplier visibleCount) {
        loadingPanel.stop();
        body.showCard("table");
        updateCount(visibleCount == null ? 0 : visibleCount.getAsInt());
        applyFilter();
        refreshTableViewport();
        relayout();
    }

    public void updateCount(int count) {
        countLabel.setText(count + (count == 1 ? " record" : " records"));
    }

    public int getSelectedModelRow() {
        if (table == null) {
            return -1;
        }
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return -1;
        }
        return table.convertRowIndexToModel(viewRow);
    }

    public PrimaryButton getAddButton() { return addButton; }
    public SecondaryButton getEditButton() { return editButton; }
    public SecondaryButton getDeactivateButton() { return deactivateButton; }
    public SecondaryButton getRefreshButton() { return refreshButton; }
    public JTextField getSearchField() { return searchField; }
    public JTable getTable() { return table; }

    /** Exposed for layout regression tests. */
    JScrollPane tableScrollForTest() {
        return tableScroll;
    }

    JPanel actionBarForTest() {
        return actionBar;
    }

    public void setActionsEnabled(boolean enabled) {
        addButton.setEnabled(enabled);
        refreshButton.setEnabled(enabled);
        boolean selected = table != null && table.getSelectedRow() >= 0;
        editButton.setEnabled(enabled && selected);
        deactivateButton.setEnabled(enabled && selected);
    }

    private void refreshTableViewport() {
        if (table == null || tableScroll == null) {
            return;
        }
        AdaptiveTableSupport.refreshViewport(
                table,
                tableScroll,
                AdaptiveTableSupport.maxVisibleRowsFor(
                        tableScroll, table, AdaptiveTableSupport.DEFAULT_ABSOLUTE_MAX_ROWS));
    }

    private void relayout() {
        revalidate();
        repaint();
        SwingUtilities.invokeLater(() -> {
            revalidate();
            if (getParent() != null) {
                getParent().revalidate();
            }
        });
    }

    private static void installTruncationTooltips(JTable table) {
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(
                        t, value, isSelected, hasFocus, row, column);
                String text = value == null ? "" : value.toString();
                setToolTipText(text.isEmpty() ? null : text);
                return c;
            }
        });
    }

    private static JPanel labeled(String label, java.awt.Component field) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        panel.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(UiTheme.font(12, Font.PLAIN));
        l.setForeground(UiTheme.TEXT_SECONDARY);
        field.setPreferredSize(new Dimension(Math.max(140, field.getPreferredSize().width), 28));
        panel.add(l);
        panel.add(field);
        return panel;
    }
}
