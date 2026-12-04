package com.smartslot.ui.management;

import com.smartslot.app.AcademicServices;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyLeave;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.enums.LeaveStatus;
import com.smartslot.model.enums.LeaveType;
import com.smartslot.service.SubstitutionService;
import com.smartslot.service.leave.LeaveImpactReport;
import com.smartslot.ui.components.FormField;
import com.smartslot.ui.components.SecondaryButton;
import com.smartslot.ui.support.AsyncUi;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

public final class FacultyLeaveManagementPanel extends JPanel {

    private final AcademicServices services;
    private final Runnable onDataChanged;
    private final AtomicLong busy = new AtomicLong(0L);
    private final ManagementPagePanel page;
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private final JComboBox<StatusFilter> statusFilter = new JComboBox<>();
    private final JTextArea impactPreview = new JTextArea(4, 60);
    private List<FacultyLeave> allRows = List.of();
    private List<Faculty> facultyList = List.of();
    private Map<Long, String> facultyNames = Map.of();
    private List<TimeSlot> teachingSlots = List.of();

    public FacultyLeaveManagementPanel(AcademicServices services, Runnable onDataChanged) {
        super(new BorderLayout());
        this.services = services;
        this.onDataChanged = onDataChanged == null ? () -> {} : onDataChanged;
        setOpaque(false);

        page = new ManagementPagePanel(
                "Faculty leave",
                "Record leave requests, approve or reject, and preview timetable impact.",
                "No leave records match the current filters.");
        statusFilter.addActionListener(e -> applyStatusFilter());
        page.addFilterControl("Status", statusFilter);
        page.bindTable(table, model);
        page.applyPreferredColumnWidths(80, 160, 90, 90, 90, 90, 160);
        page.getRefreshButton().addActionListener(e -> reload());
        page.getAddButton().setText("Add leave");
        page.getAddButton().addActionListener(e -> openDialog(null));
        page.getEditButton().addActionListener(e -> {
            int row = page.getSelectedModelRow();
            if (row >= 0) {
                openDialog(model.get(row));
            }
        });
        page.getDeactivateButton().setVisible(false);
        table.setToolTipText("Hover a reason cell or open Edit/Preview for full leave details.");
        table.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (row >= 0 && col == 6) {
                    FacultyLeave leave = model.get(table.convertRowIndexToModel(row));
                    table.setToolTipText(leave.getReason() == null || leave.getReason().isBlank()
                            ? "No reason recorded"
                            : leave.getReason());
                } else if (row >= 0) {
                    FacultyLeave leave = model.get(table.convertRowIndexToModel(row));
                    String tip = leave.getLeaveType() == LeaveType.PARTIAL_DAY
                            ? "Partial day leave · slots " + leave.getStartTimeSlotId()
                            + "–" + leave.getEndTimeSlotId()
                            : "Full day leave";
                    table.setToolTipText(tip);
                } else {
                    table.setToolTipText(null);
                }
            }
        });

        JPanel workflow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        workflow.setOpaque(false);
        SecondaryButton approve = new SecondaryButton("Approve");
        SecondaryButton reject = new SecondaryButton("Reject");
        SecondaryButton cancel = new SecondaryButton("Cancel leave");
        SecondaryButton preview = new SecondaryButton("Preview impact");
        approve.setToolTipText("PENDING → APPROVED (schema-supported)");
        reject.setToolTipText("PENDING → REJECTED (schema-supported)");
        cancel.setToolTipText("PENDING or APPROVED → CANCELLED");
        approve.addActionListener(e -> approveSelected());
        reject.addActionListener(e -> rejectSelected());
        cancel.addActionListener(e -> cancelSelected());
        preview.addActionListener(e -> previewImpact());
        workflow.add(approve);
        workflow.add(reject);
        workflow.add(cancel);
        workflow.add(preview);
        page.actionBarForTest().add(workflow);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                FacultyLeave leave = selected();
                boolean pending = leave != null && leave.getStatus() == LeaveStatus.PENDING;
                boolean cancellable = leave != null
                        && (leave.getStatus() == LeaveStatus.PENDING || leave.getStatus() == LeaveStatus.APPROVED);
                approve.setEnabled(pending);
                reject.setEnabled(pending);
                cancel.setEnabled(cancellable);
                preview.setEnabled(leave != null);
                page.getEditButton().setEnabled(pending);
            }
        });
        approve.setEnabled(false);
        reject.setEnabled(false);
        cancel.setEnabled(false);
        preview.setEnabled(false);

        impactPreview.setEditable(false);
        impactPreview.setLineWrap(true);
        impactPreview.setWrapStyleWord(true);
        impactPreview.setFont(UiTheme.font(12, java.awt.Font.PLAIN));
        impactPreview.setBackground(UiTheme.CARD_BG);
        impactPreview.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 8, 8, 8));
        impactPreview.setText("Select a leave and choose Preview impact (requires a working term).");

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 16, 16, 16));
        south.add(new JLabel("Impact preview"), BorderLayout.NORTH);
        south.add(new JScrollPane(impactPreview), BorderLayout.CENTER);

        add(page, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        reload();
    }

    private void reload() {
        page.setActionsEnabled(false);
        page.showLoading();
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    List<FacultyLeave> leaves = services.facultyLeaves().listAll();
                    List<Faculty> faculty = services.faculty().listAll();
                    List<TimeSlot> slots = services.timeSlots().listAllOrdered().stream()
                            .filter(s -> s.isTeachingSlot() && s.isActive())
                            .toList();
                    return new Object[] { leaves, faculty, slots };
                },
                result -> {
                    @SuppressWarnings("unchecked")
                    List<FacultyLeave> leaves = (List<FacultyLeave>) ((Object[]) result)[0];
                    @SuppressWarnings("unchecked")
                    List<Faculty> faculty = (List<Faculty>) ((Object[]) result)[1];
                    @SuppressWarnings("unchecked")
                    List<TimeSlot> slots = (List<TimeSlot>) ((Object[]) result)[2];
                    allRows = leaves;
                    facultyList = faculty;
                    teachingSlots = slots;
                    Map<Long, String> names = new HashMap<>();
                    for (Faculty f : faculty) {
                        names.put(f.getId(), f.getFacultyCode() + " — " + f.getFullName());
                    }
                    facultyNames = names;
                    if (statusFilter.getItemCount() == 0) {
                        statusFilter.setModel(new DefaultComboBoxModel<>(StatusFilter.values()));
                    }
                    applyStatusFilter();
                },
                page::showError,
                () -> page.setActionsEnabled(true));
    }

    private void applyStatusFilter() {
        StatusFilter filter = (StatusFilter) statusFilter.getSelectedItem();
        List<FacultyLeave> rows = new ArrayList<>();
        for (FacultyLeave leave : allRows) {
            if (filter == null || filter.matches(leave.getStatus())) {
                rows.add(leave);
            }
        }
        model.setRows(rows, facultyNames);
        if (rows.isEmpty()) {
            page.showEmpty();
        } else {
            page.showTable(rows::size);
        }
    }

    private FacultyLeave selected() {
        int row = page.getSelectedModelRow();
        return row < 0 ? null : model.get(row);
    }

    private void approveSelected() {
        FacultyLeave leave = selected();
        if (leave == null) {
            return;
        }
        runAction(() -> services.facultyLeaves().approve(leave.getId()));
    }

    private void rejectSelected() {
        FacultyLeave leave = selected();
        if (leave == null) {
            return;
        }
        runAction(() -> services.facultyLeaves().reject(leave.getId()));
    }

    private void cancelSelected() {
        FacultyLeave leave = selected();
        if (leave == null) {
            return;
        }
        runAction(() -> services.facultyLeaves().cancel(leave.getId()));
    }

    private void previewImpact() {
        FacultyLeave leave = selected();
        if (leave == null) {
            return;
        }
        long termId = services.workingTermContext().getSelectedTermId().orElse(0L);
        if (termId == 0L) {
            JOptionPane.showMessageDialog(
                    this,
                    "Select a working academic term from the dashboard first.",
                    "Leave impact",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    SubstitutionService.TimetableSource source =
                            services.substitutions().isOperationalMode(termId)
                                    ? SubstitutionService.TimetableSource.OPERATIONAL_ACTIVE
                                    : SubstitutionService.TimetableSource.SIMULATION_DRAFT;
                    Long draftId = null;
                    if (source == SubstitutionService.TimetableSource.SIMULATION_DRAFT) {
                        var drafts = services.substitutions().listTimetablesForTerm(termId).stream()
                                .filter(t -> t.getStatus() == com.smartslot.model.enums.TimetableStatus.DRAFT)
                                .toList();
                        if (!drafts.isEmpty()) {
                            draftId = drafts.getFirst().getId();
                        }
                    }
                    LeaveImpactReport report = services.substitutions().analyzeLeaveImpactRange(
                            leave.getId(),
                            leave.getStartDate(),
                            leave.getEndDate(),
                            termId,
                            source,
                            draftId);
                    String context = source == SubstitutionService.TimetableSource.OPERATIONAL_ACTIVE
                            ? "Context: OPERATIONAL (ACTIVE timetable).\n"
                            : "Context: DRAFT SIMULATION"
                                    + (draftId == null ? " (no draft selected)." : " (timetable id " + draftId + ").")
                                    + "\nOperational writes are not implied by this preview.\n";
                    return context + SubstitutionService.formatImpactSummary(report);
                },
                text -> impactPreview.setText(text),
                msg -> JOptionPane.showMessageDialog(this, msg, "Leave impact", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private void runAction(Runnable action) {
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    action.run();
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(this, msg, "Faculty leave", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private void openDialog(FacultyLeave existing) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        List<Faculty> activeFaculty = new ArrayList<>(facultyList.stream().filter(Faculty::isActive).toList());
        JComboBox<Faculty> facultyBox = new JComboBox<>(activeFaculty.toArray(Faculty[]::new));
        JTextField start = new JTextField(existing == null ? "" : existing.getStartDate().toString());
        JTextField end = new JTextField(existing == null ? "" : existing.getEndDate().toString());
        JComboBox<LeaveType> typeBox = new JComboBox<>(LeaveType.values());
        JComboBox<TimeSlot> startSlot = new JComboBox<>();
        JComboBox<TimeSlot> endSlot = new JComboBox<>();
        for (TimeSlot slot : teachingSlots) {
            startSlot.addItem(slot);
            endSlot.addItem(slot);
        }
        JTextField reason = new JTextField(existing == null ? "" : nullToEmpty(existing.getReason()));
        if (existing != null) {
            activeFaculty.stream()
                    .filter(f -> f.getId().equals(existing.getFacultyId()))
                    .findFirst()
                    .ifPresent(facultyBox::setSelectedItem);
            typeBox.setSelectedItem(existing.getLeaveType());
        }
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.setBackground(UiTheme.CARD_BG);
        form.add(new FormField("Faculty", facultyBox));
        form.add(new FormField("Start date (YYYY-MM-DD)", start));
        form.add(new FormField("End date (YYYY-MM-DD)", end));
        form.add(new FormField("Type", typeBox));
        form.add(new FormField("Partial start slot", startSlot));
        form.add(new FormField("Partial end slot", endSlot));
        form.add(new FormField("Reason", reason));
        int result = JOptionPane.showConfirmDialog(
                owner,
                form,
                existing == null ? "Add leave" : "Edit leave",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        FacultyLeave leave = existing == null ? new FacultyLeave() : existing;
        Faculty faculty = (Faculty) facultyBox.getSelectedItem();
        leave.setFacultyId(faculty.getId());
        leave.setStartDate(LocalDate.parse(start.getText().trim()));
        leave.setEndDate(LocalDate.parse(end.getText().trim()));
        leave.setLeaveType((LeaveType) typeBox.getSelectedItem());
        if (leave.getLeaveType() == LeaveType.PARTIAL_DAY) {
            leave.setStartTimeSlotId(((TimeSlot) startSlot.getSelectedItem()).getId());
            leave.setEndTimeSlotId(((TimeSlot) endSlot.getSelectedItem()).getId());
        } else {
            leave.setStartTimeSlotId(null);
            leave.setEndTimeSlotId(null);
        }
        leave.setReason(reason.getText().trim());

        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    if (existing == null) {
                        services.facultyLeaves().create(leave);
                    } else {
                        services.facultyLeaves().updatePending(leave);
                    }
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(owner, msg, "Faculty leave", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private enum StatusFilter {
        ALL("All", null),
        PENDING("Pending", LeaveStatus.PENDING),
        APPROVED("Approved", LeaveStatus.APPROVED),
        REJECTED("Rejected", LeaveStatus.REJECTED),
        CANCELLED("Cancelled", LeaveStatus.CANCELLED);

        private final String label;
        private final LeaveStatus status;

        StatusFilter(String label, LeaveStatus status) {
            this.label = label;
            this.status = status;
        }

        boolean matches(LeaveStatus actual) {
            return status == null || status == actual;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final class Model extends AbstractTableModel {
        private final String[] cols = {
            "ID", "Faculty", "Start", "End", "Type", "Status", "Reason"
        };
        private List<FacultyLeave> rows = List.of();
        private Map<Long, String> facultyNames = Map.of();

        void setRows(List<FacultyLeave> rows, Map<Long, String> facultyNames) {
            this.rows = new ArrayList<>(rows);
            this.facultyNames = facultyNames;
            fireTableDataChanged();
        }

        FacultyLeave get(int row) {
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
            FacultyLeave leave = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> leave.getId();
                case 1 -> facultyNames.getOrDefault(leave.getFacultyId(), String.valueOf(leave.getFacultyId()));
                case 2 -> leave.getStartDate();
                case 3 -> leave.getEndDate();
                case 4 -> leave.getLeaveType() == LeaveType.PARTIAL_DAY ? "Partial day" : "Full day";
                case 5 -> statusLabel(leave.getStatus());
                case 6 -> leave.getReason() == null ? "" : leave.getReason();
                default -> "";
            };
        }

        private static String statusLabel(LeaveStatus status) {
            if (status == null) {
                return "";
            }
            return switch (status) {
                case PENDING -> "Pending";
                case APPROVED -> "Approved";
                case REJECTED -> "Rejected";
                case CANCELLED -> "Cancelled";
            };
        }
    }
}