package com.smartslot.ui.shell;

import com.smartslot.config.AppConfig;
import com.smartslot.ui.components.ApplicationHeader;
import com.smartslot.ui.components.ConfirmationDialog;
import com.smartslot.ui.components.ModulePlaceholderPanel;
import com.smartslot.ui.components.SidebarItem;
import com.smartslot.ui.components.StatusIndicator;
import com.smartslot.ui.scheduling.ConflictAnalysisPanel;
import com.smartslot.ui.support.NestedScrollSupport;
import com.smartslot.ui.support.UnsavedChangesGuard;
import com.smartslot.ui.support.ViewportWidthPanel;
import com.smartslot.ui.support.VisibleCardPanel;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Toolkit;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Authenticated application shell with sidebar navigation. EDT only.
 */
public final class MainShellFrame extends JFrame {

  public static final String MODULE_DASHBOARD = "dashboard";
  public static final String MODULE_TERMS = "terms";
  public static final String MODULE_DEPARTMENTS = "departments";
  public static final String MODULE_FACULTY = "faculty";
  public static final String MODULE_SUBJECTS = "subjects";
  public static final String MODULE_BATCHES = "batches";
  public static final String MODULE_ROOMS = "rooms";
  public static final String MODULE_TIMESLOTS = "timeslots";
  public static final String MODULE_QUALIFICATIONS = "qualifications";
  public static final String MODULE_AVAILABILITY = "availability";
  public static final String MODULE_TEACHING_REQ = "teaching_requirements";
  public static final String MODULE_TIMETABLES = "timetables";
  public static final String MODULE_CONFLICTS = "conflicts";
  public static final String MODULE_LEAVES = "leaves";
  public static final String MODULE_SUBSTITUTIONS = "substitutions";
  public static final String MODULE_REPORTS = "reports";
  public static final String MODULE_LOGOUT = "logout";

  private final ApplicationHeader header;
  private final VisibleCardPanel workspace;
  private final Map<String, JPanel> workspaceCards = new LinkedHashMap<>();
  private final List<SidebarItem> navItems = new ArrayList<>();
  private final StatusIndicator dbStatus;
  private final JLabel statusMessage;
  private final JLabel versionLabel;
  private final Runnable onLogout;
  private final Runnable onRefreshDashboard;
  private final Runnable onExitApplication;
  private final Map<String, JPanel> phase4Modules;
  private Supplier<JPanel> dashboardSupplier;
  private DashboardHost dashboardHost;
  private String currentModuleKey = MODULE_DASHBOARD;
  /** Primary workspace scroll — module entry resets this, not nested data scrolls alone. */
  private JScrollPane workspaceScroll;
  private int workspaceScrollResetCountForTest;

  public MainShellFrame(
      String displayName,
      Runnable onLogout,
      Runnable onRefreshDashboard,
      Supplier<JPanel> dashboardContentSupplier) {
    this(displayName, onLogout, onRefreshDashboard, dashboardContentSupplier, Map.of(), null);
  }

  public MainShellFrame(
      String displayName,
      Runnable onLogout,
      Runnable onRefreshDashboard,
      Supplier<JPanel> dashboardContentSupplier,
      Map<String, JPanel> phase4Modules) {
    this(displayName, onLogout, onRefreshDashboard, dashboardContentSupplier, phase4Modules, null);
  }

  public MainShellFrame(
      String displayName,
      Runnable onLogout,
      Runnable onRefreshDashboard,
      Supplier<JPanel> dashboardContentSupplier,
      Map<String, JPanel> phase4Modules,
      Runnable onExitApplication) {
    super(AppConfig.APP_NAME);
    this.onLogout = Objects.requireNonNull(onLogout, "onLogout");
    this.onRefreshDashboard =
        Objects.requireNonNull(onRefreshDashboard, "onRefreshDashboard");
    this.dashboardSupplier =
        Objects.requireNonNull(dashboardContentSupplier, "dashboardContentSupplier");
    this.phase4Modules = phase4Modules == null ? Map.of() : Map.copyOf(phase4Modules);
    this.onExitApplication = onExitApplication;

    setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
    constrainSize(1366, 850);
    setLocationRelativeTo(null);

    workspace = new VisibleCardPanel();
    workspace.setBackground(UiTheme.WORKSPACE_BG);
    workspace.setOpaque(true);
    workspace.setBorder(new EmptyBorder(0, 0, 0, 0));

    header =
        new ApplicationHeader(
            displayName,
            () -> {
              onRefreshDashboard.run();
              refreshDashboardPanel();
            },
            this::confirmLogout);
    header.setDateText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));

    dbStatus = new StatusIndicator("Database", StatusIndicator.State.UNKNOWN);
    statusMessage = new JLabel("Ready");
    statusMessage.setFont(UiTheme.font(12, Font.PLAIN));
    statusMessage.setForeground(UiTheme.TEXT_SECONDARY);

    versionLabel = new JLabel(AppConfig.APP_VERSION);
    versionLabel.setFont(UiTheme.font(11, Font.PLAIN));
    versionLabel.setForeground(UiTheme.TEXT_SECONDARY);

    JPanel sidebar = buildSidebar();
    registerWorkspaceCards();
    workspace.showCard(MODULE_DASHBOARD);
    selectNavItem(MODULE_DASHBOARD);

    setContentPane(buildRoot(sidebar));
    addWindowListener(
        new java.awt.event.WindowAdapter() {
          @Override
          public void windowClosing(java.awt.event.WindowEvent e) {
            confirmExit();
          }
        });
  }

  private JPanel buildRoot(JPanel sidebar) {
    JPanel root = new JPanel(new BorderLayout());
    root.add(header, BorderLayout.NORTH);

    JPanel center = new JPanel(new BorderLayout());
    center.setBackground(UiTheme.WORKSPACE_BG);
    center.add(sidebar, BorderLayout.WEST);
    center.add(
        wrapWorkspace(workspace), BorderLayout.CENTER);

    root.add(center, BorderLayout.CENTER);
    root.add(buildStatusBar(), BorderLayout.SOUTH);
    return root;
  }

  private JScrollPane wrapWorkspace(JPanel workspacePanel) {
    ViewportWidthPanel pad = new ViewportWidthPanel();
    pad.setBorder(new EmptyBorder(0, 0, 0, 0));
    pad.add(workspacePanel, BorderLayout.CENTER);
    workspaceScroll = new JScrollPane(
        pad,
        JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
        JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    workspaceScroll.putClientProperty("smartslot.primaryWorkspaceScroll", Boolean.TRUE);
    NestedScrollSupport.configurePrimary(workspaceScroll);
    return workspaceScroll;
  }

  private JPanel buildStatusBar() {
    JPanel bar = new JPanel(new BorderLayout());
    bar.setBackground(UiTheme.CARD_BG);
    bar.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
            new EmptyBorder(6, 16, 6, 16)));

    JPanel left = new JPanel();
    left.setOpaque(false);
    javax.swing.BoxLayout box = new javax.swing.BoxLayout(left, javax.swing.BoxLayout.X_AXIS);
    left.setLayout(box);
    left.add(dbStatus);
    left.add(javax.swing.Box.createHorizontalStrut(12));
    left.add(statusMessage);

    bar.add(left, BorderLayout.WEST);
    bar.add(versionLabel, BorderLayout.EAST);
    return bar;
  }

  private JPanel buildSidebar() {
    JPanel side = new JPanel(new BorderLayout());
    side.setBackground(UiTheme.PRIMARY_NAVY);
    side.setPreferredSize(new Dimension(240, 0));
    side.setBorder(new EmptyBorder(12, 8, 12, 8));

    JPanel groups = new JPanel();
    groups.setOpaque(false);
    groups.setLayout(new javax.swing.BoxLayout(groups, javax.swing.BoxLayout.Y_AXIS));

    groups.add(navGroup("Overview", entry("Dashboard", MODULE_DASHBOARD)));
    groups.add(navGroup(
        "Academic",
        entry("Terms", MODULE_TERMS),
        entry("Departments", MODULE_DEPARTMENTS),
        entry("Faculty", MODULE_FACULTY),
        entry("Subjects", MODULE_SUBJECTS),
        entry("Batches", MODULE_BATCHES),
        entry("Rooms", MODULE_ROOMS),
        entry("Time slots", MODULE_TIMESLOTS)));
    groups.add(navGroup(
        "Scheduling config",
        entry("Qualifications", MODULE_QUALIFICATIONS),
        entry("Availability", MODULE_AVAILABILITY),
        entry("Teaching requirements", MODULE_TEACHING_REQ)));
    groups.add(navGroup(
        "Operations",
        entry("Timetables", MODULE_TIMETABLES),
        entry("Conflict analysis", MODULE_CONFLICTS),
        entry("Leaves", MODULE_LEAVES),
        entry("Substitutions", MODULE_SUBSTITUTIONS)));
    groups.add(navGroup(
        "Administration", entry("Reports", MODULE_REPORTS), entry("Logout", MODULE_LOGOUT)));

    JScrollPane scroll =
        new JScrollPane(
            groups,
            JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
            JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    scroll.setBorder(null);
    scroll.getViewport().setBackground(UiTheme.PRIMARY_NAVY);
    scroll.setOpaque(false);
    scroll.getViewport().setOpaque(false);
    scroll.getVerticalScrollBar().setUnitIncrement(16);
    scroll.putClientProperty("JScrollBar.showButtons", Boolean.FALSE);

    side.add(scroll, BorderLayout.CENTER);
    return side;
  }

  private record NavEntry(String label, String key) {}

  private NavEntry entry(String label, String key) {
    return new NavEntry(label, key);
  }

  private JPanel navGroup(String title, NavEntry... entries) {
    JPanel group = new JPanel();
    group.setOpaque(false);
    group.setLayout(new javax.swing.BoxLayout(group, javax.swing.BoxLayout.Y_AXIS));
    group.setBorder(new EmptyBorder(4, 2, 6, 2));
    group.setAlignmentX(LEFT_ALIGNMENT);

    JLabel heading = new JLabel(title.toUpperCase());
    heading.setFont(UiTheme.font(10, Font.BOLD));
    heading.setForeground(new java.awt.Color(0x94, 0xA3, 0xB8));
    heading.setBorder(new EmptyBorder(6, 10, 4, 8));
    heading.setAlignmentX(LEFT_ALIGNMENT);
    group.add(heading);

    for (NavEntry entry : entries) {
      SidebarItem item =
          new SidebarItem(
              entry.label(),
              entry.key(),
              e -> onNavSelected(entry.key()));
      item.setAlignmentX(LEFT_ALIGNMENT);
      navItems.add(item);
      group.add(item);
      group.add(javax.swing.Box.createVerticalStrut(2));
    }
    return group;
  }

  private void onNavSelected(String key) {
    if (MODULE_LOGOUT.equals(key)) {
      confirmLogout();
      return;
    }
    showModule(key);
    selectNavItem(key);
  }

  private void selectNavItem(String key) {
    for (SidebarItem item : navItems) {
      item.setSelected(Objects.equals(item.getModuleKey(), key));
    }
  }

  private void registerWorkspaceCards() {
    dashboardHost = new DashboardHost(dashboardSupplier.get());
    workspaceCards.put(MODULE_DASHBOARD, dashboardHost);

    putPhase4OrPlaceholder(
        MODULE_TERMS, "Academic Terms", "Manage academic term lifecycle and active term selection.");
    putPhase4OrPlaceholder(MODULE_DEPARTMENTS, "Departments", "Maintain department master records.");
    putPhase4OrPlaceholder(MODULE_FACULTY, "Faculty", "Faculty profiles and assignments.");
    putPhase4OrPlaceholder(MODULE_SUBJECTS, "Subjects", "Subject catalog and metadata.");
    putPhase4OrPlaceholder(MODULE_BATCHES, "Batches", "Student batches and sizes.");
    putPhase4OrPlaceholder(MODULE_ROOMS, "Rooms", "Rooms, capacities, and types.");
    putPhase4OrPlaceholder(MODULE_TIMESLOTS, "Time Slots", "Bell schedule and slot templates.");
    putPhase4OrPlaceholder(
        MODULE_QUALIFICATIONS, "Qualifications", "Faculty–subject qualification mapping.");
    putPhase4OrPlaceholder(MODULE_AVAILABILITY, "Availability", "Faculty availability windows.");
    putPhase4OrPlaceholder(
        MODULE_TEACHING_REQ, "Teaching Requirements", "Periods required per batch/subject.");
    putPhase4OrPlaceholder(
        MODULE_TIMETABLES, "Timetables", "Generate and publish timetables.");
    putPhase4OrPlaceholder(
        MODULE_CONFLICTS, "Conflict Analysis", "Explain conflicts and ranked repairs.");
    workspaceCards.put(
        MODULE_LEAVES, placeholder("Leaves", "Faculty leave requests.", "Phase 5/6"));
    workspaceCards.put(
        MODULE_SUBSTITUTIONS,
        placeholder("Substitutions", "Substitution planning and tracking.", "Phase 5/6"));
    workspaceCards.put(
        MODULE_REPORTS, placeholder("Reports", "Printable and export views.", "Phase 6"));

    for (Map.Entry<String, JPanel> e : workspaceCards.entrySet()) {
      workspace.addCard(e.getValue(), e.getKey());
    }
  }

  private void putPhase4OrPlaceholder(String key, String name, String description) {
    JPanel module = phase4Modules.get(key);
    workspaceCards.put(
        key, module != null ? module : placeholder(name, description, "Phase 4"));
  }

  private ModulePlaceholderPanel placeholder(String name, String description, String phase) {
    return new ModulePlaceholderPanel(name, description, phase, () -> showModule(MODULE_DASHBOARD));
  }

  public void showModule(String key) {
    String resolved = key == null ? MODULE_DASHBOARD : key;
    if (!workspaceCards.containsKey(resolved)) {
      resolved = MODULE_DASHBOARD;
    }
    if (!Objects.equals(currentModuleKey, resolved) && !confirmLeaveCurrentModule()) {
      selectNavItem(currentModuleKey);
      return;
    }
    currentModuleKey = resolved;
    workspace.showCard(resolved);
    selectNavItem(resolved);
    setStatus("Viewing: " + resolved.replace('_', ' '));
    resetModuleScroll(resolved);
    JPanel shown = workspaceCards.get(resolved);
    if (shown instanceof ConflictAnalysisPanel conflicts) {
      conflicts.refresh();
    }
  }

  private void resetModuleScroll(String moduleKey) {
    workspaceScrollResetCountForTest++;
    // Reset the shell viewport so module headings are not left clipped above the fold.
    if (workspaceScroll != null) {
      workspaceScroll.getVerticalScrollBar().setValue(0);
      workspaceScroll.getHorizontalScrollBar().setValue(0);
    }
    JPanel panel = workspaceCards.get(moduleKey);
    if (panel instanceof ModuleViewportAware aware) {
      aware.onModuleShown();
    }
  }

  int workspaceScrollResetCountForTest() {
    return workspaceScrollResetCountForTest;
  }

  int workspaceScrollValueForTest() {
    return workspaceScroll == null ? -1 : workspaceScroll.getVerticalScrollBar().getValue();
  }

  void showModuleForTest(String key) {
    showModule(key);
  }

  private boolean confirmLeaveCurrentModule() {
    JPanel current = workspaceCards.get(currentModuleKey);
    if (current instanceof UnsavedChangesGuard guard && guard.hasUnsavedChanges()) {
      return guard.confirmDiscardUnsavedChanges();
    }
    return true;
  }

  public void setStatus(String message) {
    statusMessage.setText(message == null ? "" : message);
  }

  public void setTermSummary(String summary) {
    header.setTermSummary(summary);
  }

  public void setDatabaseHealthy(boolean healthy, String detail) {
    dbStatus.setState(healthy ? StatusIndicator.State.OK : StatusIndicator.State.ERROR);
    dbStatus.setText(healthy ? "Connected" : "Unavailable");
    String tip = detail == null || detail.isBlank()
        ? (healthy ? "Database connection healthy" : "Database unavailable")
        : detail;
    dbStatus.setToolTipText(tip);
  }

  public void replaceDashboardSupplier(Supplier<JPanel> supplier) {
    this.dashboardSupplier = Objects.requireNonNull(supplier, "supplier");
    refreshDashboardPanel();
  }

  public void refreshDashboardPanel() {
    if (dashboardHost != null) {
      dashboardHost.setContent(dashboardSupplier.get());
    }
  }

  public JPanel getDashboardCard() {
    return dashboardHost != null ? dashboardHost.getContent() : null;
  }

  public void disposeShellSafely() {
    if (SwingUtilities.isEventDispatchThread()) {
      setVisible(false);
      dispose();
    } else {
      SwingUtilities.invokeLater(this::disposeShellSafely);
    }
  }

  private void confirmLogout() {
    boolean ok =
        ConfirmationDialog.confirm(
            this, "Sign out", "End your SmartSlot session and return to the login screen?");
    if (ok) {
      onLogout.run();
      disposeShellSafely();
    }
  }

  private void confirmExit() {
    boolean ok =
        ConfirmationDialog.confirm(
            this, "Exit SmartSlot", "Close SmartSlot and end this session?");
    if (!ok) {
      return;
    }
    if (onExitApplication != null) {
      onExitApplication.run();
    } else {
      onLogout.run();
      disposeShellSafely();
    }
  }

  private void constrainSize(int width, int height) {
    Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
    // Fit within available desktop (including 1366×768) without forcing an oversized minimum.
    int w = Math.min(width, Math.max(800, screen.width - 40));
    int h = Math.min(height, Math.max(560, screen.height - 60));
    w = Math.min(w, screen.width - 20);
    h = Math.min(h, screen.height - 40);
    setMinimumSize(new Dimension(Math.min(960, w), Math.min(600, h)));
    setSize(w, h);
  }

  private static final class DashboardHost extends JPanel {

    private JPanel content;

    DashboardHost(JPanel initial) {
      super(new BorderLayout());
      setOpaque(false);
      setContent(initial);
    }

    void setContent(JPanel panel) {
      if (content != null) {
        remove(content);
      }
      content = Objects.requireNonNull(panel, "panel");
      add(content, BorderLayout.CENTER);
      revalidate();
      repaint();
    }

    JPanel getContent() {
      return content;
    }
  }
}