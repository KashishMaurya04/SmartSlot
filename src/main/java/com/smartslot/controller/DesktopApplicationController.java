package com.smartslot.controller;

import com.smartslot.app.ApplicationContext;
import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.dto.DashboardSnapshot;
import com.smartslot.exception.AuthenticationException;
import com.smartslot.exception.ConfigurationException;
import com.smartslot.security.PasswordHasher;
import com.smartslot.ui.auth.LoginFrame;
import com.smartslot.ui.dashboard.DashboardPanel;
import com.smartslot.ui.dashboard.DashboardViewModel;
import com.smartslot.ui.shell.MainShellFrame;
import com.smartslot.ui.theme.UiTheme;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Coordinates login ↔ shell lifecycle on the EDT with background JDBC/auth work.
 */
public final class DesktopApplicationController {

    private static final Logger log = LoggerFactory.getLogger(DesktopApplicationController.class);

    private final ApplicationContext context;
    private final AtomicReference<LoginFrame> loginFrame = new AtomicReference<>();
    private final AtomicReference<MainShellFrame> shellFrame = new AtomicReference<>();
    private final AtomicReference<DashboardPanel> dashboardPanel = new AtomicReference<>();
    private volatile long activeSessionGeneration;

    public DesktopApplicationController(ApplicationContext context) {
        this.context = context;
    }

    public void start() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::start);
            return;
        }
        UiTheme.applyFlatLafDefaults();
        showLogin();
    }

    private void showLogin() {
        MainShellFrame existingShell = shellFrame.getAndSet(null);
        if (existingShell != null) {
            existingShell.disposeShellSafely();
        }
        dashboardPanel.set(null);

        LoginFrame frame = new LoginFrame(new LoginFrame.LoginActions() {
            @Override
            public void authenticate(String username, char[] password, LoginFrame.LoginCallback callback) {
                new SwingWorker<AuthenticatedUser, Void>() {
                    @Override
                    protected AuthenticatedUser doInBackground() {
                        if (!context.isDatabaseConfigured()) {
                            throw new ConfigurationException(
                                    "Database configuration is incomplete. Set SMARTSLOT_DB_* environment variables.");
                        }
                        return context.getAuthenticationService().authenticate(username, password);
                    }

                    @Override
                    protected void done() {
                        try {
                            AuthenticatedUser user = get();
                            long generation = context.getSessionManager().establish(user);
                            activeSessionGeneration = generation;
                            callback.onSuccess();
                            openShell(user, generation);
                        } catch (Exception ex) {
                            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                            String message = cause instanceof AuthenticationException
                                    || cause instanceof ConfigurationException
                                    ? cause.getMessage()
                                    : AuthenticationServiceMessage.genericFailure(cause);
                            log.warn("Login failed: {}", message);
                            callback.onFailure(message);
                        } finally {
                            PasswordHasher.clear(password);
                        }
                    }
                }.execute();
            }

            @Override
            public void checkDatabaseStatus(LoginFrame.StatusCallback callback) {
                new SwingWorker<Status, Void>() {
                    @Override
                    protected Status doInBackground() {
                        if (!context.isDatabaseConfigured()) {
                            return new Status("Database credentials are not configured.", false);
                        }
                        try {
                            var health = context.getPersistenceFactory().getHealthCheck().check();
                            if (!health.isHealthy()) {
                                return new Status("Database unreachable or unhealthy.", false);
                            }
                            boolean hasAdmin = context.getAuthenticationService().hasAnyAdministrator();
                            String msg = hasAdmin
                                    ? "Connected to " + health.databaseName()
                                    : "Connected — no administrator account yet. Run AdminBootstrap.";
                            return new Status(msg, true);
                        } catch (Exception ex) {
                            return new Status("Database check failed.", false);
                        }
                    }

                    @Override
                    protected void done() {
                        try {
                            Status status = get();
                            callback.onResult(status.message(), status.healthy());
                        } catch (Exception ex) {
                            callback.onResult("Database check failed.", false);
                        }
                    }
                }.execute();
            }
        });
        loginFrame.set(frame);
        frame.setVisible(true);
        frame.refreshDatabaseStatus();
        frame.focusUsername();
    }

    private void openShell(AuthenticatedUser user, long generation) {
        LoginFrame login = loginFrame.getAndSet(null);
        if (login != null) {
            login.setVisible(false);
            login.dispose();
        }

        DashboardPanel panel = new DashboardPanel(key -> {
            MainShellFrame shell = shellFrame.get();
            if (shell != null) {
                shell.showModule(key);
            }
        });
        dashboardPanel.set(panel);

        MainShellFrame shell = new MainShellFrame(
                user.getDisplayName(),
                () -> logout(generation),
                () -> refreshDashboard(generation),
                dashboardPanel::get);
        shellFrame.set(shell);
        shell.setVisible(true);
        refreshDashboard(generation);
    }

    private void refreshDashboard(long generation) {
        new SwingWorker<DashboardSnapshot, Void>() {
            @Override
            protected DashboardSnapshot doInBackground() {
                return context.getDashboardService().loadDashboard();
            }

            @Override
            protected void done() {
                if (!context.getSessionManager().isCurrentGeneration(generation)
                        || !context.getSessionManager().isAuthenticated()) {
                    return;
                }
                MainShellFrame shell = shellFrame.get();
                DashboardPanel panel = dashboardPanel.get();
                if (shell == null || panel == null) {
                    return;
                }
                try {
                    DashboardSnapshot snapshot = get();
                    panel.apply(toViewModel(snapshot));
                    String term = snapshot.getTermName() == null
                            ? "No term selected"
                            : snapshot.getAcademicYear() + " · " + snapshot.getTermName();
                    shell.setTermSummary(term);
                    shell.setDatabaseHealthy(snapshot.isDatabaseHealthy(), snapshot.getDatabaseStatusMessage());
                    shell.setStatus(snapshot.isDatabaseHealthy()
                            ? "Dashboard refreshed"
                            : "Database unhealthy");
                } catch (Exception ex) {
                    shell.setDatabaseHealthy(false, "Dashboard refresh failed");
                    shell.setStatus("Dashboard refresh failed");
                    log.warn("Dashboard refresh failed: {}", ex.toString());
                }
            }
        }.execute();
    }

    private void logout(long generation) {
        if (!context.getSessionManager().isCurrentGeneration(generation)) {
            return;
        }
        context.getSessionManager().clear();
        activeSessionGeneration = context.getSessionManager().currentGeneration();
        MainShellFrame shell = shellFrame.getAndSet(null);
        if (shell != null) {
            shell.disposeShellSafely();
        }
        dashboardPanel.set(null);
        showLogin();
    }

    static DashboardViewModel toViewModel(DashboardSnapshot s) {
        List<DashboardViewModel.Kpi> kpis = new ArrayList<>();
        kpis.add(new DashboardViewModel.Kpi("Faculty", String.valueOf(s.getFacultyCount()), "Institution · active"));
        kpis.add(new DashboardViewModel.Kpi("Subjects", String.valueOf(s.getSubjectCount()), "Institution · active"));
        kpis.add(new DashboardViewModel.Kpi("Batches", String.valueOf(s.getBatchCount()), "Institution · active"));
        kpis.add(new DashboardViewModel.Kpi("Rooms", String.valueOf(s.getRoomCount()), "Institution · active"));
        kpis.add(new DashboardViewModel.Kpi(
                "Teaching requirements", String.valueOf(s.getTeachingRequirementCount()), "Selected term"));
        kpis.add(new DashboardViewModel.Kpi(
                "Teaching slots", String.valueOf(s.getTeachingSlotCount()), "Institution · weekly grid"));
        kpis.add(new DashboardViewModel.Kpi(
                "Weekly periods", String.valueOf(s.getWeeklyOccupiedPeriodsTotal()), "Selected term · demand"));
        kpis.add(new DashboardViewModel.Kpi(
                "Timetables", String.valueOf(s.getTimetableCount()),
                s.getActiveTimetableCount() + " active · institution"));

        String termLabel = s.getTermName() == null
                ? "No academic term available"
                : s.getAcademicYear() + " — " + s.getTermName();
        String statusLabel = s.getTermStatus() == null
                ? ""
                : "Status: " + s.getTermStatus().name()
                + (s.getTermStart() != null && s.getTermEnd() != null
                ? " · " + s.getTermStart() + " → " + s.getTermEnd()
                : "");
        String ended = s.isEndedTermWarning()
                ? "Selected term calendar end date has passed. Administrative status is unchanged."
                : null;

        List<DashboardViewModel.WeeklyDemandRow> rows = s.getBatchDemands().stream()
                .map(b -> new DashboardViewModel.WeeklyDemandRow(b.batchCode(), b.weeklyOccupiedPeriods()))
                .toList();

        return new DashboardViewModel(
                kpis,
                termLabel,
                statusLabel,
                ended,
                rows,
                s.getDatabaseStatusMessage(),
                s.isDatabaseHealthy());
    }

    private record Status(String message, boolean healthy) {
    }

    private static final class AuthenticationServiceMessage {
        private AuthenticationServiceMessage() {
        }

        static String genericFailure(Throwable cause) {
            if (cause instanceof AuthenticationException auth) {
                return auth.getMessage();
            }
            return "Unable to sign in. Check configuration and try again.";
        }
    }
}
