package com.smartslot.ui.management;

import com.smartslot.app.AcademicServices;
import com.smartslot.model.TimeSlot;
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
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public final class TimeSlotManagementPanel extends JPanel {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] WEEKDAYS = {"", "Mon", "Tue", "Wed", "Thu", "Fri"};

    private final AcademicServices services;
    private final Runnable onDataChanged;
    private final AtomicLong busy = new AtomicLong(0L);
    private final ManagementPagePanel page;
    private final Model model = new Model();
    private final JTable table = new JTable(model);

    public TimeSlotManagementPanel(AcademicServices services, Runnable onDataChanged) {
        super(new BorderLayout());
        this.services = services;
        this.onDataChanged = onDataChanged == null ? () -> {} : onDataChanged;
        setOpaque(false);
        page = new ManagementPagePanel(
                "Time slots",
                "Maintain bell schedule slots used for teaching and availability.",
                "No time slots match the current filters.");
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
                () -> services.timeSlots().listAllOrdered(),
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

    private void openDialog(TimeSlot existing) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JComboBox<Integer> weekday = new JComboBox<>(new Integer[] {1, 2, 3, 4, 5});
        if (existing != null) {
            weekday.setSelectedItem(existing.getWeekday());
        }
        JTextField period = new JTextField(existing == null ? "" : String.valueOf(existing.getPeriodNumber()));
        JTextField start = new JTextField(
                existing == null ? "09:00" : formatTime(existing.getStartTime()));
        JTextField end = new JTextField(
                existing == null ? "10:00" : formatTime(existing.getEndTime()));
        JCheckBox teaching = new JCheckBox("Teaching slot", existing == null || existing.isTeachingSlot());
        JCheckBox active = new JCheckBox("Active", existing == null || existing.isActive());
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.setBackground(UiTheme.CARD_BG);
        form.add(new FormField("Weekday (1=Mon … 5=Fri)", weekday));
        form.add(new FormField("Period", period));
        form.add(new FormField("Start (HH:mm)", start));
        form.add(new FormField("End (HH:mm)", end));
        form.add(teaching);
        form.add(active);
        int result = JOptionPane.showConfirmDialog(
                owner,
                form,
                existing == null ? "Add time slot" : "Edit time slot",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        int weekdayValue = (Integer) weekday.getSelectedItem();
        int periodValue = Integer.parseInt(period.getText().trim());
        LocalTime startTime = parseTime(start.getText());
        LocalTime endTime = parseTime(end.getText());
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    if (existing == null) {
                        services.timeSlots().create(
                                weekdayValue,
                                periodValue,
                                startTime,
                                endTime,
                                teaching.isSelected(),
                                active.isSelected());
                    } else {
                        services.timeSlots().update(
                                existing.getId(),
                                weekdayValue,
                                periodValue,
                                startTime,
                                endTime,
                                teaching.isSelected(),
                                active.isSelected());
                    }
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(owner, msg, "Time slot", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private void toggleActive() {
        int row = page.getSelectedModelRow();
        if (row < 0) {
            return;
        }
        TimeSlot slot = model.get(row);
        boolean next = !slot.isActive();
        String action = next ? "activate" : "deactivate";
        if (!ConfirmationDialog.confirm(
                SwingUtilities.getWindowAncestor(this),
                "Confirm " + action,
                "Are you sure you want to " + action + " weekday "
                        + WEEKDAYS[slot.getWeekday()] + " period " + slot.getPeriodNumber() + "?")) {
            return;
        }
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    services.timeSlots().setActive(slot.getId(), next);
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(this, msg, "Time slot", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private static String formatTime(LocalTime time) {
        return time == null ? "" : TIME_FMT.format(time);
    }

    private static LocalTime parseTime(String text) {
        try {
            return LocalTime.parse(text.trim(), TIME_FMT);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Time must be HH:mm.");
        }
    }

    private static final class Model extends AbstractTableModel {
        private final String[] cols = {"Weekday", "Period", "Start", "End", "Teaching", "Active"};
        private List<TimeSlot> rows = List.of();

        void setRows(List<TimeSlot> rows) {
            this.rows = new ArrayList<>(rows);
            fireTableDataChanged();
        }

        TimeSlot get(int row) {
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
            TimeSlot slot = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> WEEKDAYS[slot.getWeekday()];
                case 1 -> slot.getPeriodNumber();
                case 2 -> TIME_FMT.format(slot.getStartTime());
                case 3 -> TIME_FMT.format(slot.getEndTime());
                case 4 -> slot.isTeachingSlot() ? "Yes" : "No";
                case 5 -> slot.isActive() ? "Yes" : "No";
                default -> "";
            };
        }
    }
}