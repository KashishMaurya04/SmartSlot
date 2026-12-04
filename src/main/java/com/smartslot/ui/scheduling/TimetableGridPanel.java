package com.smartslot.ui.scheduling;

import com.smartslot.dto.SchedulingSnapshot;
import com.smartslot.model.Batch;
import com.smartslot.model.Faculty;
import com.smartslot.model.Room;
import com.smartslot.model.Subject;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.TimetableEntry;
import com.smartslot.model.enums.RoomType;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.service.TimetableSchedulingService;
import com.smartslot.ui.support.ComboBoxLayoutSupport;
import com.smartslot.ui.support.NestedScrollSupport;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToolTip;
import javax.swing.SwingConstants;
import javax.swing.ToolTipManager;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Weekly timetable preview with batch / faculty / classroom / laboratory perspectives. */
public final class TimetableGridPanel extends JPanel {

    private enum ViewMode {
        BATCH("Batch view"),
        FACULTY("Faculty view"),
        CLASSROOM("Classroom view"),
        LABORATORY("Laboratory view");

        private final String label;

        ViewMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final DefaultTableModel model = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model) {
        @Override
        public JToolTip createToolTip() {
            JToolTip tip = super.createToolTip();
            tip.setFont(UiTheme.font(12, Font.PLAIN));
            return tip;
        }
    };
    private final JScrollPane scroll = new JScrollPane(table);
    private final JComboBox<ViewMode> viewCombo = new JComboBox<>(ViewMode.values());
    private final JComboBox<ResourceItem> resourceCombo = new JComboBox<>();
    private final JLabel statusLabel = new JLabel(" ");

    private SchedulingSnapshot snapshot;
    private List<CellAssignment> assignments = List.of();
    private Integer globalRequiredPeriods;
    private Integer globalScheduledPeriods;
    private Integer globalScheduledSessions;
    private String qualityText = "—";
    private int hardViolations;
    private boolean persistedView;

    public TimetableGridPanel() {
        super(new BorderLayout(0, 4));
        setOpaque(false);
        setBorder(new EmptyBorder(8, 0, 0, 0));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        JLabel title = new JLabel("Weekly timetable");
        title.setFont(UiTheme.font(13, Font.BOLD));
        filters.add(title);
        filters.add(viewCombo);
        filters.add(resourceCombo);
        statusLabel.setForeground(UiTheme.TEXT_SECONDARY);
        statusLabel.setFont(UiTheme.font(12, Font.PLAIN));
        statusLabel.setVerticalAlignment(SwingConstants.TOP);
        JPanel north = new JPanel(new BorderLayout(8, 4));
        north.setOpaque(false);
        north.add(filters, BorderLayout.NORTH);
        north.add(statusLabel, BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);

        table.setRowHeight(56);
        table.setFont(UiTheme.font(12, Font.PLAIN));
        table.setIntercellSpacing(new Dimension(1, 1));
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(true);
        table.setGridColor(UiTheme.BORDER);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setDefaultRenderer(Object.class, new MultilineCellRenderer());
        styleHeader(table.getTableHeader());
        ToolTipManager.sharedInstance().registerComponent(table);
        ComboBoxLayoutSupport.constrainWidth(viewCombo, 140);
        ComboBoxLayoutSupport.constrainWidth(resourceCombo, 220);
        NestedScrollSupport.installBoundaryPassthrough(scroll);
        scroll.setMinimumSize(new Dimension(320, 160));
        scroll.setPreferredSize(new Dimension(480, 260));
        add(scroll, BorderLayout.CENTER);

        viewCombo.addActionListener(e -> rebuildResourceChoices());
        resourceCombo.addActionListener(e -> renderGrid());
        setFiltersEnabled(false);
        showEmptyState("No timetable preview yet. Generate a timetable to see the weekly grid.");
    }

    public void setFiltersEnabled(boolean enabled) {
        viewCombo.setEnabled(enabled);
        resourceCombo.setEnabled(enabled);
    }

    private static void styleHeader(JTableHeader header) {
        header.setFont(UiTheme.font(12, Font.BOLD));
        header.setBackground(UiTheme.PRIMARY_NAVY);
        header.setForeground(Color.WHITE);
        header.setOpaque(true);
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                c.setBackground(UiTheme.PRIMARY_NAVY);
                c.setForeground(Color.WHITE);
                if (c instanceof JLabel label) {
                    label.setHorizontalAlignment(SwingConstants.CENTER);
                    label.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 0, 1, 1, UiTheme.BORDER),
                            BorderFactory.createEmptyBorder(6, 8, 6, 8)));
                }
                return c;
            }
        });
    }

    public void showResult(TimetableSchedulingService.PreparedRun prepared, SchedulingResult result) {
        if (prepared == null || result == null) {
            clearPreview("No timetable preview yet. Generate or compare algorithms to populate the weekly grid.");
            return;
        }
        this.snapshot = prepared.snapshot();
        this.persistedView = false;
        this.globalRequiredPeriods = result.metrics().requiredPeriods();
        this.globalScheduledPeriods = result.metrics().scheduledPeriods();
        this.globalScheduledSessions = result.metrics().scheduledSessions();
        this.qualityText = result.qualityScore() == null ? "—" : result.qualityScore().displayText();
        this.hardViolations = result.violations().size();
        this.assignments = fromLive(result.assignments());
        if (assignments.isEmpty()) {
            setFiltersEnabled(false);
            showEmptyState(
                    "No sessions were scheduled. Review readiness warnings and conflict analysis for unscheduled demand.");
            updateStatus(0);
            return;
        }
        setFiltersEnabled(true);
        rebuildResourceChoices();
        resetScroll();
    }

    public void showPersisted(
            SchedulingSnapshot snapshot,
            List<TimetableEntry> entries,
            String qualityDisplay,
            Integer scheduledSessions,
            int periodCount) {
        if (snapshot == null || entries == null) {
            clearPreview("Saved timetable could not be displayed.");
            return;
        }
        this.snapshot = snapshot;
        this.persistedView = true;
        this.globalRequiredPeriods = periodCount;
        this.globalScheduledPeriods = periodCount;
        this.globalScheduledSessions = scheduledSessions;
        this.qualityText = qualityDisplay == null ? "—" : qualityDisplay;
        this.hardViolations = 0;
        this.assignments = fromEntries(entries);
        if (assignments.isEmpty()) {
            setFiltersEnabled(false);
            showEmptyState("This saved timetable has no period entries.");
            updateStatus(0);
            return;
        }
        setFiltersEnabled(true);
        rebuildResourceChoices();
        resetScroll();
    }

    public void clearPreview(String message) {
        this.snapshot = null;
        this.assignments = List.of();
        this.globalRequiredPeriods = null;
        this.globalScheduledPeriods = null;
        this.globalScheduledSessions = null;
        this.persistedView = false;
        setFiltersEnabled(false);
        showEmptyState(message == null
                ? "No timetable preview yet."
                : message);
        resetScroll();
    }

    public void resetScroll() {
        // Adjust only this grid's scrollbars. Do not call scrollRectToVisible — that walks
        // ancestors and can hide the Generate Timetable heading above the shell viewport.
        scroll.getVerticalScrollBar().setValue(0);
        scroll.getHorizontalScrollBar().setValue(0);
    }

    private void showEmptyState(String message) {
        model.setRowCount(0);
        model.setColumnIdentifiers(new Object[] {"Preview"});
        model.addRow(new Object[] {new CellContent(message, message, CellKind.MESSAGE)});
        String waiting = persistedView ? "Saved timetable empty" : "Waiting for a generation result";
        statusLabel.setText("<html>" + escapeHtml(waiting) + "</html>");
        statusLabel.setToolTipText(waiting);
        setFiltersEnabled(false);
    }

    private void updateStatus(int filteredPeriods) {
        if (globalScheduledPeriods == null || globalRequiredPeriods == null) {
            statusLabel.setText(" ");
            statusLabel.setToolTipText(null);
            return;
        }
        String source = persistedView ? "Historical saved view" : "Live preview";
        String sessions = globalScheduledSessions == null
                ? ""
                : " · Global sessions " + globalScheduledSessions;
        String text = String.format(
                "%s — Global periods %d/%d%s · Selected-resource periods %d · Quality %s · Hard violations %d",
                source,
                globalScheduledPeriods,
                globalRequiredPeriods,
                sessions,
                filteredPeriods,
                qualityText,
                hardViolations);
        statusLabel.setText("<html><body style='width:100%%'>%s</body></html>".formatted(escapeHtml(text)));
        statusLabel.setToolTipText(text);
    }

    private static String escapeHtml(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void rebuildResourceChoices() {
        resourceCombo.removeAllItems();
        if (snapshot == null) {
            renderGrid();
            return;
        }
        ViewMode mode = (ViewMode) viewCombo.getSelectedItem();
        if (mode == null) {
            mode = ViewMode.BATCH;
        }
        switch (mode) {
            case BATCH -> {
                for (Batch b : snapshot.getActiveBatches()) {
                    resourceCombo.addItem(new ResourceItem(b.getId(), b.getCode() + " — " + b.getName(), null));
                }
            }
            case FACULTY -> {
                for (Faculty f : snapshot.getActiveFaculty()) {
                    resourceCombo.addItem(new ResourceItem(
                            f.getId(), f.getFacultyCode() + " — " + f.getFullName(), null));
                }
            }
            case CLASSROOM -> {
                for (Room r : snapshot.getActiveRooms()) {
                    if (r.getRoomType() == RoomType.CLASSROOM) {
                        resourceCombo.addItem(new ResourceItem(
                                r.getId(), r.getCode() + " — " + r.getName(), RoomType.CLASSROOM));
                    }
                }
            }
            case LABORATORY -> {
                for (Room r : snapshot.getActiveRooms()) {
                    if (r.getRoomType() == RoomType.LABORATORY) {
                        resourceCombo.addItem(new ResourceItem(
                                r.getId(), r.getCode() + " — " + r.getName(), RoomType.LABORATORY));
                    }
                }
            }
        }
        if (resourceCombo.getItemCount() > 0) {
            resourceCombo.setSelectedIndex(0);
        }
        renderGrid();
    }

    private void renderGrid() {
        model.setRowCount(0);
        model.setColumnCount(0);
        if (snapshot == null) {
            return;
        }
        List<TimeSlot> slots = snapshot.getOrderedTeachingSlots();
        Map<Integer, List<TimeSlot>> byDay = new TreeMap<>();
        for (TimeSlot s : slots) {
            byDay.computeIfAbsent(s.getWeekday(), k -> new ArrayList<>()).add(s);
        }
        List<Integer> days = new ArrayList<>(byDay.keySet());
        List<String> columns = new ArrayList<>();
        columns.add("Period");
        for (Integer day : days) {
            columns.add(weekdayLabel(day));
        }
        model.setColumnIdentifiers(columns.toArray());
        if (table.getColumnModel().getColumnCount() > 0) {
            table.getColumnModel().getColumn(0).setPreferredWidth(150);
            for (int c = 1; c < table.getColumnModel().getColumnCount(); c++) {
                table.getColumnModel().getColumn(c).setPreferredWidth(170);
            }
        }

        Map<Integer, Integer> maxPeriod = new HashMap<>();
        for (Map.Entry<Integer, List<TimeSlot>> e : byDay.entrySet()) {
            for (TimeSlot s : e.getValue()) {
                maxPeriod.merge(s.getPeriodNumber(), 1, Integer::sum);
            }
        }
        List<Integer> periods = maxPeriod.keySet().stream().sorted().toList();
        Map<Long, String> subjects = subjectLabels();
        Map<Long, String> subjectNames = subjectNames();
        Map<Long, String> faculty = facultyLabels();
        Map<Long, String> facultyNames = facultyNames();
        Map<Long, String> rooms = roomLabels();
        Map<Long, String> roomNames = roomNames();
        Map<Long, String> batches = batchLabels();
        Map<Long, RoomType> roomTypes = roomTypes();

        ResourceItem selected = (ResourceItem) resourceCombo.getSelectedItem();
        ViewMode mode = (ViewMode) viewCombo.getSelectedItem();
        if (mode == null) {
            mode = ViewMode.BATCH;
        }
        Long resourceId = selected == null ? null : selected.id();

        Map<String, List<CellAssignment>> cell = new HashMap<>();
        int filteredPeriods = 0;
        for (CellAssignment a : assignments) {
            if (!matches(mode, resourceId, a)) {
                continue;
            }
            for (TimeSlot slot : a.slots()) {
                String key = slot.getWeekday() + ":" + slot.getPeriodNumber();
                cell.computeIfAbsent(key, k -> new ArrayList<>()).add(a);
                filteredPeriods++;
            }
        }
        updateStatus(filteredPeriods);

        for (Integer period : periods) {
            Object[] row = new Object[columns.size()];
            TimeSlot sample = slots.stream()
                    .filter(s -> Objects.equals(s.getPeriodNumber(), period))
                    .findFirst()
                    .orElse(null);
            String periodLabel = sample == null
                    ? "P" + period
                    : "P" + period + "\n" + sample.getStartTime() + "–" + sample.getEndTime();
            row[0] = new CellContent(periodLabel, periodLabel.replace('\n', ' '), CellKind.PERIOD_LABEL);
            int col = 1;
            for (Integer day : days) {
                List<CellAssignment> list = cell.getOrDefault(day + ":" + period, List.of());
                if (list.isEmpty()) {
                    row[col++] = CellContent.empty();
                    continue;
                }
                StringBuilder display = new StringBuilder();
                StringBuilder tip = new StringBuilder();
                CellKind kind = CellKind.THEORY;
                for (CellAssignment a : list) {
                    if (!display.isEmpty()) {
                        display.append("\n");
                        tip.append("\n\n");
                    }
                    String subjCode = subjects.getOrDefault(a.subjectId(), "S" + a.subjectId());
                    String subjName = subjectNames.getOrDefault(a.subjectId(), subjCode);
                    String facCode = faculty.getOrDefault(a.facultyId(), "F" + a.facultyId());
                    String facName = facultyNames.getOrDefault(a.facultyId(), facCode);
                    String roomCode = rooms.getOrDefault(a.roomId(), "R" + a.roomId());
                    String roomName = roomNames.getOrDefault(a.roomId(), roomCode);
                    String batchCode = batches.getOrDefault(a.batchId(), "B" + a.batchId());
                    RoomType rt = roomTypes.get(a.roomId());
                    boolean lab = rt == RoomType.LABORATORY;
                    if (lab) {
                        kind = CellKind.LAB;
                    }
                    String typeTag = lab ? "LAB" : "THY";

                    display.append(subjCode).append(" [").append(typeTag).append("]");
                    if (mode != ViewMode.FACULTY) {
                        display.append("\n").append(facCode);
                    }
                    if (mode != ViewMode.CLASSROOM && mode != ViewMode.LABORATORY) {
                        display.append("\n").append(roomCode);
                    }
                    if (mode != ViewMode.BATCH) {
                        display.append("\n").append(batchCode);
                    }
                    if (a.slots().size() > 1) {
                        display.append("\n").append(a.slots().size()).append(" periods");
                    }

                    tip.append("Subject: ").append(subjCode).append(" — ").append(subjName)
                            .append("\nFaculty: ").append(facCode).append(" — ").append(facName)
                            .append("\nBatch: ").append(batchCode)
                            .append("\nRoom: ").append(roomCode).append(" — ").append(roomName)
                            .append("\nType: ").append(typeTag)
                            .append("\nPeriods in session: ").append(a.slots().size());
                }
                row[col++] = new CellContent(display.toString(), tip.toString(), kind);
            }
            model.addRow(row);
        }

        insertLunchHints(byDay);
    }

    private void insertLunchHints(Map<Integer, List<TimeSlot>> byDay) {
        Map<Integer, TimeSlot> periodSample = new LinkedHashMap<>();
        for (List<TimeSlot> daySlots : byDay.values()) {
            for (TimeSlot s : daySlots.stream()
                    .sorted(Comparator.comparingInt(TimeSlot::getPeriodNumber))
                    .toList()) {
                periodSample.putIfAbsent(s.getPeriodNumber(), s);
            }
        }
        List<Integer> ordered = new ArrayList<>(periodSample.keySet());
        for (int i = 0; i + 1 < ordered.size(); i++) {
            TimeSlot a = periodSample.get(ordered.get(i));
            TimeSlot b = periodSample.get(ordered.get(i + 1));
            if (a == null || b == null || a.getEndTime() == null || b.getStartTime() == null) {
                continue;
            }
            if (b.getPeriodNumber() == a.getPeriodNumber() + 1
                    && !a.getEndTime().equals(b.getStartTime())) {
                int insertAt = -1;
                for (int r = 0; r < model.getRowCount(); r++) {
                    Object cell = model.getValueAt(r, 0);
                    if (cell != null && cell.toString().startsWith("P" + b.getPeriodNumber())) {
                        insertAt = r;
                        break;
                    }
                }
                if (insertAt >= 0) {
                    Object[] lunch = new Object[model.getColumnCount()];
                    lunch[0] = new CellContent(
                            "Lunch break\n" + a.getEndTime() + "–" + b.getStartTime(),
                            "Non-teaching lunch break",
                            CellKind.LUNCH);
                    for (int c = 1; c < lunch.length; c++) {
                        lunch[c] = CellContent.lunch();
                    }
                    model.insertRow(insertAt, lunch);
                }
                break;
            }
        }
    }

    private boolean matches(ViewMode mode, Long resourceId, CellAssignment a) {
        if (resourceId == null) {
            return true;
        }
        return switch (mode) {
            case BATCH -> Objects.equals(a.batchId(), resourceId);
            case FACULTY -> Objects.equals(a.facultyId(), resourceId);
            case CLASSROOM, LABORATORY -> Objects.equals(a.roomId(), resourceId);
        };
    }

    private Map<Long, String> subjectLabels() {
        Map<Long, String> map = new HashMap<>();
        for (Subject s : snapshot.getActiveSubjects()) {
            map.put(s.getId(), s.getCode());
        }
        return map;
    }

    private Map<Long, String> subjectNames() {
        Map<Long, String> map = new HashMap<>();
        for (Subject s : snapshot.getActiveSubjects()) {
            map.put(s.getId(), s.getName());
        }
        return map;
    }

    private Map<Long, String> facultyLabels() {
        Map<Long, String> map = new HashMap<>();
        for (Faculty f : snapshot.getActiveFaculty()) {
            map.put(f.getId(), f.getFacultyCode());
        }
        return map;
    }

    private Map<Long, String> facultyNames() {
        Map<Long, String> map = new HashMap<>();
        for (Faculty f : snapshot.getActiveFaculty()) {
            map.put(f.getId(), f.getFullName());
        }
        return map;
    }

    private Map<Long, String> roomLabels() {
        Map<Long, String> map = new HashMap<>();
        for (Room r : snapshot.getActiveRooms()) {
            map.put(r.getId(), r.getCode());
        }
        return map;
    }

    private Map<Long, String> roomNames() {
        Map<Long, String> map = new HashMap<>();
        for (Room r : snapshot.getActiveRooms()) {
            map.put(r.getId(), r.getName());
        }
        return map;
    }

    private Map<Long, RoomType> roomTypes() {
        Map<Long, RoomType> map = new HashMap<>();
        for (Room r : snapshot.getActiveRooms()) {
            map.put(r.getId(), r.getRoomType());
        }
        return map;
    }

    private Map<Long, String> batchLabels() {
        Map<Long, String> map = new HashMap<>();
        for (Batch b : snapshot.getActiveBatches()) {
            map.put(b.getId(), b.getCode());
        }
        return map;
    }

    private static String weekdayLabel(int weekday) {
        return switch (weekday) {
            case 1 -> "Mon";
            case 2 -> "Tue";
            case 3 -> "Wed";
            case 4 -> "Thu";
            case 5 -> "Fri";
            case 6 -> "Sat";
            case 7 -> "Sun";
            default -> "D" + weekday;
        };
    }

    private static List<CellAssignment> fromLive(List<ScheduledAssignment> live) {
        List<CellAssignment> out = new ArrayList<>();
        for (ScheduledAssignment a : live) {
            out.add(new CellAssignment(
                    a.occurrence().batchId(),
                    a.occurrence().subjectId(),
                    a.facultyId(),
                    a.roomId(),
                    List.copyOf(a.slots())));
        }
        return List.copyOf(out);
    }

    private List<CellAssignment> fromEntries(List<TimetableEntry> entries) {
        Map<String, List<TimetableEntry>> groups = new LinkedHashMap<>();
        for (TimetableEntry e : entries) {
            String key = e.getSessionGroupId() == null || e.getSessionGroupId().isBlank()
                    ? "solo-" + e.getId()
                    : e.getSessionGroupId();
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(e);
        }
        Map<Long, TimeSlot> slotsById = new HashMap<>();
        for (TimeSlot s : snapshot.getOrderedTeachingSlots()) {
            slotsById.put(s.getId(), s);
        }
        List<CellAssignment> out = new ArrayList<>();
        for (List<TimetableEntry> group : groups.values()) {
            group.sort(Comparator.comparingInt(TimetableEntry::getPeriodOffset));
            TimetableEntry head = group.get(0);
            List<TimeSlot> slots = new ArrayList<>();
            for (TimetableEntry e : group) {
                TimeSlot slot = slotsById.get(e.getTimeSlotId());
                if (slot != null) {
                    slots.add(slot);
                }
            }
            if (!slots.isEmpty()) {
                out.add(new CellAssignment(
                        head.getBatchId(),
                        head.getSubjectId(),
                        head.getFacultyId(),
                        head.getRoomId(),
                        List.copyOf(slots)));
            }
        }
        return List.copyOf(out);
    }

    private record ResourceItem(long id, String label, RoomType roomType) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record CellAssignment(
            Long batchId, Long subjectId, Long facultyId, Long roomId, List<TimeSlot> slots) {
    }

    private enum CellKind {
        EMPTY,
        THEORY,
        LAB,
        LUNCH,
        PERIOD_LABEL,
        MESSAGE
    }

    private record CellContent(String text, String tooltip, CellKind kind) {
        static CellContent empty() {
            return new CellContent("", "", CellKind.EMPTY);
        }

        static CellContent lunch() {
            return new CellContent("Lunch [BREAK]", "Non-teaching lunch break", CellKind.LUNCH);
        }

        @Override
        public String toString() {
            return text;
        }
    }

    private static final class MultilineCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (c instanceof JLabel label) {
                label.setVerticalAlignment(JLabel.TOP);
                label.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 1, UiTheme.BORDER),
                        BorderFactory.createEmptyBorder(4, 6, 4, 6)));
                CellKind kind = CellKind.EMPTY;
                if (value instanceof CellContent content) {
                    kind = content.kind();
                    label.setText("<html>" + escape(content.text()).replace("\n", "<br>") + "</html>");
                    label.setToolTipText(content.tooltip().isBlank() ? null : content.tooltip());
                } else if (value != null) {
                    String text = value.toString();
                    label.setText("<html>" + escape(text).replace("\n", "<br>") + "</html>");
                    label.setToolTipText(text.contains("\n") ? text : null);
                    kind = column == 0 ? CellKind.PERIOD_LABEL : CellKind.MESSAGE;
                } else {
                    label.setText("");
                    label.setToolTipText(null);
                }
                if (!isSelected) {
                    applyKindColors(label, kind);
                } else {
                    label.setForeground(table.getSelectionForeground());
                    label.setBackground(table.getSelectionBackground());
                }
            }
            return c;
        }

        private static void applyKindColors(JLabel label, CellKind kind) {
            label.setOpaque(true);
            switch (kind) {
                case THEORY -> {
                    label.setBackground(UiTheme.CELL_THEORY);
                    label.setForeground(UiTheme.TEXT_PRIMARY);
                }
                case LAB -> {
                    label.setBackground(UiTheme.CELL_LAB);
                    label.setForeground(UiTheme.TEXT_PRIMARY);
                }
                case LUNCH -> {
                    label.setBackground(UiTheme.CELL_LUNCH);
                    label.setForeground(UiTheme.TEXT_PRIMARY);
                }
                case PERIOD_LABEL -> {
                    label.setBackground(UiTheme.WORKSPACE_BG);
                    label.setForeground(UiTheme.TEXT_PRIMARY);
                }
                case MESSAGE -> {
                    label.setBackground(UiTheme.CARD_BG);
                    label.setForeground(UiTheme.TEXT_SECONDARY);
                }
                case EMPTY -> {
                    label.setBackground(UiTheme.CELL_EMPTY);
                    label.setForeground(UiTheme.TEXT_SECONDARY);
                }
            }
        }

        private static String escape(String s) {
            return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }
}
