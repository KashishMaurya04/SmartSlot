package com.smartslot.ui.management;

import com.smartslot.app.AcademicServices;
import com.smartslot.model.Department;
import com.smartslot.model.Faculty;
import com.smartslot.ui.components.ConfirmationDialog;
import com.smartslot.ui.components.FormField;
import com.smartslot.ui.support.AsyncUi;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.DefaultComboBoxModel;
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

public final class FacultyManagementPanel extends JPanel {

    private final AcademicServices services;
    private final Runnable onDataChanged;
    private final AtomicLong busy = new AtomicLong(0L);
    private final ManagementPagePanel page;
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private List<Faculty> allRows = List.of();
    private List<Department> departments = List.of();
    private final JComboBox<DeptFilter> deptFilter = new JComboBox<>();

    public FacultyManagementPanel(AcademicServices services, Runnable onDataChanged) {
        super(new BorderLayout());
        this.services = services;
        this.onDataChanged = onDataChanged == null ? () -> {} : onDataChanged;
        setOpaque(false);
        page = new ManagementPagePanel(
                "Faculty",
                "Maintain faculty profiles, departments, and workload limits.",
                "No faculty match the current filters.");
        deptFilter.addActionListener(e -> applyDeptFilter());
        page.addFilterControl("Department", deptFilter);
        page.bindTable(table, model);
        page.applyPreferredColumnWidths(90, 180, 160, 200, 100, 80);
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
                    List<Faculty> faculty = services.faculty().listAll();
                    List<Department> depts = services.departments().listAll();
                    return new Object[] { faculty, depts };
                },
                result -> {
                    @SuppressWarnings("unchecked")
                    List<Faculty> faculty = (List<Faculty>) result[0];
                    @SuppressWarnings("unchecked")
                    List<Department> depts = (List<Department>) result[1];
                    allRows = faculty;
                    departments = depts;
                    Map<Long, String> deptLabels = new HashMap<>();
                    for (Department d : depts) {
                        deptLabels.put(d.getId(), d.getCode() + " — " + d.getName());
                    }
                    model.setDepartmentLabels(deptLabels);
                    refreshDeptFilter();
                    applyDeptFilter();
                },
                page::showError,
                () -> page.setActionsEnabled(true));
    }

    private void refreshDeptFilter() {
        DeptFilter prev = (DeptFilter) deptFilter.getSelectedItem();
        Long prevId = prev == null ? null : prev.id();
        DefaultComboBoxModel<DeptFilter> combo = new DefaultComboBoxModel<>();
        combo.addElement(new DeptFilter(null, "All departments"));
        for (Department d : departments) {
            combo.addElement(new DeptFilter(d.getId(), d.getCode() + " — " + d.getName()));
        }
        deptFilter.setModel(combo);
        if (prevId != null) {
            for (int i = 0; i < combo.getSize(); i++) {
                if (prevId.equals(combo.getElementAt(i).id())) {
                    deptFilter.setSelectedIndex(i);
                    return;
                }
            }
        }
        deptFilter.setSelectedIndex(0);
    }

    private void applyDeptFilter() {
        DeptFilter filter = (DeptFilter) deptFilter.getSelectedItem();
        Long deptId = filter == null ? null : filter.id();
        List<Faculty> visible = new ArrayList<>();
        for (Faculty f : allRows) {
            if (deptId == null || deptId.equals(f.getDepartmentId())) {
                visible.add(f);
            }
        }
        model.setRows(visible);
        if (visible.isEmpty()) {
            page.showEmpty();
        } else {
            page.showTable(visible::size);
        }
    }

    private void openDialog(Faculty existing) {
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
        JTextField code = new JTextField(existing == null ? "" : existing.getFacultyCode());
        JTextField name = new JTextField(existing == null ? "" : existing.getFullName());
        JTextField email = new JTextField(existing == null ? "" : nullToEmpty(existing.getEmail()));
        JTextField maxPeriods = new JTextField(
                existing == null || existing.getMaxWeeklyPeriods() == null
                        ? ""
                        : String.valueOf(existing.getMaxWeeklyPeriods()));
        JCheckBox active = new JCheckBox("Active", existing == null || existing.isActive());
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.setBackground(UiTheme.CARD_BG);
        form.add(new FormField("Department", dept));
        form.add(new FormField("Code", code));
        form.add(new FormField("Name", name));
        form.add(new FormField("Email", email));
        form.add(new FormField("Max weekly periods", maxPeriods));
        form.add(active);
        int result = JOptionPane.showConfirmDialog(
                owner,
                form,
                existing == null ? "Add faculty" : "Edit faculty",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        IdItem deptItem = (IdItem) dept.getSelectedItem();
        if (deptItem == null) {
            JOptionPane.showMessageDialog(owner, "Department is required.", "Faculty", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Integer max = parseOptionalPositive(maxPeriods.getText());
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    if (existing == null) {
                        services.faculty().create(
                                deptItem.id(),
                                code.getText(),
                                name.getText(),
                                email.getText(),
                                max,
                                active.isSelected());
                    } else {
                        services.faculty().update(
                                existing.getId(),
                                deptItem.id(),
                                code.getText(),
                                name.getText(),
                                email.getText(),
                                max,
                                active.isSelected());
                    }
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(owner, msg, "Faculty", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private void toggleActive() {
        int row = page.getSelectedModelRow();
        if (row < 0) {
            return;
        }
        Faculty faculty = model.get(row);
        boolean next = !faculty.isActive();
        String action = next ? "activate" : "deactivate";
        if (!ConfirmationDialog.confirm(
                SwingUtilities.getWindowAncestor(this),
                "Confirm " + action,
                "Are you sure you want to " + action + " faculty " + faculty.getFacultyCode() + "?")) {
            return;
        }
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    services.faculty().setActive(faculty.getId(), next);
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(this, msg, "Faculty", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private static Integer parseOptionalPositive(String text) {
        String t = text == null ? "" : text.trim();
        if (t.isEmpty()) {
            return null;
        }
        return Integer.parseInt(t);
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private static void selectItem(JComboBox<IdItem> combo, long id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).id() == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private record DeptFilter(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

  private record IdItem(long id, String label) {
    @Override
    public String toString() {
      return label;
    }
  }

    private static final class Model extends AbstractTableModel {
        private final String[] cols = {"Code", "Name", "Department", "Email", "Max periods", "Status"};
        private List<Faculty> rows = List.of();
        private Map<Long, String> departmentLabels = Map.of();

        void setRows(List<Faculty> rows) {
            this.rows = new ArrayList<>(rows);
            fireTableDataChanged();
        }

        void setDepartmentLabels(Map<Long, String> departmentLabels) {
            this.departmentLabels = departmentLabels == null ? Map.of() : Map.copyOf(departmentLabels);
        }

        Faculty get(int row) {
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
            Faculty f = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> f.getFacultyCode();
                case 1 -> f.getFullName();
                case 2 -> departmentLabels.getOrDefault(
                        f.getDepartmentId(), String.valueOf(f.getDepartmentId()));
                case 3 -> f.getEmail() == null ? "" : f.getEmail();
                case 4 -> f.getMaxWeeklyPeriods() == null ? "" : f.getMaxWeeklyPeriods();
                case 5 -> f.isActive() ? "Active" : "Inactive";
                default -> "";
            };
        }
    }
}