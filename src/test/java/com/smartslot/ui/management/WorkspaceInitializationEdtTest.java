package com.smartslot.ui.management;

import com.formdev.flatlaf.FlatLightLaf;
import com.smartslot.app.AcademicServices;
import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcBatchDao;
import com.smartslot.dao.jdbc.JdbcDependencyDao;
import com.smartslot.dao.jdbc.JdbcDepartmentDao;
import com.smartslot.dao.jdbc.JdbcFacultyAvailabilityDao;
import com.smartslot.dao.jdbc.JdbcFacultyDao;
import com.smartslot.dao.jdbc.JdbcFacultySubjectDao;
import com.smartslot.dao.jdbc.JdbcRoomDao;
import com.smartslot.dao.jdbc.JdbcSubjectDao;
import com.smartslot.dao.jdbc.JdbcTeachingRequirementDao;
import com.smartslot.dao.jdbc.JdbcTimeSlotDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.model.enums.UserRole;
import com.smartslot.service.AcademicTermService;
import com.smartslot.service.BatchService;
import com.smartslot.service.DepartmentService;
import com.smartslot.service.FacultyAvailabilityService;
import com.smartslot.service.FacultyService;
import com.smartslot.service.QualificationService;
import com.smartslot.service.RoomService;
import com.smartslot.service.SchedulingReadinessService;
import com.smartslot.service.SubjectService;
import com.smartslot.service.TeachingRequirementService;
import com.smartslot.service.TimeSlotService;
import com.smartslot.session.SessionManager;
import com.smartslot.session.WorkingTermContext;
import com.smartslot.ui.dashboard.DashboardPanel;
import com.smartslot.ui.shell.MainShellFrame;
import com.smartslot.ui.support.UiWorkers;
import com.smartslot.ui.theme.UiTheme;
import com.smartslot.util.AppClock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * Reproduces post-login workspace construction on the EDT with offline stub JDBC.
 * <p>
 * Exercises real Swing panel and {@link MainShellFrame} construction (the production failure mode).
 * The connection double returns empty query results so constructor-triggered {@code AsyncUi}
 * reloads complete the empty-state success path without MySQL. Incomplete doubles that return
 * {@code null} {@code PreparedStatement} produce {@code AsyncUi} WARN noise and are avoided here —
 * those warnings are test-harness artifacts, not suppressed production failures.
 */
class WorkspaceInitializationEdtTest {

    @BeforeAll
    static void installLookAndFeel() {
        FlatLightLaf.setup();
    }

    @AfterEach
    void cleanupWorkers() {
        UiWorkers.cancelAll();
        UiWorkers.resumeAccepting();
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void academicModulesAndShell_constructOnEdt() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicReference<Throwable> failure = new AtomicReference<>();
        AtomicReference<String> failedStage = new AtomicReference<>("none");
        SwingUtilities.invokeAndWait(() -> {
            try {
                UiTheme.applyFlatLafDefaults();
                UiWorkers.resumeAccepting();

                SessionManager sessions = new SessionManager();
                sessions.establish(new AuthenticatedUser(
                        1L, "admin", "Administrator", UserRole.ADMIN, Instant.now()));
                AcademicServices services = stubServices(sessions);

                failedStage.set("dashboard-panel");
                DashboardPanel dashboard = new DashboardPanel(key -> { });

                failedStage.set("academic-modules");
                Map<String, JPanel> modules = AcademicModuleFactory.createAll(services, () -> { });
                assertEquals(12, modules.size(),
                        "Phase 4/6 must register twelve academic modules (incl. Leaves and Substitutions)");
                assertTrue(modules.containsKey(MainShellFrame.MODULE_AVAILABILITY));

                failedStage.set("main-shell-frame");
                MainShellFrame shell = new MainShellFrame(
                        "Administrator",
                        () -> { },
                        () -> { },
                        () -> dashboard,
                        modules,
                        () -> { });
                assertNotNull(shell.getDashboardCard());
                shell.dispose();
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });

        if (failure.get() != null) {
            Throwable ex = failure.get();
            throw new AssertionError(
                    "Workspace EDT construction failed at stage=" + failedStage.get()
                            + " exception=" + ex.getClass().getName()
                            + " message=" + ex.getMessage(),
                    ex);
        }
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void eachAcademicModule_constructsIndividuallyOnEdt() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        List<String> failures = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            UiTheme.applyFlatLafDefaults();
            UiWorkers.resumeAccepting();
            SessionManager sessions = new SessionManager();
            sessions.establish(new AuthenticatedUser(
                    1L, "admin", "Administrator", UserRole.ADMIN, Instant.now()));
            AcademicServices services = stubServices(sessions);

            record Attempt(String key, Runnable factory) {}
            List<Attempt> attempts = List.of(
                    new Attempt(MainShellFrame.MODULE_TERMS,
                            () -> new AcademicTermManagementPanel(services, () -> { })),
                    new Attempt(MainShellFrame.MODULE_DEPARTMENTS,
                            () -> new DepartmentManagementPanel(services, () -> { })),
                    new Attempt(MainShellFrame.MODULE_FACULTY,
                            () -> new FacultyManagementPanel(services, () -> { })),
                    new Attempt(MainShellFrame.MODULE_SUBJECTS,
                            () -> new SubjectManagementPanel(services, () -> { })),
                    new Attempt(MainShellFrame.MODULE_BATCHES,
                            () -> new BatchManagementPanel(services, () -> { })),
                    new Attempt(MainShellFrame.MODULE_ROOMS,
                            () -> new RoomManagementPanel(services, () -> { })),
                    new Attempt(MainShellFrame.MODULE_TIMESLOTS,
                            () -> new TimeSlotManagementPanel(services, () -> { })),
                    new Attempt(MainShellFrame.MODULE_QUALIFICATIONS,
                            () -> new QualificationManagementPanel(services, () -> { })),
                    new Attempt(MainShellFrame.MODULE_AVAILABILITY,
                            () -> new AvailabilityManagementPanel(services, () -> { })),
                    new Attempt(MainShellFrame.MODULE_TEACHING_REQ,
                            () -> new TeachingRequirementManagementPanel(services, () -> { }))
            );
            for (Attempt attempt : attempts) {
                try {
                    attempt.factory().run();
                } catch (RuntimeException ex) {
                    failures.add(attempt.key() + ": " + ex.getClass().getName() + " — " + ex.getMessage());
                }
            }
        });

        assertTrue(failures.isEmpty(), () -> "Module construction failures:\n" + String.join("\n", failures));
    }

    private static AcademicServices stubServices(SessionManager sessions) {
        TransactionManager tm = new TransactionManager(WorkspaceInitializationEdtTest::shellConnection);
        WorkingTermContext workingTerm = new WorkingTermContext();
        JdbcDependencyDao dependencyDao = new JdbcDependencyDao();
        JdbcAcademicTermDao academicTermDao = new JdbcAcademicTermDao();
        JdbcDepartmentDao departmentDao = new JdbcDepartmentDao();
        JdbcFacultyDao facultyDao = new JdbcFacultyDao();
        JdbcSubjectDao subjectDao = new JdbcSubjectDao();
        JdbcBatchDao batchDao = new JdbcBatchDao();
        JdbcRoomDao roomDao = new JdbcRoomDao();
        JdbcTimeSlotDao timeSlotDao = new JdbcTimeSlotDao();
        JdbcFacultySubjectDao facultySubjectDao = new JdbcFacultySubjectDao();
        JdbcFacultyAvailabilityDao availabilityDao = new JdbcFacultyAvailabilityDao();
        JdbcTeachingRequirementDao teachingRequirementDao = new JdbcTeachingRequirementDao();
        com.smartslot.dao.jdbc.JdbcFacultyLeaveDao leaveDao = new com.smartslot.dao.jdbc.JdbcFacultyLeaveDao();
        com.smartslot.dao.jdbc.JdbcSubstitutionDao substitutionDao =
                new com.smartslot.dao.jdbc.JdbcSubstitutionDao();
        com.smartslot.dao.jdbc.JdbcTimetableDao timetableDao = new com.smartslot.dao.jdbc.JdbcTimetableDao();
        com.smartslot.dao.jdbc.JdbcTimetableEntryDao entryDao = new com.smartslot.dao.jdbc.JdbcTimetableEntryDao();
        AppClock clock = AppClock.system();

        return new AcademicServices(
                sessions,
                workingTerm,
                new AcademicTermService(tm, sessions, workingTerm, academicTermDao, dependencyDao, clock),
                new DepartmentService(tm, sessions, departmentDao, dependencyDao),
                new FacultyService(tm, sessions, facultyDao, departmentDao, dependencyDao),
                new SubjectService(tm, sessions, subjectDao, departmentDao, dependencyDao),
                new BatchService(tm, sessions, batchDao, departmentDao, roomDao, dependencyDao),
                new RoomService(tm, sessions, roomDao, dependencyDao),
                new TimeSlotService(tm, sessions, timeSlotDao, dependencyDao),
                new QualificationService(tm, sessions, facultySubjectDao, facultyDao, subjectDao, dependencyDao),
                new FacultyAvailabilityService(
                        tm, sessions, availabilityDao, facultyDao, academicTermDao, timeSlotDao),
                new TeachingRequirementService(
                        tm, sessions, teachingRequirementDao, academicTermDao, batchDao, subjectDao,
                        facultyDao, facultySubjectDao, dependencyDao),
                new SchedulingReadinessService(
                        tm, academicTermDao, teachingRequirementDao, batchDao, subjectDao, facultyDao,
                        facultySubjectDao, roomDao, timeSlotDao, availabilityDao, clock),
                new com.smartslot.service.FacultyLeaveService(
                        tm, sessions, leaveDao, facultyDao, timeSlotDao),
                new com.smartslot.service.SubstitutionService(
                        tm,
                        sessions,
                        leaveDao,
                        substitutionDao,
                        timetableDao,
                        entryDao,
                        facultyDao,
                        facultySubjectDao,
                        availabilityDao,
                        academicTermDao,
                        timeSlotDao));
    }

    /**
     * Minimal JDBC surface: transactions no-op; queries return empty result sets.
     * Enough for constructor-side list/reload calls without a live database.
     */
    private static Connection shellConnection() {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[] {Connection.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getAutoCommit" -> true;
                    case "setAutoCommit", "commit", "rollback", "close", "setSavepoint",
                         "releaseSavepoint" -> null;
                    case "isClosed" -> false;
                    case "prepareStatement" -> emptyPreparedStatement();
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "EmptyResultShellConnection";
                    default -> null;
                });
    }

    private static PreparedStatement emptyPreparedStatement() {
        return (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[] {PreparedStatement.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "executeQuery", "getGeneratedKeys" -> emptyResultSet();
                    case "executeUpdate", "execute" -> 0;
                    case "getUpdateCount" -> 0;
                    case "getMoreResults" -> false;
                    case "close", "clearParameters", "setQueryTimeout", "setMaxRows",
                         "setFetchSize", "setString", "setLong", "setInt", "setBoolean",
                         "setObject", "setNull", "setDate", "setTime", "setTimestamp",
                         "setBigDecimal" -> null;
                    case "isClosed" -> false;
                    case "getConnection" -> shellConnection();
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "EmptyPreparedStatement";
                    default -> null;
                });
    }

    private static ResultSet emptyResultSet() {
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[] {ResultSet.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "next", "absolute", "relative", "first", "last", "isBeforeFirst",
                         "isAfterLast", "isFirst", "isLast", "wasNull", "getBoolean" -> false;
                    case "getRow", "getInt", "getLong", "findColumn" -> 0;
                    case "close", "beforeFirst", "afterLast" -> null;
                    case "isClosed" -> false;
                    case "getString", "getObject", "getBigDecimal", "getDate", "getTime",
                         "getTimestamp", "getMetaData", "getWarnings" -> null;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "EmptyResultSet";
                    default -> null;
                });
    }
}
