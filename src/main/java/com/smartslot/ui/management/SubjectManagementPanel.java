package com.smartslot.ui.management;

import com.smartslot.app.AcademicServices;
import com.smartslot.model.Department;
import com.smartslot.model.Subject;
import com.smartslot.model.enums.SubjectClassification;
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

public final class SubjectManagementPanel extends JPanel {

    private final AcademicServices services;
    private final Runnable onDataChanged;
    private final AtomicLong busy = new AtomicLong(0L);
    private final ManagementPagePanel page;
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private List<Department> departments = List.of();
    private Map<Long, String> deptCodes = Map.of();

    public SubjectManagementPanel(AcademicServices services, Runnable onDataChanged) {
        super(new BorderLayout());
        this.services = services;
        this.onDataChanged = onDataChanged == null ? () -> {} : onDataChanged;
        setOpaque(false);
        page = new ManagementPagePanel(
                "Subjects",
                "Maintain subject catalog entries and classifications.",
                "No subjects match the current filters.");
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
                    List<Subject> subjects = services.subjects().listAll();
                    List<Department> depts = services.departments().listAll();
                    return new Object[] { subjects, depts };
                },
                result -> {
                    @SuppressWarnings("unchecked")
                    List<Subject> subjects = (List<Subject>) result[0];
                    @SuppressWarnings("unchecked")
                    List<Department> depts = (List<Department>) result[1];
                    departments = depts;
                    deptCodes = new HashMap<>();
                    for (Department d : depts) {
                        deptCodes.put(d.getId(), d.getCode());
                    }
                    model.setRows(subjects, deptCodes);
                    if (subjects.isEmpty()) {
                        page.showEmpty();
                    } else {
                        page.showTable(subjects::size);
                    }
                },
                page::showError,
                () -> page.setActionsEnabled(true));
    }

    private void openDialog(Subject existing) {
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
        JComboBox<SubjectClassification> classification = new JComboBox<>(SubjectClassification.values());
        if (existing != null) {
            classification.setSelectedItem(existing.getClassification());
        }
        JCheckBox active = new JCheckBox("Active", existing == null || existing.isActive());
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.setBackground(UiTheme.CARD_BG);
        form.add(new FormField("Department", dept));
        form.add(new FormField("Code", code));
        form.add(new FormField("Name", name));
        form.add(new FormField("Classification", classification));
        form.add(active);
        int result = JOptionPane.showConfirmDialog(
                owner,
                form,
                existing == null ? "Add subject" : "Edit subject",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        IdItem deptItem = (IdItem) dept.getSelectedItem();
        if (deptItem == null) {
            JOptionPane.showMessageDialog(owner, "Department is required.", "Subject", JOptionPane.WARNING_MESSAGE);
            return;
        }
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    SubjectClassification cls = (SubjectClassification) classification.getSelectedItem();
                    if (existing == null) {
                        services.subjects().create(
                                deptItem.id(), code.getText(), name.getText(), cls, active.isSelected());
                    } else {
                        services.subjects().update(
                                existing.getId(),
                                deptItem.id(),
                                code.getText(),
                                name.getText(),
                                cls,
                                active.isSelected());
                    }
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(owner, msg, "Subject", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private void toggleActive() {
        int row = page.getSelectedModelRow();
        if (row < 0) {
            return;
        }
        Subject subject = model.get(row);
        boolean next = !subject.isActive();
        String action = next ? "activate" : "deactivate";
        if (!ConfirmationDialog.confirm(
                SwingUtilities.getWindowAncestor(this),
                "Confirm " + action,
                "Are you sure you want to " + action + " subject " + subject.getCode() + "?")) {
            return;
        }
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    services.subjects().setActive(subject.getId(), next);
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(this, msg, "Subject", JOptionPane.WARNING_MESSAGE),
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
        private final String[] cols = {"Code", "Name", "Dept", "Classification", "Status"};
        private List<Subject> rows = List.of();
        private Map<Long, String> deptCodes = Map.of();

        void setRows(List<Subject> rows, Map<Long, String> deptCodes) {
            this.rows = new ArrayList<>(rows);
            this.deptCodes = deptCodes == null ? Map.of() : deptCodes;
            fireTableDataChanged();
        }

        Subject get(int row) {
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
            Subject s = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> s.getCode();
                case 1 -> s.getName();
                case 2 -> deptCodes.getOrDefault(s.getDepartmentId(), String.valueOf(s.getDepartmentId()));
                case 3 -> s.getClassification();
                case 4 -> s.isActive() ? "Active" : "Inactive";
                default -> "";
            };
        }
    }
}