package com.smartslot.ui.management;

import com.smartslot.app.AcademicServices;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultySubject;
import com.smartslot.model.Subject;
import com.smartslot.ui.components.ConfirmationDialog;
import com.smartslot.ui.components.FormField;
import com.smartslot.ui.support.AsyncUi;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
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

public final class QualificationManagementPanel extends JPanel {

    private final AcademicServices services;
    private final Runnable onDataChanged;
    private final AtomicLong busy = new AtomicLong(0L);
    private final ManagementPagePanel page;
    private final Model model = new Model();
    private final JTable table = new JTable(model);

    public QualificationManagementPanel(AcademicServices services, Runnable onDataChanged) {
        super(new BorderLayout());
        this.services = services;
        this.onDataChanged = onDataChanged == null ? () -> {} : onDataChanged;
        setOpaque(false);
        page = new ManagementPagePanel(
                "Qualifications",
                "Map which faculty members are qualified to teach each subject.",
                "No qualifications have been recorded yet.");
        page.getEditButton().setVisible(false);
        page.getDeactivateButton().setText("Remove");
        page.bindTable(table, model);
        page.applyPreferredColumnWidths(260, 260);
        page.getRefreshButton().addActionListener(e -> reload());
        page.getAddButton().addActionListener(e -> openAddDialog());
        page.getDeactivateButton().addActionListener(e -> removeSelected());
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
                    List<FacultySubject> quals = services.qualifications().listAll();
                    List<Faculty> faculty = services.faculty().listActive();
                    List<Subject> subjects = services.subjects().listActive();
                    return new Object[] {quals, faculty, subjects};
                },
                result -> {
                    @SuppressWarnings("unchecked")
                    List<FacultySubject> quals = (List<FacultySubject>) result[0];
                    @SuppressWarnings("unchecked")
                    List<Faculty> faculty = (List<Faculty>) result[1];
                    @SuppressWarnings("unchecked")
                    List<Subject> subjects = (List<Subject>) result[2];
                    Map<Long, String> facultyLabels = new HashMap<>();
                    for (Faculty f : faculty) {
                        facultyLabels.put(f.getId(), f.getFacultyCode() + " — " + f.getFullName());
                    }
                    Map<Long, String> subjectLabels = new HashMap<>();
                    for (Subject s : subjects) {
                        subjectLabels.put(s.getId(), s.getCode() + " — " + s.getName());
                    }
                    model.setRows(quals, facultyLabels, subjectLabels);
                    if (quals.isEmpty()) {
                        page.showEmpty();
                    } else {
                        page.showTable(quals::size);
                    }
                },
                page::showError,
                () -> page.setActionsEnabled(true));
    }

    private void openAddDialog() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JComboBox<IdItem> faculty = new JComboBox<>();
        JComboBox<IdItem> subject = new JComboBox<>();
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    List<Faculty> activeFaculty = services.faculty().listActive();
                    List<Subject> activeSubjects = services.subjects().listActive();
                    return new Object[] {activeFaculty, activeSubjects};
                },
                result -> {
                    @SuppressWarnings("unchecked")
                    List<Faculty> activeFaculty = (List<Faculty>) result[0];
                    @SuppressWarnings("unchecked")
                    List<Subject> activeSubjects = (List<Subject>) result[1];
                    for (Faculty f : activeFaculty) {
                        faculty.addItem(new IdItem(f.getId(), f.getFacultyCode() + " — " + f.getFullName()));
                    }
                    for (Subject s : activeSubjects) {
                        subject.addItem(new IdItem(s.getId(), s.getCode() + " — " + s.getName()));
                    }
                    if (faculty.getItemCount() == 0 || subject.getItemCount() == 0) {
                        JOptionPane.showMessageDialog(
                                owner,
                                "Active faculty and subject records are required before adding qualifications.",
                                "Qualifications",
                                JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    faculty.setSelectedIndex(0);
                    subject.setSelectedIndex(0);
                    JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
                    form.setBackground(UiTheme.CARD_BG);
                    form.add(new FormField("Faculty", faculty));
                    form.add(new FormField("Subject", subject));
                    int choice = JOptionPane.showConfirmDialog(
                            owner,
                            form,
                            "Add qualification",
                            JOptionPane.OK_CANCEL_OPTION,
                            JOptionPane.PLAIN_MESSAGE);
                    if (choice != JOptionPane.OK_OPTION) {
                        return;
                    }
                    IdItem facultyItem = (IdItem) faculty.getSelectedItem();
                    IdItem subjectItem = (IdItem) subject.getSelectedItem();
                    if (facultyItem == null || subjectItem == null) {
                        return;
                    }
                    AsyncUi.run(
                            services.sessionManager(),
                            busy,
                            () -> {
                                services.qualifications().add(facultyItem.id(), subjectItem.id());
                                return null;
                            },
                            ignored -> {
                                onDataChanged.run();
                                reload();
                            },
                            msg -> JOptionPane.showMessageDialog(owner, msg, "Qualifications", JOptionPane.WARNING_MESSAGE),
                            () -> page.setActionsEnabled(true));
                },
                msg -> JOptionPane.showMessageDialog(owner, msg, "Qualifications", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private void removeSelected() {
        int row = page.getSelectedModelRow();
        if (row < 0) {
            return;
        }
        FacultySubject qual = model.get(row);
        String label = model.facultyLabel(row) + " → " + model.subjectLabel(row);
        if (!ConfirmationDialog.confirm(
                SwingUtilities.getWindowAncestor(this),
                "Remove qualification",
                "Remove qualification " + label + "?")) {
            return;
        }
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    services.qualifications().remove(qual.getFacultyId(), qual.getSubjectId());
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(this, msg, "Qualifications", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private record IdItem(long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private static final class Model extends AbstractTableModel {
        private final String[] cols = {"Faculty", "Subject"};
        private List<FacultySubject> rows = List.of();
        private Map<Long, String> facultyCodes = Map.of();
        private Map<Long, String> subjectCodes = Map.of();

        void setRows(List<FacultySubject> rows, Map<Long, String> facultyCodes, Map<Long, String> subjectCodes) {
            this.rows = new ArrayList<>(rows);
            this.facultyCodes = facultyCodes == null ? Map.of() : facultyCodes;
            this.subjectCodes = subjectCodes == null ? Map.of() : subjectCodes;
            fireTableDataChanged();
        }

        FacultySubject get(int row) {
            return rows.get(row);
        }

        String facultyLabel(int row) {
            FacultySubject q = rows.get(row);
            return facultyCodes.getOrDefault(q.getFacultyId(), String.valueOf(q.getFacultyId()));
        }

        String subjectLabel(int row) {
            FacultySubject q = rows.get(row);
            return subjectCodes.getOrDefault(q.getSubjectId(), String.valueOf(q.getSubjectId()));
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
            return switch (columnIndex) {
                case 0 -> facultyLabel(rowIndex);
                case 1 -> subjectLabel(rowIndex);
                default -> "";
            };
        }
    }
}