package com.smartslot.ui.dashboard;

import com.smartslot.ui.components.MetricCard;
import com.smartslot.ui.components.PrimaryButton;
import com.smartslot.ui.components.SectionHeader;
import com.smartslot.ui.components.StatusIndicator;
import com.smartslot.ui.theme.UiTheme;

import com.smartslot.ui.support.AdaptiveTableSupport;
import com.smartslot.ui.support.NestedScrollSupport;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Compact dashboard bound to {@link DashboardViewModel}. Call {@link #apply} on the EDT.
 */
public final class DashboardPanel extends JPanel {

  private static final int KPI_SLOTS = 8;

  private final List<MetricCard> kpiCards = new ArrayList<>();
  private final JPanel kpiGrid;
  private final JLabel termLabel;
  private final JLabel termWarning;
  private final StatusIndicator systemStatus;
  private final WeeklyDemandBarChart barChart;
  private final JLabel demandTotalLabel;
  private final DefaultTableModel demandTableModel;
  private final JTable demandTable;
  private final Consumer<String> navigationCallback;

  public DashboardPanel(Consumer<String> navigationCallback) {
    super(new BorderLayout(0, 10));
    this.navigationCallback = navigationCallback;
    setOpaque(false);
    setBorder(new EmptyBorder(12, 16, 12, 16));

    termLabel = new JLabel("—");
    termLabel.setFont(UiTheme.font(13, Font.BOLD));

    termWarning = new JLabel(" ");
    termWarning.setFont(UiTheme.font(11, Font.PLAIN));
    termWarning.setForeground(UiTheme.WARNING);

    systemStatus = new StatusIndicator("Database", StatusIndicator.State.UNKNOWN);
    barChart = new WeeklyDemandBarChart();
    demandTotalLabel = new JLabel("Total weekly periods: —");
    demandTotalLabel.setFont(UiTheme.font(12, Font.BOLD));

    demandTableModel =
        new DefaultTableModel(new Object[] {"Batch", "Periods / week"}, 0) {
          @Override
          public boolean isCellEditable(int row, int column) {
            return false;
          }
        };
    demandTable = new JTable(demandTableModel);
    demandTable.setFont(UiTheme.font(12, Font.PLAIN));
    demandTable.setRowHeight(22);
    demandTable.getTableHeader().setFont(UiTheme.font(11, Font.BOLD));
    demandTable.setFillsViewportHeight(false);

    kpiGrid = new JPanel(new GridLayout(2, 4, 8, 8));
    kpiGrid.setOpaque(false);
    for (int i = 0; i < KPI_SLOTS; i++) {
      MetricCard card = new MetricCard("—", "—", "");
      kpiCards.add(card);
      kpiGrid.add(card);
    }

    JPanel stack = new JPanel();
    stack.setOpaque(false);
    stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
    JPanel header = buildHeader();
    header.setAlignmentX(Component.LEFT_ALIGNMENT);
    header.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
    stack.add(header);
    stack.add(Box.createVerticalStrut(10));
    JPanel body = buildBody();
    body.setAlignmentX(Component.LEFT_ALIGNMENT);
    body.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
    stack.add(body);
    add(stack, BorderLayout.NORTH);
  }

  private JPanel buildHeader() {
    JPanel header = new JPanel(new BorderLayout(8, 4));
    header.setOpaque(false);

    SectionHeader title =
        new SectionHeader(
            "Dashboard", "Live academic scheduling readiness for the selected term.");

    JPanel termRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    termRow.setOpaque(false);
    termRow.add(termLabel);
    termRow.add(termWarning);

    JPanel west = new JPanel(new BorderLayout(0, 2));
    west.setOpaque(false);
    west.add(title, BorderLayout.NORTH);
    west.add(termRow, BorderLayout.SOUTH);

    header.add(west, BorderLayout.CENTER);
    header.add(systemStatus, BorderLayout.EAST);
    return header;
  }

  private JPanel buildBody() {
    JPanel body = new JPanel();
    body.setOpaque(false);
    body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

    kpiGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
    kpiGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
    body.add(kpiGrid);
    body.add(Box.createVerticalStrut(10));

    JPanel demand = new JPanel(new BorderLayout(12, 0));
    demand.setOpaque(true);
    demand.setBackground(UiTheme.CARD_BG);
    demand.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiTheme.BORDER),
            new EmptyBorder(10, 12, 10, 12)));
    demand.setAlignmentX(Component.LEFT_ALIGNMENT);
    demand.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

    JLabel demandTitle = new JLabel("Weekly teaching demand");
    demandTitle.setFont(UiTheme.font(13, Font.BOLD));

    JPanel demandHeader = new JPanel(new BorderLayout());
    demandHeader.setOpaque(false);
    demandHeader.setBorder(new EmptyBorder(0, 0, 6, 0));
    demandHeader.add(demandTitle, BorderLayout.WEST);
    demandHeader.add(demandTotalLabel, BorderLayout.EAST);

    JPanel chartTable = new JPanel(new GridLayout(1, 2, 12, 0));
    chartTable.setOpaque(false);
    barChart.setPreferredSize(new Dimension(320, 160));
    JScrollPane tableScroll = new JScrollPane(demandTable);
    NestedScrollSupport.installBoundaryPassthrough(tableScroll);
    AdaptiveTableSupport.apply(demandTable, tableScroll, 8,
        () -> AdaptiveTableSupport.maxVisibleRowsFor(tableScroll, demandTable, 8));
    chartTable.add(barChart);
    chartTable.add(tableScroll);

    demand.add(demandHeader, BorderLayout.NORTH);
    demand.add(chartTable, BorderLayout.CENTER);

    body.add(demand);
    body.add(Box.createVerticalStrut(8));
    JPanel actions = buildQuickActions();
    actions.setAlignmentX(Component.LEFT_ALIGNMENT);
    body.add(actions);
    return body;
  }

  private JPanel buildQuickActions() {
    JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    actions.setOpaque(false);
    actions.add(quickAction("Open Timetables", "timetables"));
    actions.add(quickAction("Conflict Analysis", "conflicts"));
    actions.add(quickAction("Master Data", "terms"));
    actions.add(quickAction("Reports", "reports"));
    return actions;
  }

  private PrimaryButton quickAction(String label, String moduleKey) {
    PrimaryButton button = new PrimaryButton(label);
    button.addActionListener(e -> navigationCallback.accept(moduleKey));
    return button;
  }

  public void apply(DashboardViewModel model) {
    termLabel.setText(model.getTermName() + "  ·  " + model.getTermStatusLabel());

    if (model.getEndedTermWarning() != null && !model.getEndedTermWarning().isBlank()) {
      termWarning.setText(model.getEndedTermWarning());
      termWarning.setVisible(true);
    } else {
      termWarning.setText(" ");
      termWarning.setVisible(false);
    }

    boolean healthy = model.isDatabaseHealthy();
    systemStatus.setText(healthy ? "Connected" : "Unavailable");
    systemStatus.setToolTipText(
        model.getSystemStatusText().isBlank()
            ? (healthy ? "Database healthy" : "Database unavailable")
            : model.getSystemStatusText());
    systemStatus.setState(healthy ? StatusIndicator.State.OK : StatusIndicator.State.ERROR);

    List<DashboardViewModel.Kpi> kpis = model.getKpis();
    for (int i = 0; i < kpiCards.size(); i++) {
      if (i < kpis.size()) {
        DashboardViewModel.Kpi k = kpis.get(i);
        kpiCards.get(i).setValues(k.getTitle(), k.getValue(), k.getSubtitle());
        kpiCards.get(i).setVisible(true);
      } else {
        kpiCards.get(i).setVisible(false);
      }
    }

    demandTableModel.setRowCount(0);
    List<DashboardViewModel.WeeklyDemandRow> rows = model.getWeeklyDemand();
    int total = 0;
    int maxPeriods = 0;
    for (DashboardViewModel.WeeklyDemandRow row : rows) {
      demandTableModel.addRow(new Object[] {row.getBatchCode(), row.getPeriods()});
      total += row.getPeriods();
      maxPeriods = Math.max(maxPeriods, row.getPeriods());
    }
    demandTotalLabel.setText("Total weekly periods: " + total);
    barChart.setData(rows, maxPeriods, total);
    revalidate();
  }

  /**
   * Compact Java2D bar chart: zero-based scale, gridlines, value labels, totals.
   */
  static final class WeeklyDemandBarChart extends JPanel {

    private List<DashboardViewModel.WeeklyDemandRow> rows = List.of();
    private int maxPeriods = 1;
    private int totalPeriods = 0;

    WeeklyDemandBarChart() {
      setOpaque(true);
      setBackground(UiTheme.CARD_BG);
    }

    void setData(List<DashboardViewModel.WeeklyDemandRow> rows, int maxPeriods, int totalPeriods) {
      this.rows = rows == null ? List.of() : List.copyOf(rows);
      this.maxPeriods = Math.max(1, maxPeriods);
      this.totalPeriods = Math.max(0, totalPeriods);
      revalidate();
      repaint();
    }

    @Override
    public Dimension getPreferredSize() {
      return new Dimension(320, 160);
    }

    @Override
    public Dimension getMinimumSize() {
      return new Dimension(200, 120);
    }

    @Override
    protected void paintComponent(Graphics g) {
      super.paintComponent(g);
      Graphics2D g2 = (Graphics2D) g.create();
      try {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int left = 28;
        int right = 8;
        int top = 18;
        int bottomPad = 28;
        int width = getWidth();
        int height = getHeight();
        int bottom = height - bottomPad;
        int chartHeight = Math.max(1, bottom - top);
        int chartWidth = Math.max(1, width - left - right);

        if (rows.isEmpty()) {
          g2.setColor(UiTheme.TEXT_SECONDARY);
          g2.setFont(UiTheme.font(12, Font.PLAIN));
          String msg = "No demand data";
          int sw = g2.getFontMetrics().stringWidth(msg);
          g2.drawString(msg, (width - sw) / 2, height / 2);
          return;
        }

        // Horizontal gridlines at 0%, 50%, 100% of max (zero-based).
        g2.setFont(UiTheme.font(9, Font.PLAIN));
        for (int step = 0; step <= 2; step++) {
          int value = (int) Math.round(maxPeriods * (step / 2.0));
          int y = bottom - (int) Math.round(chartHeight * (step / 2.0));
          g2.setColor(UiTheme.BORDER);
          g2.drawLine(left, y, width - right, y);
          g2.setColor(UiTheme.TEXT_SECONDARY);
          String axis = String.valueOf(value);
          int aw = g2.getFontMetrics().stringWidth(axis);
          g2.drawString(axis, left - aw - 4, y + 3);
        }

        int count = rows.size();
        int slotWidth = chartWidth / Math.max(count, 1);
        int barWidth = Math.max(14, (int) (slotWidth * 0.5));

        for (int i = 0; i < count; i++) {
          DashboardViewModel.WeeklyDemandRow row = rows.get(i);
          double ratio = row.getPeriods() / (double) maxPeriods;
          int barHeight = (int) Math.round(chartHeight * ratio);
          int cx = left + i * slotWidth + slotWidth / 2;
          int x = cx - barWidth / 2;
          int y = bottom - barHeight;

          g2.setColor(UiTheme.PRIMARY_BLUE);
          g2.fillRoundRect(x, Math.min(y, bottom - 1), barWidth, Math.max(barHeight, 1), 5, 5);

          // Value above bar
          g2.setColor(UiTheme.TEXT_PRIMARY);
          g2.setFont(UiTheme.font(10, Font.BOLD));
          String value = String.valueOf(row.getPeriods());
          int vw = g2.getFontMetrics().stringWidth(value);
          int valueY = Math.max(12, y - 4);
          g2.drawString(value, cx - vw / 2, valueY);

          // Batch label
          g2.setColor(UiTheme.TEXT_SECONDARY);
          g2.setFont(UiTheme.font(9, Font.PLAIN));
          String label = row.getBatchCode();
          int lw = g2.getFontMetrics().stringWidth(label);
          if (lw > slotWidth - 4) {
            while (label.length() > 3
                && g2.getFontMetrics().stringWidth(label + "…") > slotWidth - 4) {
              label = label.substring(0, label.length() - 1);
            }
            label = label + "…";
            lw = g2.getFontMetrics().stringWidth(label);
          }
          g2.drawString(label, cx - lw / 2, height - 8);
        }

        g2.setColor(UiTheme.TEXT_SECONDARY);
        g2.setFont(UiTheme.font(9, Font.PLAIN));
        g2.drawString("Total " + totalPeriods, left, 12);
      } finally {
        g2.dispose();
      }
    }
  }
}
