package com.smartslot.ui.management;

import com.smartslot.app.AcademicServices;
import com.smartslot.model.Batch;
import com.smartslot.model.Department;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

public final class BatchManagementPanel extends JPanel {

    private final AcademicServices services;
    private final Runnable onDataChanged;
    private final AtomicLong busy = new AtomicLong(0L);
    private final ManagementPagePanel page;
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private List<Department> departments = List.of();

    public BatchManagementPanel(AcademicServices services, Runnable onDataChanged) {
        super(new BorderLayout());
        this.services = services;
        this.onDataChanged = onDataChanged == null ? () -> {} : onDataChanged;
        setOpaque(false);
        page = new ManagementPagePanel(
                "Batches",
                "Maintain student batches, programmes, and semester placement.",
                "No batches match the current filters.");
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
                () -> {
                    List<Batch> batches = services.batches().listAll();
                    List<Department> depts = services.departments().listAll();
                    return new Object[] { batches, depts };
                },
                result -> {
                    @SuppressWarnings("unchecked")
                    List<Batch> batches = (List<Batch>) result[0];
                    @SuppressWarnings("unchecked")
                    List<Department> depts = (List<Department>) result[1];
                    departments = depts;
                    Map<Long, String> deptCodes = new HashMap<>();
                    for (Department d : depts) {
                        deptCodes.put(d.getId(), d.getCode());
                    }
                    model.setRows(batches, deptCodes);
                    if (batches.isEmpty()) {
                        page.showEmpty();
                    } else {
                        page.showTable(batches::size);
                    }
                },
                page::showError,
                () -> page.setActionsEnabled(true));
    }

    private void openDialog(Batch existing) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JComboBox<IdItem> dept = new JComboBox<>();
        for (Department d : departments) {
            dept.addItem(new IdItem(d.getId(), d.getCode() + " — " + d.getName()));
        }
        if (existing != null) {
            selectItem(dept, existing.getDepartmentId());
        } else if (dept.getItemCount() > 0) {
            dept.setSelectedIndex(0);
        }
        JTextField code = new JTextField(existing == null ? "" : existing.getCode());
        JTextField name = new JTextField(existing == null ? "" : existing.getName());
        JTextField programme = new JTextField(existing == null ? "" : existing.getProgramme());
        JTextField semester = new JTextField(existing == null ? "" : String.valueOf(existing.getSemester()));
        JTextField strength = new JTextField(
                existing == null ? "" : String.valueOf(existing.getStudentStrength()));
        JCheckBox active = new JCheckBox("Active", existing == null || existing.isActive());
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.setBackground(UiTheme.CARD_BG);
        form.add(new FormField("Department", dept));
        form.add(new FormField("Code", code));
        form.add(new FormField("Name", name));
        form.add(new FormField("Programme", programme));
        form.add(new FormField("Semester", semester));
        form.add(new FormField("Strength", strength));
        form.add(active);
        int result = JOptionPane.showConfirmDialog(
                owner,
                form,
                existing == null ? "Add batch" : "Edit batch",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        IdItem deptItem = (IdItem) dept.getSelectedItem();
        if (deptItem == null) {
            JOptionPane.showMessageDialog(owner, "Department is required.", "Batch", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int sem = Integer.parseInt(semester.getText().trim());
        int stud = Integer.parseInt(strength.getText().trim());
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    if (existing == null) {
                        services.batches().create(
                                deptItem.id(),
                                code.getText(),
                                name.getText(),
                                programme.getText(),
                                sem,
                                stud,
                                active.isSelected());
                    } else {
                        services.batches().update(
                                existing.getId(),
                                deptItem.id(),
                                code.getText(),
                                name.getText(),
                                programme.getText(),
                                sem,
                                stud,
                                active.isSelected());
                    }
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(owner, msg, "Batch", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private void toggleActive() {
        int row = page.getSelectedModelRow();
        if (row < 0) {
            return;
        }
        Batch batch = model.get(row);
        boolean next = !batch.isActive();
        String action = next ? "activate" : "deactivate";
        if (!ConfirmationDialog.confirm(
                SwingUtilities.getWindowAncestor(this),
                "Confirm " + action,
                "Are you sure you want to " + action + " batch " + batch.getCode() + "?")) {
            return;
        }
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    services.batches().setActive(batch.getId(), next);
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(this, msg, "Batch", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private static void selectItem(JComboBox<IdItem> combo, long id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).id() == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private record IdItem(long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private static final class Model extends AbstractTableModel {
        private final String[] cols = {"Code", "Name", "Dept", "Programme", "Semester", "Strength", "Status"};
        private List<Batch> rows = List.of();
        private Map<Long, String> deptCodes = Map.of();

        void setRows(List<Batch> rows, Map<Long, String> deptCodes) {
            this.rows = new ArrayList<>(rows);
            this.deptCodes = deptCodes == null ? Map.of() : deptCodes;
            fireTableDataChanged();
        }

        Batch get(int row) {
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
            Batch b = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> b.getCode();
                case 1 -> b.getName();
                case 2 -> deptCodes.getOrDefault(b.getDepartmentId(), String.valueOf(b.getDepartmentId()));
                case 3 -> b.getProgramme();
                case 4 -> b.getSemester();
                case 5 -> b.getStudentStrength();
                case 6 -> b.isActive() ? "Active" : "Inactive";
                default -> "";
            };
        }
    }
}