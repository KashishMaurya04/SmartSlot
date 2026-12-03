package com.smartslot.ui.management;

import com.smartslot.app.AcademicServices;
import com.smartslot.model.Room;
import com.smartslot.model.enums.RoomType;
import com.smartslot.ui.components.ConfirmationDialog;
import com.smartslot.ui.components.FormField;
import com.smartslot.ui.support.AsyncUi;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public final class RoomManagementPanel extends JPanel {

    private final AcademicServices services;
    private final Runnable onDataChanged;
    private final AtomicLong busy = new AtomicLong(0L);
    private final ManagementPagePanel page;
    private final Model model = new Model();
    private final JTable table = new JTable(model);

    public RoomManagementPanel(AcademicServices services, Runnable onDataChanged) {
        super(new BorderLayout());
        this.services = services;
        this.onDataChanged = onDataChanged == null ? () -> {} : onDataChanged;
        setOpaque(false);
        page = new ManagementPagePanel(
                "Rooms",
                "Maintain room codes, types, and seating capacity.",
                "No rooms match the current filters.");
        page.bindTable(table, model);
        page.getRefreshButton().addActionListener(e -> reload());
        page.getAddButton().addActionListener(e -> openDialog(null));
        page.getEditButton().addActionListener(e -> {
            int row = page.getSelectedModelRow();
            if (row >= 0) {
                openDialog(model.get(row));
            }
        });
        page.getDeactivateButton().setText("Activate/Deactivate");
        page.getDeactivateButton().addActionListener(e -> toggleActive());
        add(page, BorderLayout.CENTER);
        reload();
    }

    private void reload() {
        page.setActionsEnabled(false);
        page.showLoading();
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> services.rooms().listAll(),
                rows -> {
                    model.setRows(rows);
                    if (rows.isEmpty()) {
                        page.showEmpty();
                    } else {
                        page.showTable(rows::size);
                    }
                },
                page::showError,
                () -> page.setActionsEnabled(true));
    }

    private void openDialog(Room existing) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JTextField code = new JTextField(existing == null ? "" : existing.getCode());
        JTextField name = new JTextField(existing == null ? "" : existing.getName());
        JComboBox<RoomType> type = new JComboBox<>(RoomType.values());
        if (existing != null) {
            type.setSelectedItem(existing.getRoomType());
        }
        JTextField capacity = new JTextField(existing == null ? "" : String.valueOf(existing.getCapacity()));
        JCheckBox active = new JCheckBox("Active", existing == null || existing.isActive());
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.setBackground(UiTheme.CARD_BG);
        form.add(new FormField("Code", code));
        form.add(new FormField("Name", name));
        form.add(new FormField("Type", type));
        form.add(new FormField("Capacity", capacity));
        form.add(active);
        int result = JOptionPane.showConfirmDialog(
                owner,
                form,
                existing == null ? "Add room" : "Edit room",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        int cap = Integer.parseInt(capacity.getText().trim());
        RoomType roomType = (RoomType) type.getSelectedItem();
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    if (existing == null) {
                        services.rooms().create(code.getText(), name.getText(), roomType, cap, active.isSelected());
                    } else {
                        services.rooms().update(
                                existing.getId(), code.getText(), name.getText(), roomType, cap, active.isSelected());
                    }
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(owner, msg, "Room", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private void toggleActive() {
        int row = page.getSelectedModelRow();
        if (row < 0) {
            return;
        }
        Room room = model.get(row);
        boolean next = !room.isActive();
        String action = next ? "activate" : "deactivate";
        if (!ConfirmationDialog.confirm(
                SwingUtilities.getWindowAncestor(this),
                "Confirm " + action,
                "Are you sure you want to " + action + " room " + room.getCode() + "?")) {
            return;
        }
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    services.rooms().setActive(room.getId(), next);
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(this, msg, "Room", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private static final class Model extends AbstractTableModel {
        private final String[] cols = {"Code", "Name", "Type", "Capacity", "Status"};
        private List<Room> rows = List.of();

        void setRows(List<Room> rows) {
            this.rows = new ArrayList<>(rows);
            fireTableDataChanged();
        }

        Room get(int row) {
            return rows.get(row);
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return cols.length;
        }

        @Override
        public String getColumnName(int column) {
            return cols[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Room r = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> r.getCode();
                case 1 -> r.getName();
                case 2 -> r.getRoomType();
                case 3 -> r.getCapacity();
                case 4 -> r.isActive() ? "Active" : "Inactive";
                default -> "";
            };
        }
    }
}