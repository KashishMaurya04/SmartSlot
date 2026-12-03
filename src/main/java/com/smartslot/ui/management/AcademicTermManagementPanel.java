package com.smartslot.ui.management;

import com.smartslot.app.AcademicServices;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.enums.TermStatus;
import com.smartslot.service.support.TermEditPolicy;
import com.smartslot.ui.components.FormField;
import com.smartslot.ui.components.SecondaryButton;
import com.smartslot.ui.support.AsyncUi;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public final class AcademicTermManagementPanel extends JPanel {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final AcademicServices services;
    private final Runnable onDataChanged;
    private final AtomicLong busy = new AtomicLong(0L);
    private final ManagementPagePanel page;
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    private final JLabel endedWarning = new JLabel(" ");
    private final SecondaryButton setWorkingButton = new SecondaryButton("Set as working term");

    public AcademicTermManagementPanel(AcademicServices services, Runnable onDataChanged) {
        super(new BorderLayout());
        this.services = services;
        this.onDataChanged = onDataChanged == null ? () -> {} : onDataChanged;
        setOpaque(false);
        page = new ManagementPagePanel(
                "Academic terms",
                "Manage term lifecycle, dates, and the administrator working term.",
                "No academic terms have been created yet.");
        page.getDeactivateButton().setVisible(false);
        page.bindTable(table, model);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateEndedWarning();
            }
        });
        endedWarning.setFont(UiTheme.font(12, Font.ITALIC));
        endedWarning.setForeground(UiTheme.TEXT_SECONDARY);
        JPanel extras = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        extras.setOpaque(false);
        extras.setBorder(new EmptyBorder(0, 16, 0, 16));
        extras.add(setWorkingButton);
        extras.add(endedWarning);
        page.getRefreshButton().addActionListener(e -> reload());
        page.getAddButton().addActionListener(e -> openDialog(null));
        page.getEditButton().addActionListener(e -> {
            int row = page.getSelectedModelRow();
            if (row >= 0) {
                openDialog(model.get(row));
            }
        });
        setWorkingButton.addActionListener(e -> selectWorkingTerm());
        add(extras, BorderLayout.NORTH);
        add(page, BorderLayout.CENTER);
        reload();
    }

    private void reload() {
        page.setActionsEnabled(false);
        setWorkingButton.setEnabled(false);
        page.showLoading();
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> services.academicTerms().listAll(),
                rows -> {
                    model.setRows(rows);
                    if (rows.isEmpty()) {
                        page.showEmpty();
                    } else {
                        page.showTable(rows::size);
                    }
                    updateEndedWarning();
                },
                page::showError,
                () -> {
                    page.setActionsEnabled(true);
                    setWorkingButton.setEnabled(true);
                });
    }

    private void updateEndedWarning() {
        int row = page.getSelectedModelRow();
        if (row < 0) {
            endedWarning.setText(" ");
            return;
        }
        AcademicTerm term = model.get(row);
        if (services.academicTerms().isCalendarEnded(term)) {
            endedWarning.setText("Calendar end date has passed for the selected term.");
            endedWarning.setForeground(UiTheme.WARNING);
        } else {
            endedWarning.setText(" ");
        }
    }

    private void selectWorkingTerm() {
        int row = page.getSelectedModelRow();
        if (row < 0) {
            return;
        }
        AcademicTerm term = model.get(row);
        Window owner = SwingUtilities.getWindowAncestor(this);
        page.setActionsEnabled(false);
        setWorkingButton.setEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    services.academicTerms().selectWorkingTerm(term.getId());
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    JOptionPane.showMessageDialog(
                            owner,
                            "Working term set to " + term.getAcademicYear() + " — " + term.getTermName() + ".",
                            "Academic term",
                            JOptionPane.INFORMATION_MESSAGE);
                },
                msg -> JOptionPane.showMessageDialog(owner, msg, "Academic term", JOptionPane.WARNING_MESSAGE),
                () -> {
                    page.setActionsEnabled(true);
                    setWorkingButton.setEnabled(true);
                });
    }

    private void openDialog(AcademicTerm existing) {
        if (existing != null && TermEditPolicy.isClosed(existing)) {
            JOptionPane.showMessageDialog(
                    SwingUtilities.getWindowAncestor(this),
                    "CLOSED terms are read-only.",
                    "Academic term",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        JTextField year = new JTextField(existing == null ? "" : existing.getAcademicYear());
        JTextField name = new JTextField(existing == null ? "" : existing.getTermName());
        JTextField start = new JTextField(
                existing == null ? "" : DATE_FMT.format(existing.getStartDate()));
        JTextField end = new JTextField(
                existing == null ? "" : DATE_FMT.format(existing.getEndDate()));
        JComboBox<TermStatus> status = new JComboBox<>(editableStatuses(existing));
        if (existing != null) {
            status.setSelectedItem(existing.getStatus());
        }
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.setBackground(UiTheme.CARD_BG);
        form.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        form.add(new FormField("Academic year", year));
        form.add(new FormField("Term name", name));
        form.add(new FormField("Start date (yyyy-MM-dd)", start));
        form.add(new FormField("End date (yyyy-MM-dd)", end));
        form.add(new FormField("Status", status));
        int result = JOptionPane.showConfirmDialog(
                owner,
                form,
                existing == null ? "Add academic term" : "Edit academic term",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        LocalDate startDate = parseDate(start.getText());
        LocalDate endDate = parseDate(end.getText());
        TermStatus termStatus = (TermStatus) status.getSelectedItem();
        page.setActionsEnabled(false);
        AsyncUi.run(
                services.sessionManager(),
                busy,
                () -> {
                    if (existing == null) {
                        services.academicTerms().create(
                                year.getText(), name.getText(), startDate, endDate, termStatus);
                    } else {
                        services.academicTerms().update(
                                existing.getId(), year.getText(), name.getText(), startDate, endDate, termStatus);
                    }
                    return null;
                },
                ignored -> {
                    onDataChanged.run();
                    reload();
                },
                msg -> JOptionPane.showMessageDialog(owner, msg, "Academic term", JOptionPane.WARNING_MESSAGE),
                () -> page.setActionsEnabled(true));
    }

    private static TermStatus[] editableStatuses(AcademicTerm existing) {
        if (existing != null && existing.getStatus() == TermStatus.CLOSED) {
            return new TermStatus[] {TermStatus.CLOSED};
        }
        return TermStatus.values();
    }

    private static LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text.trim(), DATE_FMT);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Date must be yyyy-MM-dd.");
        }
    }

    private static final class Model extends AbstractTableModel {
        private final String[] cols = {"Year", "Name", "Start", "End", "Status"};
        private List<AcademicTerm> rows = List.of();

        void setRows(List<AcademicTerm> rows) {
            this.rows = new ArrayList<>(rows);
            fireTableDataChanged();
        }

        AcademicTerm get(int row) {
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
            AcademicTerm t = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> t.getAcademicYear();
                case 1 -> t.getTermName();
                case 2 -> DATE_FMT.format(t.getStartDate());
                case 3 -> DATE_FMT.format(t.getEndDate());
                case 4 -> t.getStatus();
                default -> "";
            };
        }
    }
}