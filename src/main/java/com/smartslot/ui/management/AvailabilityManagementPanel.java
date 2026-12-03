package com.smartslot.ui.management;

import com.smartslot.app.AcademicServices;
import com.smartslot.dto.AvailabilityCell;
import com.smartslot.dto.AvailabilityMatrix;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.Faculty;
import com.smartslot.model.enums.TermStatus;
import com.smartslot.ui.components.ConfirmationDialog;
import com.smartslot.ui.components.PrimaryButton;
import com.smartslot.ui.components.SecondaryButton;
import com.smartslot.ui.components.SectionHeader;
import com.smartslot.ui.support.AsyncUi;
import com.smartslot.ui.support.UnsavedChangesGuard;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JLabel;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

public final class AvailabilityManagementPanel extends JPanel implements UnsavedChangesGuard {

    private static final String[] WEEKDAY_LABELS = {"", "Mon", "Tue", "Wed", "Thu", "Fri"};

    private final AcademicServices services;
    private final Runnable onDataChanged;
    private final AtomicLong busy = new AtomicLong(0L);
    private final AtomicLong matrixRequestId = new AtomicLong(0L);
    private final JComboBox<TermItem> termCombo = new JComboBox<>();
    private final JComboBox<FacultyItem> facultyCombo = new JComboBox<>();
    private final PrimaryButton saveButton = new PrimaryButton("Save");
    private final SecondaryButton discardButton = new SecondaryButton("Discard");
    private final SecondaryButton refreshButton = new SecondaryButton("Refresh");
    private final JLabel dirtyLabel = new JLabel(" ");
    private final JLabel readOnlyLabel = new JLabel(" ");
    // Must be initialized before GridModel/JTable: JTable construction queries getColumnCount().
    private AvailabilityGridSupport.GridBlueprint blueprint =
            AvailabilityGridSupport.fromSlots(List.of(), Map.of());
    private final GridModel gridModel = new GridModel();
    private final JTable grid = new JTable(gridModel);

    private List<AcademicTerm> terms = List.of();
    private List<Faculty> facultyList = List.of();
    private final Map<Long, AvailabilityCell> baseline = new HashMap<>();
    private final Map<Long, Boolean> desiredChanges = new LinkedHashMap<>();
    private boolean suppressComboEvents;
    private boolean termReadOnly;
    private Long lastCommittedTermId;
    private Long lastCommittedFacultyId;

    public AvailabilityManagementPanel(AcademicServices services, Runnable onDataChanged) {
        super(new BorderLayout(0, 8));
        this.services = services;
        this.onDataChanged = onDataChanged == null ? () -> {} : onDataChanged;
        setOpaque(false);
        setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel north = new JPanel(new BorderLayout(0, 8));
        north.setOpaque(false);
        north.add(
                new SectionHeader(
                        "Availability",
                        "Mark when faculty are available for teaching slots in the selected term."),
                BorderLayout.NORTH);
        JPanel selectors = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        selectors.setOpaque(false);
        selectors.add(labeled("Term", termCombo));
        selectors.add(labeled("Faculty", facultyCombo));
        selectors.add(readOnlyLabel);
        north.add(selectors, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(dirtyLabel);
        actions.add(saveButton);
        actions.add(discardButton);
        actions.add(refreshButton);
        north.add(actions, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        grid.setRowHeight(32);
        grid.setCellSelectionEnabled(true);
        grid.getTableHeader().setReorderingAllowed(false);
        grid.setDefaultRenderer(Object.class, new AvailabilityRenderer());
        grid.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (termReadOnly) {
                    return;
                }
                int row = grid.rowAtPoint(e.getPoint());
                int col = grid.columnAtPoint(e.getPoint());
                if (row >= 0 && col >= 0) {
                    gridModel.cycleCell(row, col);
                }
            }
        });
        JScrollPane scroll = new JScrollPane(grid);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        add(scroll, BorderLayout.CENTER);

        dirtyLabel.setFont(UiTheme.font(12, Font.ITALIC));
        dirtyLabel.setForeground(UiTheme.WARNING);
        readOnlyLabel.setFont(UiTheme.font(12, Font.ITALIC));
        readOnlyLabel.setForeground(UiTheme.TEXT_SECONDARY);

        termCombo.setPrototypeDisplayValue(new TermItem(0L, "2026–2027 — Semester I (ACTIVE)"));
        facultyCombo.setPrototypeDisplayValue(new FacultyItem(0L, "FAC001 — Sample Faculty Name"));

        termCombo.addActionListener(e -> onTermChanged());
        facultyCombo.addActionListener(e -> onFacultyChanged());
        saveButton.addActionListener(e -> save());
        discardButton.addActionListener(e -> discard());
        refreshButton.addActionListener(e -> loadMatrix());

        loadCombosAndMatrix();
    }

    private void loadCombosAndMatrix() {
        setControlsEnabled(false);
        long requestId = matrixRequestId.incrementAndGet();
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    List<AcademicTerm> termList = services.academicTerms().listAll();
                    List<Faculty> activeFaculty = services.faculty().listActive();
                    AcademicTerm working = services.academicTerms().resolveWorkingOrDefault();
                    Long termId = working != null
                            ? working.getId()
                            : (termList.isEmpty() ? null : termList.get(0).getId());
                    Long facultyId = activeFaculty.isEmpty() ? null : activeFaculty.get(0).getId();
                    AvailabilityMatrix matrix = null;
                    if (termId != null && facultyId != null) {
                        matrix = services.availability().loadMatrix(termId, facultyId);
                    }
                    return new Object[] {termList, activeFaculty, working, matrix, requestId};
                },
                result -> {
                    long completedId = (Long) result[4];
                    if (completedId != matrixRequestId.get()) {
                        return;
                    }
                    @SuppressWarnings("unchecked")
                    List<AcademicTerm> termList = (List<AcademicTerm>) result[0];
                    @SuppressWarnings("unchecked")
                    List<Faculty> activeFaculty = (List<Faculty>) result[1];
                    AcademicTerm working = (AcademicTerm) result[2];
                    AvailabilityMatrix matrix = (AvailabilityMatrix) result[3];
                    terms = termList;
                    facultyList = activeFaculty;
                    populateTermCombo(working);
                    populateFacultyCombo();
                    rememberSelection();
                    if (matrix != null) {
                        applyMatrix(matrix);
                    } else {
                        clearGrid();
                    }
                },
                msg -> JOptionPane.showMessageDialog(this, msg, "Availability", JOptionPane.WARNING_MESSAGE),
                () -> setControlsEnabled(true));
    }

    private void populateTermCombo(AcademicTerm working) {
        suppressComboEvents = true;
        DefaultComboBoxModel<TermItem> model = new DefaultComboBoxModel<>();
        for (AcademicTerm t : terms) {
            model.addElement(new TermItem(
                    t.getId(),
                    t.getAcademicYear() + " — " + t.getTermName() + " (" + t.getStatus() + ")"));
        }
        termCombo.setModel(model);
        Long target = working == null ? null : working.getId();
        for (int i = 0; i < model.getSize(); i++) {
            if (target != null && model.getElementAt(i).id() == target) {
                termCombo.setSelectedIndex(i);
                break;
            }
        }
        suppressComboEvents = false;
    }

    private void populateFacultyCombo() {
        suppressComboEvents = true;
        DefaultComboBoxModel<FacultyItem> model = new DefaultComboBoxModel<>();
        for (Faculty f : facultyList) {
            model.addElement(new FacultyItem(f.getId(), f.getFacultyCode() + " — " + f.getFullName()));
        }
        facultyCombo.setModel(model);
        if (model.getSize() > 0) {
            facultyCombo.setSelectedIndex(0);
        }
        suppressComboEvents = false;
    }

    private void onTermChanged() {
        if (suppressComboEvents) {
            return;
        }
        if (!confirmDiscardIfDirty()) {
            restoreComboSelection(termCombo, lastCommittedTermId);
            return;
        }
        rememberSelection();
        loadMatrix();
    }

    private void onFacultyChanged() {
        if (suppressComboEvents) {
            return;
        }
        if (!confirmDiscardIfDirty()) {
            restoreComboSelection(facultyCombo, lastCommittedFacultyId);
            return;
        }
        rememberSelection();
        loadMatrix();
    }

    private void rememberSelection() {
        TermItem term = (TermItem) termCombo.getSelectedItem();
        FacultyItem faculty = (FacultyItem) facultyCombo.getSelectedItem();
        lastCommittedTermId = term == null ? null : term.id();
        lastCommittedFacultyId = faculty == null ? null : faculty.id();
    }

    private void restoreComboSelection(JComboBox<?> combo, Long id) {
        if (id == null) {
            return;
        }
        suppressComboEvents = true;
        for (int i = 0; i < combo.getItemCount(); i++) {
            Object item = combo.getItemAt(i);
            long itemId = item instanceof TermItem t
                    ? t.id()
                    : item instanceof FacultyItem f ? f.id() : -1L;
            if (itemId == id) {
                combo.setSelectedIndex(i);
                break;
            }
        }
        suppressComboEvents = false;
    }

    private boolean confirmDiscardIfDirty() {
        return confirmDiscardUnsavedChanges();
    }

    @Override
    public boolean hasUnsavedChanges() {
        return isDirty();
    }

    @Override
    public boolean confirmDiscardUnsavedChanges() {
        if (!isDirty()) {
            return true;
        }
        boolean ok = ConfirmationDialog.confirm(
                SwingUtilities.getWindowAncestor(this),
                "Discard unsaved changes?",
                "You have unsaved availability edits. Continue and discard them?");
        if (ok) {
            desiredChanges.clear();
            updateDirtyLabel();
            gridModel.fireTableDataChanged();
        }
        return ok;
    }

    private void loadMatrix() {
        TermItem term = (TermItem) termCombo.getSelectedItem();
        FacultyItem faculty = (FacultyItem) facultyCombo.getSelectedItem();
        if (term == null || faculty == null) {
            clearGrid();
            return;
        }
        long requestId = matrixRequestId.incrementAndGet();
        long termId = term.id();
        long facultyId = faculty.id();
        setControlsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    AvailabilityMatrix matrix = services.availability().loadMatrix(termId, facultyId);
                    return new Object[] {matrix, requestId};
                },
                result -> {
                    long completedId = (Long) result[1];
                    if (completedId != matrixRequestId.get()) {
                        return;
                    }
                    applyMatrix((AvailabilityMatrix) result[0]);
                    rememberSelection();
                },
                msg -> JOptionPane.showMessageDialog(this, msg, "Availability", JOptionPane.WARNING_MESSAGE),
                () -> setControlsEnabled(true));
    }

    private void applyMatrix(AvailabilityMatrix matrix) {
        desiredChanges.clear();
        baseline.clear();
        blueprint = AvailabilityGridSupport.fromMatrix(matrix);
        baseline.putAll(blueprint.cellsBySlotId());
        termReadOnly = isSelectedTermClosed();
        readOnlyLabel.setText(termReadOnly ? "CLOSED term — read-only" : " ");
        gridModel.fireTableStructureChanged();
        resizeColumns(blueprint.periodCount());
        gridModel.fireTableDataChanged();
        updateDirtyLabel();
    }

    private boolean isSelectedTermClosed() {
        TermItem selected = (TermItem) termCombo.getSelectedItem();
        if (selected == null) {
            return false;
        }
        for (AcademicTerm term : terms) {
            if (term.getId() == selected.id()) {
                return term.getStatus() == TermStatus.CLOSED;
            }
        }
        return false;
    }

    private void clearGrid() {
        desiredChanges.clear();
        baseline.clear();
        blueprint = AvailabilityGridSupport.fromSlots(List.of(), Map.of());
        termReadOnly = false;
        readOnlyLabel.setText(" ");
        gridModel.fireTableStructureChanged();
        updateDirtyLabel();
    }

    private void resizeColumns(int periodColumns) {
        TableColumnModel cols = grid.getColumnModel();
        if (cols.getColumnCount() > 0) {
            cols.getColumn(0).setPreferredWidth(56);
            cols.getColumn(0).setMinWidth(48);
        }
        for (int i = 1; i < cols.getColumnCount(); i++) {
            cols.getColumn(i).setPreferredWidth(118);
            cols.getColumn(i).setMinWidth(96);
        }
        if (periodColumns > 0) {
            grid.getTableHeader().setPreferredSize(
                    new java.awt.Dimension(grid.getPreferredSize().width, 36));
        }
    }

    private void save() {
        TermItem term = (TermItem) termCombo.getSelectedItem();
        FacultyItem faculty = (FacultyItem) facultyCombo.getSelectedItem();
        if (term == null || faculty == null || !isDirty() || termReadOnly) {
            return;
        }
        Map<Long, Boolean> payload = new LinkedHashMap<>(desiredChanges);
        setControlsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    services.availability().saveChanges(term.id(), faculty.id(), payload);
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    loadMatrix();
                },
                msg -> JOptionPane.showMessageDialog(this, msg, "Availability", JOptionPane.WARNING_MESSAGE),
                () -> setControlsEnabled(true));
    }

    private void discard() {
        if (!isDirty()) {
            return;
        }
        if (!ConfirmationDialog.confirm(
                SwingUtilities.getWindowAncestor(this),
                "Discard changes",
                "Discard all unsaved availability edits?")) {
            return;
        }
        desiredChanges.clear();
        gridModel.fireTableDataChanged();
        updateDirtyLabel();
    }

    private boolean isDirty() {
        return !desiredChanges.isEmpty();
    }

    private void updateDirtyLabel() {
        dirtyLabel.setText(isDirty() ? "Unsaved changes" : " ");
        saveButton.setEnabled(!termReadOnly && isDirty() && termCombo.isEnabled());
        discardButton.setEnabled(isDirty() && termCombo.isEnabled());
    }

    private void setControlsEnabled(boolean enabled) {
        termCombo.setEnabled(enabled);
        facultyCombo.setEnabled(enabled);
        refreshButton.setEnabled(enabled);
        grid.setEnabled(enabled && !termReadOnly);
        saveButton.setEnabled(enabled && !termReadOnly && isDirty());
        discardButton.setEnabled(enabled && isDirty());
    }

    private AvailabilityCell effectiveCell(long slotId) {
        if (desiredChanges.containsKey(slotId)) {
            return Boolean.TRUE.equals(desiredChanges.get(slotId))
                    ? AvailabilityCell.AVAILABLE
                    : AvailabilityCell.UNAVAILABLE;
        }
        return baseline.getOrDefault(slotId, AvailabilityCell.MISSING);
    }

    private void cycleSlot(long slotId) {
        if (termReadOnly) {
            return;
        }
        AvailabilityCell current = effectiveCell(slotId);
        AvailabilityCell next = switch (current) {
            case MISSING -> AvailabilityCell.AVAILABLE;
            case AVAILABLE -> AvailabilityCell.UNAVAILABLE;
            case UNAVAILABLE -> AvailabilityCell.MISSING;
            default -> AvailabilityCell.MISSING;
        };
        AvailabilityCell base = baseline.getOrDefault(slotId, AvailabilityCell.MISSING);
        if (next == base) {
            desiredChanges.remove(slotId);
        } else if (next == AvailabilityCell.AVAILABLE) {
            desiredChanges.put(slotId, Boolean.TRUE);
        } else if (next == AvailabilityCell.UNAVAILABLE) {
            desiredChanges.put(slotId, Boolean.FALSE);
        } else if (base == AvailabilityCell.AVAILABLE) {
            desiredChanges.put(slotId, Boolean.FALSE);
        } else {
            desiredChanges.remove(slotId);
        }
        updateDirtyLabel();
    }

    private static JPanel labeled(String label, java.awt.Component field) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        panel.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(UiTheme.font(12, Font.PLAIN));
        l.setForeground(UiTheme.TEXT_SECONDARY);
        panel.add(l);
        panel.add(field);
        return panel;
    }

    private record TermItem(long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record FacultyItem(long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private final class GridModel extends AbstractTableModel {
        void cycleCell(int row, int col) {
            int weekday = row + 1;
            if (col <= 0 || col > blueprint.periodCount()) {
                return;
            }
            int period = blueprint.periodColumns().get(col - 1).periodNumber();
            Long slotId = blueprint.slotIdAt(weekday, period);
            if (slotId == null) {
                return;
            }
            cycleSlot(slotId);
            fireTableCellUpdated(row, col);
        }

        @Override
        public int getRowCount() {
            return 5;
        }

        @Override
        public int getColumnCount() {
            // Defensive: JTable may query the model during construction.
            return blueprint == null ? 1 : blueprint.columnCount();
        }

        @Override
        public String getColumnName(int column) {
            if (column == 0 || blueprint == null) {
                return column == 0 ? "Day" : "";
            }
            return blueprint.periodColumns().get(column - 1).header();
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            if (columnIndex == 0) {
                return WEEKDAY_LABELS[rowIndex + 1];
            }
            int weekday = rowIndex + 1;
            int period = blueprint.periodColumns().get(columnIndex - 1).periodNumber();
            Long slotId = blueprint.slotIdAt(weekday, period);
            if (slotId == null) {
                return "—";
            }
            AvailabilityCell cell = effectiveCell(slotId);
            return switch (cell) {
                case AVAILABLE -> "A";
                case UNAVAILABLE -> "U";
                case MISSING -> "M";
                default -> "—";
            };
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return false;
        }
    }

    private final class AvailabilityRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(column == 0 ? LEFT : CENTER);
            String text = value == null ? "" : value.toString();
            if (column == 0) {
                setToolTipText(text);
            } else if ("—".equals(text)) {
                setToolTipText("No teaching slot for this day/period");
            } else {
                AvailabilityCell meaning = switch (text) {
                    case "A" -> AvailabilityCell.AVAILABLE;
                    case "U" -> AvailabilityCell.UNAVAILABLE;
                    case "M" -> AvailabilityCell.MISSING;
                    default -> AvailabilityCell.NOT_APPLICABLE;
                };
                setToolTipText(switch (meaning) {
                    case AVAILABLE -> "Available";
                    case UNAVAILABLE -> "Unavailable (explicit)";
                    case MISSING -> "No availability row (treated as unavailable)";
                    default -> "Not applicable";
                });
            }
            if (!isSelected && column > 0) {
                setForeground(switch (text) {
                    case "A" -> UiTheme.SUCCESS;
                    case "U" -> UiTheme.ERROR;
                    case "M" -> UiTheme.TEXT_SECONDARY;
                    default -> UiTheme.TEXT_PRIMARY;
                });
            }
            return c;
        }
    }
}
