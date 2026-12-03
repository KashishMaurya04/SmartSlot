package com.smartslot.ui.management;

import com.smartslot.app.AcademicServices;
import com.smartslot.dto.ReadinessIssue;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.Batch;
import com.smartslot.model.Faculty;
import com.smartslot.model.Subject;
import com.smartslot.model.TeachingRequirement;
import com.smartslot.model.enums.RoomType;
import com.smartslot.ui.components.ConfirmationDialog;
import com.smartslot.ui.components.FormField;
import com.smartslot.ui.components.SecondaryButton;
import com.smartslot.ui.support.AsyncUi;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

public final class TeachingRequirementManagementPanel extends JPanel {

    private final AcademicServices services;
    private final Runnable onDataChanged;
    private final AtomicLong busy = new AtomicLong(0L);
    private final ManagementPagePanel page;
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private final JComboBox<TermItem> termCombo = new JComboBox<>();
    private final SecondaryButton readinessButton = new SecondaryButton("Readiness check");
    private List<AcademicTerm> terms = List.of();
    private List<Batch> batches = List.of();
    private List<Subject> subjects = List.of();
    private List<Faculty> faculty = List.of();

    public TeachingRequirementManagementPanel(AcademicServices services, Runnable onDataChanged) {
        super(new BorderLayout());
        this.services = services;
        this.onDataChanged = onDataChanged == null ? () -> {} : onDataChanged;
        setOpaque(false);
        page = new ManagementPagePanel(
                "Teaching requirements",
                "Define weekly teaching demand per batch and subject for a term.",
                "No teaching requirements exist for the selected term.");
        page.addFilterControl("Term", termCombo);
        termCombo.addActionListener(e -> {
            if (termCombo.getSelectedItem() != null) {
                reload();
            }
        });
        readinessButton.addActionListener(e -> runReadinessCheck());

        page.bindTable(table, model);
        page.applyPreferredColumnWidths(100, 180, 180, 70, 70, 70, 90, 70, 80);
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

        JPanel shell = new JPanel(new BorderLayout(0, 8));
        shell.setOpaque(false);
        JPanel readinessRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        readinessRow.setOpaque(false);
        readinessRow.add(readinessButton);
        shell.add(readinessRow, BorderLayout.NORTH);
        shell.add(page, BorderLayout.CENTER);
        add(shell, BorderLayout.CENTER);
        reload();
    }

    private void reload() {
        page.setActionsEnabled(false);
        readinessButton.setEnabled(false);
        page.showLoading();
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    List<AcademicTerm> termList = services.academicTerms().listAll();
                    AcademicTerm working = services.academicTerms().resolveWorkingOrDefault();
                    long termId = resolveTermId(termList, working);
                    List<TeachingRequirement> reqs = services.teachingRequirements().listByTerm(termId);
                    List<Batch> batchList = services.batches().listActive();
                    List<Subject> subjectList = services.subjects().listActive();
                    List<Faculty> facultyList = services.faculty().listActive();
                    return new Object[] {termList, working, termId, reqs, batchList, subjectList, facultyList};
                },
                result -> {
                    @SuppressWarnings("unchecked")
                    List<AcademicTerm> termList = (List<AcademicTerm>) result[0];
                    AcademicTerm working = (AcademicTerm) result[1];
                    long termId = (Long) result[2];
                    @SuppressWarnings("unchecked")
                    List<TeachingRequirement> reqs = (List<TeachingRequirement>) result[3];
                    @SuppressWarnings("unchecked")
                    List<Batch> batchList = (List<Batch>) result[4];
                    @SuppressWarnings("unchecked")
                    List<Subject> subjectList = (List<Subject>) result[5];
                    @SuppressWarnings("unchecked")
                    List<Faculty> facultyList = (List<Faculty>) result[6];
                    terms = termList;
                    batches = batchList;
                    subjects = subjectList;
                    faculty = facultyList;
                    refreshTermCombo(termId, working);
                    Map<Long, String> batchCodes = codes(batches, Batch::getId, Batch::getCode);
                    Map<Long, String> subjectCodes = new HashMap<>();
                    for (Subject s : subjects) {
                        subjectCodes.put(s.getId(), s.getCode() + " — " + s.getName());
                    }
                    Map<Long, String> facultyCodes = new HashMap<>();
                    for (Faculty f : faculty) {
                        facultyCodes.put(f.getId(), f.getFacultyCode() + " — " + f.getFullName());
                    }
                    model.setRows(reqs, batchCodes, subjectCodes, facultyCodes);
                    if (reqs.isEmpty()) {
                        page.showEmpty();
                    } else {
                        page.showTable(reqs::size);
                    }
                },
                page::showError,
                () -> {
                    page.setActionsEnabled(true);
                    readinessButton.setEnabled(true);
                });
    }

    private static long resolveTermId(List<AcademicTerm> terms, AcademicTerm working) {
        if (working != null && working.getId() != null) {
            return working.getId();
        }
        if (!terms.isEmpty()) {
            return terms.getFirst().getId();
        }
        return -1L;
    }

    private void refreshTermCombo(long selectedId, AcademicTerm working) {
        TermItem prev = (TermItem) termCombo.getSelectedItem();
        Long keep = prev == null ? null : prev.id();
        DefaultComboBoxModel<TermItem> modelCombo = new DefaultComboBoxModel<>();
        for (AcademicTerm t : terms) {
            modelCombo.addElement(new TermItem(t.getId(), t.getAcademicYear() + " — " + t.getTermName()));
        }
        termCombo.setModel(modelCombo);
        long target = keep != null ? keep : selectedId;
        if (working != null && working.getId() != null && keep == null) {
            target = working.getId();
        }
        for (int i = 0; i < modelCombo.getSize(); i++) {
            if (modelCombo.getElementAt(i).id() == target) {
                termCombo.setSelectedIndex(i);
                return;
            }
        }
        if (modelCombo.getSize() > 0) {
            termCombo.setSelectedIndex(0);
        }
    }

    private TermItem selectedTerm() {
        return (TermItem) termCombo.getSelectedItem();
    }

    private void runReadinessCheck() {
        TermItem term = selectedTerm();
        if (term == null || term.id() < 0) {
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        readinessButton.setEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> services.readiness().analyzeTerm(term.id()),
                issues -> {
                    if (issues.isEmpty()) {
                        JOptionPane.showMessageDialog(
                                owner,
                                "No readiness issues were reported (this does not prove feasibility).",
                                "Readiness",
                                JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    String body = issues.stream()
                            .map(i -> i.getSeverity() + ": " + i.getMessage())
                            .collect(Collectors.joining("\n"));
                    JOptionPane.showMessageDialog(owner, body, "Readiness issues", JOptionPane.PLAIN_MESSAGE);
                },
                msg -> JOptionPane.showMessageDialog(owner, msg, "Readiness", JOptionPane.WARNING_MESSAGE),
                () -> readinessButton.setEnabled(true));
    }

    private void openDialog(TeachingRequirement existing) {
        TermItem term = selectedTerm();
        if (term == null || term.id() < 0) {
            JOptionPane.showMessageDialog(
                    SwingUtilities.getWindowAncestor(this),
                    "Select an academic term first.",
                    "Teaching requirements",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        JComboBox<IdItem> batch = new JComboBox<>();
        for (Batch b : batches) {
            batch.addItem(new IdItem(b.getId(), b.getCode() + " — " + b.getName()));
        }
        JComboBox<IdItem> subject = new JComboBox<>();
        for (Subject s : subjects) {
            subject.addItem(new IdItem(s.getId(), s.getCode() + " — " + s.getName()));
        }
        JComboBox<FacultyItem> assigned = new JComboBox<>();
        assigned.addItem(new FacultyItem(null, "Flexible (no mandatory faculty)"));
        for (Faculty f : faculty) {
            assigned.addItem(new FacultyItem(f.getId(), f.getFacultyCode() + " — " + f.getFullName()));
        }
        if (existing != null) {
            selectItem(batch, existing.getBatchId());
            selectItem(subject, existing.getSubjectId());
            selectFaculty(assigned, existing.getAssignedFacultyId());
        } else {
            if (batch.getItemCount() > 0) {
                batch.setSelectedIndex(0);
            }
            if (subject.getItemCount() > 0) {
                subject.setSelectedIndex(0);
            }
        }
        JTextField sessions = new JTextField(
                existing == null ? "1" : String.valueOf(existing.getSessionsPerWeek()));
        JTextField periods = new JTextField(
                existing == null ? "1" : String.valueOf(existing.getPeriodsPerSession()));
        JComboBox<RoomType> roomType = new JComboBox<>(RoomType.values());
        if (existing != null) {
            roomType.setSelectedItem(existing.getRequiredRoomType());
        }
        JTextField priority = new JTextField(existing == null ? "5" : String.valueOf(existing.getPriority()));
        JCheckBox active = new JCheckBox("Active", existing == null || existing.isActive());
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.setBackground(UiTheme.CARD_BG);
        form.add(new JLabel("Term: " + term.label()));
        form.add(new FormField("Batch", batch));
        form.add(new FormField("Subject", subject));
        form.add(new FormField("Faculty", assigned));
        form.add(new FormField("Sessions / week", sessions));
        form.add(new FormField("Periods / session", periods));
        form.add(new FormField("Room type", roomType));
        form.add(new FormField("Priority (1–10)", priority));
        form.add(active);
        int result = JOptionPane.showConfirmDialog(
                owner,
                form,
                existing == null ? "Add teaching requirement" : "Edit teaching requirement",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        IdItem batchItem = (IdItem) batch.getSelectedItem();
        IdItem subjectItem = (IdItem) subject.getSelectedItem();
        FacultyItem facultyItem = (FacultyItem) assigned.getSelectedItem();
        if (batchItem == null || subjectItem == null) {
            return;
        }
        int sessionsVal = Integer.parseInt(sessions.getText().trim());
        int periodsVal = Integer.parseInt(periods.getText().trim());
        int priorityVal = Integer.parseInt(priority.getText().trim());
        RoomType room = (RoomType) roomType.getSelectedItem();
        Long facultyId = facultyItem == null ? null : facultyItem.id();
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    if (existing == null) {
                        services.teachingRequirements().create(
                                term.id(),
                                batchItem.id(),
                                subjectItem.id(),
                                facultyId,
                                sessionsVal,
                                periodsVal,
                                room,
                                priorityVal,
                                active.isSelected());
                    } else {
                        services.teachingRequirements().update(
                                existing.getId(),
                                term.id(),
                                batchItem.id(),
                                subjectItem.id(),
                                facultyId,
                                sessionsVal,
                                periodsVal,
                                room,
                                priorityVal,
                                active.isSelected());
                    }
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(owner, msg, "Teaching requirements", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private void toggleActive() {
        int row = page.getSelectedModelRow();
        if (row < 0) {
            return;
        }
        TeachingRequirement req = model.get(row);
        boolean next = !req.isActive();
        String action = next ? "activate" : "deactivate";
        if (!ConfirmationDialog.confirm(
                SwingUtilities.getWindowAncestor(this),
                "Confirm " + action,
                "Are you sure you want to " + action + " this teaching requirement?")) {
            return;
        }
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    services.teachingRequirements().update(
                            req.getId(),
                            req.getAcademicTermId(),
                            req.getBatchId(),
                            req.getSubjectId(),
                            req.getAssignedFacultyId(),
                            req.getSessionsPerWeek(),
                            req.getPeriodsPerSession(),
                            req.getRequiredRoomType(),
                            req.getPriority(),
                            next);
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(this, msg, "Teaching requirements", JOptionPane.WARNING_MESSAGE),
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

    private static void selectFaculty(JComboBox<FacultyItem> combo, Long id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            FacultyItem item = combo.getItemAt(i);
            if (id == null && item.id() == null) {
                combo.setSelectedIndex(i);
                return;
            }
            if (id != null && id.equals(item.id())) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private static <T> Map<Long, String> codes(List<T> list, java.util.function.Function<T, Long> idFn,
            java.util.function.Function<T, String> codeFn) {
        Map<Long, String> map = new HashMap<>();
        for (T item : list) {
            map.put(idFn.apply(item), codeFn.apply(item));
        }
        return map;
    }

    private record TermItem(long id, String label) {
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

    private record FacultyItem(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private static final class Model extends AbstractTableModel {
        private final String[] cols = {
            "Batch", "Subject", "Faculty", "Sessions", "Periods", "Weekly", "Room", "Priority", "Status"
        };
        private List<TeachingRequirement> rows = List.of();
        private Map<Long, String> batchCodes = Map.of();
        private Map<Long, String> subjectCodes = Map.of();
        private Map<Long, String> facultyCodes = Map.of();

        void setRows(
                List<TeachingRequirement> rows,
                Map<Long, String> batchCodes,
                Map<Long, String> subjectCodes,
                Map<Long, String> facultyCodes) {
            this.rows = new ArrayList<>(rows);
            this.batchCodes = batchCodes;
            this.subjectCodes = subjectCodes;
            this.facultyCodes = facultyCodes;
            fireTableDataChanged();
        }

        TeachingRequirement get(int row) {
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
            TeachingRequirement r = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> batchCodes.getOrDefault(r.getBatchId(), String.valueOf(r.getBatchId()));
                case 1 -> subjectCodes.getOrDefault(r.getSubjectId(), String.valueOf(r.getSubjectId()));
                case 2 -> r.getAssignedFacultyId() == null
                        ? "Flexible"
                        : facultyCodes.getOrDefault(r.getAssignedFacultyId(), String.valueOf(r.getAssignedFacultyId()));
                case 3 -> r.getSessionsPerWeek();
                case 4 -> r.getPeriodsPerSession();
                case 5 -> r.weeklyOccupiedPeriods();
                case 6 -> r.getRequiredRoomType();
                case 7 -> r.getPriority();
                case 8 -> r.isActive() ? "Active" : "Inactive";
                default -> "";
            };
        }
    }
}