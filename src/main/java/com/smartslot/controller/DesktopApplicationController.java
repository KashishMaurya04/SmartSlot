package com.smartslot.controller;

import com.smartslot.app.ApplicationContext;
import com.smartslot.app.ApplicationLifecycle;
import com.smartslot.config.AppConfig;
import com.smartslot.config.LocalDatabaseConfigRepository;
import com.smartslot.db.DatabaseConnectionMessages;
import com.smartslot.db.DatabaseStartupVerifier;
import com.smartslot.db.JdbcFailureDiagnostics;
import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.dto.DashboardSnapshot;
import com.smartslot.exception.AuthenticationException;
import com.smartslot.exception.ConfigurationException;
import com.smartslot.exception.PersistenceException;
import com.smartslot.security.PasswordHasher;
import com.smartslot.service.AuthenticationService;
import com.smartslot.ui.auth.DatabaseSetupDialog;
import com.smartslot.ui.auth.LoginFrame;
import com.smartslot.ui.dashboard.DashboardPanel;
import com.smartslot.ui.dashboard.DashboardViewModel;
import com.smartslot.ui.management.AcademicModuleFactory;
import com.smartslot.ui.shell.MainShellFrame;
import com.smartslot.ui.support.UiWorkers;
import com.smartslot.ui.theme.UiTheme;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Coordinates login ↔ shell lifecycle on the EDT with background JDBC/auth work.
 */
public final class DesktopApplicationController {

    private static final Logger log = LoggerFactory.getLogger(DesktopApplicationController.class);

    private final AtomicReference<ApplicationContext> contextRef;
    private final LocalDatabaseConfigRepository localRepository;
    private final AtomicReference<LoginFrame> loginFrame = new AtomicReference<>();
    private final AtomicReference<MainShellFrame> shellFrame = new AtomicReference<>();
    private final AtomicReference<DashboardPanel> dashboardPanel = new AtomicReference<>();
    private volatile long activeSessionGeneration;

    public DesktopApplicationController(ApplicationContext context) {
        this(context, null);
    }

    public DesktopApplicationController(
            ApplicationContext context, LocalDatabaseConfigRepository localRepository) {
        this.contextRef = new AtomicReference<>(context);
        this.localRepository = localRepository;
    }

    private ApplicationContext context() {
        return contextRef.get();
    }

    public void start() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::start);
            return;
        }
        UiTheme.applyFlatLafDefaults();
        UiWorkers.resumeAccepting();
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
                SwingWorker<AuthenticatedUser, Void> worker = new SwingWorker<>() {
                    @Override
                    protected AuthenticatedUser doInBackground() {
                        ApplicationContext ctx = context();
                        if (!ctx.isDatabaseConfigured()) {
                            throw new ConfigurationException(DatabaseConnectionMessages.CONFIGURATION_MISSING);
                        }
                        return ctx.getAuthenticationService().authenticate(username, password);
                    }

                    @Override
                    protected void done() {
                        try {
                            if (isCancelled()) {
                                callback.onFailure("Sign-in was cancelled.");
                                return;
                            }
                            AuthenticatedUser user = get();
                            long generation = context().getSessionManager().establish(user);
                            activeSessionGeneration = generation;
                            try {
                                openShell(user, generation);
                                callback.onSuccess();
                            } catch (RuntimeException shellEx) {
                                log.error("Workspace open failed after successful authentication", shellEx);
                                logUnexpectedAuthFailure("shell-open", shellEx);
                                context().getSessionManager().clear();
                                context().getWorkingTermContext().clear();
                                activeSessionGeneration = context().getSessionManager().currentGeneration();
                                UiWorkers.cancelAll();
                                UiWorkers.resumeAccepting();
                                callback.onFailure(
                                        "Signed in, but the workspace could not be opened. Try again.");
                            }
                        } catch (Exception ex) {
                            Throwable cause = unwrap(ex);
                            String message = userFacingLoginMessage(cause);
                            logLoginFailure(cause, message);
                            callback.onFailure(message);
                        } finally {
                            PasswordHasher.clear(password);
                        }
                    }
                };
                if (!UiWorkers.trackAndExecute(worker)) {
                    PasswordHasher.clear(password);
                    callback.onFailure("The application is shutting down.");
                }
            }

            @Override
            public void checkDatabaseStatus(LoginFrame.StatusCallback callback) {
                SwingWorker<Status, Void> worker = new SwingWorker<>() {
                    @Override
                    protected Status doInBackground() {
                        ApplicationContext ctx = context();
                        if (!ctx.isDatabaseConfigured()) {
                            return new Status(DatabaseConnectionMessages.CONFIGURATION_MISSING, false);
                        }
                        DatabaseStartupVerifier.StartupVerificationResult verification =
                                DatabaseStartupVerifier.verify(ctx.getConfig());
                        if (!verification.healthy()) {
                            String message = verification.userMessage();
                            if (verification.diagnostics() != null) {
                                message = DatabaseConnectionMessages.withDiagnostics(
                                        message, verification.diagnostics());
                            }
                            return new Status(message, false);
                        }
                        boolean hasAdmin = ctx.getAuthenticationService().hasAnyAdministrator();
                        String msg = hasAdmin
                                ? verification.userMessage()
                                : "Connected — no administrator account yet. Run AdminBootstrap.";
                        return new Status(msg, true);
                    }

                    @Override
                    protected void done() {
                        try {
                            if (isCancelled()) {
                                return;
                            }
                            Status status = get();
                            callback.onResult(status.message(), status.healthy());
                        } catch (Exception ex) {
                            callback.onResult(DatabaseConnectionMessages.UNEXPECTED, false);
                        }
                    }
                };
                UiWorkers.trackAndExecute(worker);
            }

            @Override
            public void openDatabaseSettings(LoginFrame.DatabaseSettingsCallback callback) {
                if (localRepository == null) {
                    callback.onClosed(false);
                    return;
                }
                DatabaseSetupDialog dialog = new DatabaseSetupDialog(loginFrame.get(), localRepository);
                DatabaseSetupDialog.SetupResult setup = dialog.showModal();
                if (setup.saved() && setup.config() != null) {
                    replaceDatabaseContext(setup.config());
                    callback.onClosed(true);
                } else {
                    callback.onClosed(false);
                }
            }
        }, () -> ApplicationLifecycle.shutdown(context(), 0));
        loginFrame.set(frame);
        frame.setVisible(true);
        frame.refreshDatabaseStatus();
        frame.focusUsername();
    }

    private void replaceDatabaseContext(AppConfig config) {
        ApplicationContext previous = context();
        ApplicationContext replacement = new ApplicationContext(config);
        contextRef.set(replacement);
        log.info("ApplicationContext rebuilt after database settings update (complete={})",
                replacement.isDatabaseConfigured());
        // Previous context holds no pooled connections; session was not authenticated on login screen.
        if (previous.getSessionManager().isAuthenticated()) {
            previous.getSessionManager().clear();
        }
    }

    private void openShell(AuthenticatedUser user, long generation) {
        String stage = "dashboard-panel";
        try {
            DashboardPanel panel = new DashboardPanel(key -> {
                MainShellFrame shell = shellFrame.get();
                if (shell != null) {
                    shell.showModule(key);
                }
            });

            stage = "academic-modules";
            Map<String, JPanel> academicModules = AcademicModuleFactory.createAll(
                    context().getAcademicServices(),
                    context().getTimetableSchedulingService(),
                    context().getReportingService(),
                    context().getClock(),
                    () -> refreshDashboard(generation));

            stage = "main-shell-frame";
            MainShellFrame shell = new MainShellFrame(
                    user.getDisplayName(),
                    () -> logout(generation),
                    () -> refreshDashboard(generation),
                    () -> panel,
                    academicModules,
                    () -> ApplicationLifecycle.shutdown(context(), 0));

            stage = "dispose-login";
            LoginFrame login = loginFrame.getAndSet(null);
            if (login != null) {
                login.setVisible(false);
                login.dispose();
            }

            stage = "show-shell";
            dashboardPanel.set(panel);
            shellFrame.set(shell);
            shell.setVisible(true);

            stage = "refresh-dashboard";
            refreshDashboard(generation);
        } catch (RuntimeException ex) {
            log.error("Workspace initialization failed at stage={}", stage, ex);
            throw new IllegalStateException(
                    "Workspace initialization failed at stage '" + stage + "': "
                            + (ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage()),
                    ex);
        }
    }

    private void refreshDashboard(long generation) {
        SwingWorker<DashboardSnapshot, Void> worker = new SwingWorker<>() {
            @Override
            protected DashboardSnapshot doInBackground() {
                return context().getDashboardService().loadDashboard();
            }

            @Override
            protected void done() {
                if (isCancelled()
                        || !context().getSessionManager().isCurrentGeneration(generation)
                        || !context().getSessionManager().isAuthenticated()) {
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
        };
        UiWorkers.trackAndExecute(worker);
    }

    private void logout(long generation) {
        if (!context().getSessionManager().isCurrentGeneration(generation)) {
            return;
        }
        ApplicationLifecycle.prepareForRelogin(context().getSessionManager(), context().getWorkingTermContext());
        activeSessionGeneration = context().getSessionManager().currentGeneration();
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

    static Throwable unwrap(Throwable throwable) {
        Throwable current = throwable;
        while (current instanceof ExecutionException && current.getCause() != null) {
            current = current.getCause();
        }
        return current == null ? throwable : current;
    }

    static String userFacingLoginMessage(Throwable cause) {
        if (cause instanceof AuthenticationException || cause instanceof ConfigurationException) {
            return cause.getMessage() == null || cause.getMessage().isBlank()
                    ? AuthenticationService.GENERIC_INVALID_CREDENTIALS
                    : cause.getMessage();
        }
        if (cause instanceof PersistenceException) {
            return DatabaseConnectionMessages.fromThrowable(cause);
        }
        return AuthenticationService.GENERIC_INFRASTRUCTURE_FAILURE;
    }

    private static void logLoginFailure(Throwable cause, String userMessage) {
        if (cause instanceof AuthenticationException
                && AuthenticationService.GENERIC_INVALID_CREDENTIALS.equals(cause.getMessage())) {
            log.warn("Login failed: {}", userMessage);
            return;
        }
        logUnexpectedAuthFailure("authenticate", cause);
        log.warn("Login failed: {}", userMessage);
    }

    private static void logUnexpectedAuthFailure(String stage, Throwable cause) {
        JdbcFailureDiagnostics.Report report = JdbcFailureDiagnostics.analyze(cause);
        String sqlState = report.sqlState() == null ? "n/a" : report.sqlState();
        String vendor = report.vendorErrorCode() == null ? "n/a" : String.valueOf(report.vendorErrorCode());
        log.warn(
                "Unexpected authentication/infrastructure failure stage={} category={} exception={} sqlState={} vendorCode={} message={}",
                stage,
                report.category(),
                report.topExceptionClass(),
                sqlState,
                vendor,
                report.sanitizedMessage());
        if (cause instanceof PersistenceException persistence && persistence.getCause() != null) {
            log.debug("Authentication persistence cause", persistence.getCause());
        }
    }

    private record Status(String message, boolean healthy) {
    }
}
