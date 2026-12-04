package com.smartslot.ui.scheduling;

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
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.enums.TermStatus;
import com.smartslot.model.enums.UserRole;
import com.smartslot.scheduler.model.SchedulingPurpose;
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
import com.smartslot.service.TimetableSchedulingService;
import com.smartslot.session.SessionManager;
import com.smartslot.session.WorkingTermContext;
import com.smartslot.ui.support.UiWorkers;
import com.smartslot.ui.theme.UiTheme;
import com.smartslot.util.AppClock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;

import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class TimetableGenerationPanelEdtTest {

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
    void panel_constructsWithReadableEmptyStateAndFitsCommonWidths() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicReference<Throwable> failure = new AtomicReference<>();
        AtomicReference<TimetableGenerationPanel> panelRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                UiTheme.applyFlatLafDefaults();
                UiWorkers.resumeAccepting();
                SessionManager sessions = new SessionManager();
                sessions.establish(new AuthenticatedUser(
                        1L, "admin", "Administrator", UserRole.ADMIN, Instant.now()));
                AppClock clock = () -> LocalDate.of(2026, 12, 3);
                AcademicServices services = stubServices(sessions, clock);
                TimetableSchedulingService scheduling = stubSchedulingService(sessions, clock);
                TimetableGenerationPanel panel =
                        new TimetableGenerationPanel(services, scheduling, clock);
                panelRef.set(panel);
                assertTrue(panel.resultTextForTest().contains("Generate Timetable"));
                Dimension preferred = panel.preferredControlSizeForTest();
                assertNotNull(preferred);
                assertTrue(preferred.width <= 1280, "form preferred width should fit 1280px workspace");
                assertTrue(preferred.height >= 100);

                AcademicTerm active = term(TermStatus.ACTIVE, LocalDate.of(2026, 12, 5));
                panel.applyTermForTest(active);
                panel.selectPurposeForTest(SchedulingPurpose.CURRENT_DRAFT);
                assertFalse(panel.isDemoAckVisibleForTest(),
                        "acknowledgement hidden while ACTIVE term calendar has not ended");
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
        assertNotNull(panelRef.get());
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void savedControls_remainCompactAcrossRepresentativeWidths() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                UiTheme.applyFlatLafDefaults();
                UiWorkers.resumeAccepting();
                SessionManager sessions = new SessionManager();
                sessions.establish(new AuthenticatedUser(
                        1L, "admin", "Administrator", UserRole.ADMIN, Instant.now()));
                AppClock clock = () -> LocalDate.of(2026, 12, 3);
                TimetableGenerationPanel panel = new TimetableGenerationPanel(
                        stubServices(sessions, clock), stubSchedulingService(sessions, clock), clock);

                Dimension actions = panel.savedActionsPreferredSizeForTest();
                assertTrue(actions.width < 420, "Refresh + Open/View should fit narrow toolbars");
                assertTrue(panel.savedTermComboPreferredWidthForTest() <= 260,
                        "saved term combo must not expand from long display values");

                panel.resizeSavedTableViewportForTest(2);
                int compact = panel.savedTableViewportHeightForTest();
                panel.resizeSavedTableViewportForTest(6);
                int sixRows = panel.savedTableViewportHeightForTest();
                panel.resizeSavedTableViewportForTest(20);
                int bounded = panel.savedTableViewportHeightForTest();
                assertTrue(compact > 0 && compact < 220, "two-row list should stay compact");
                assertTrue(sixRows > compact, "viewport should grow with rows up to the cap");
                assertEquals(sixRows, bounded, "viewport height must cap at six visible rows");

                Dimension form = panel.preferredControlSizeForTest();
                assertTrue(form.width <= 1024,
                        "generate form preferred width should fit a 1024px-class workspace, was "
                                + form.width);
                assertTrue(panel.solveBusyReleasedForTest());
                assertTrue(panel.savedBusyReleasedForTest());
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void expiredTerm_showsDemonstrationAcknowledgement() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                UiTheme.applyFlatLafDefaults();
                SessionManager sessions = new SessionManager();
                sessions.establish(new AuthenticatedUser(
                        1L, "admin", "Administrator", UserRole.ADMIN, Instant.now()));
                AppClock clock = () -> LocalDate.of(2026, 12, 7);
                AcademicServices services = stubServices(sessions, clock);
                TimetableGenerationPanel panel = new TimetableGenerationPanel(
                        services, stubSchedulingService(sessions, clock), clock);
                AcademicTerm ended = term(TermStatus.ACTIVE, LocalDate.of(2026, 12, 5));
                panel.applyTermForTest(ended);
                panel.selectPurposeForTest(SchedulingPurpose.EXPIRED_TERM_DEMONSTRATION);
                assertTrue(panel.isDemoAckVisibleForTest());
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }

    private static AcademicTerm term(TermStatus status, LocalDate end) {
        AcademicTerm t = new AcademicTerm();
        t.setId(1L);
        t.setAcademicYear("2026-2027");
        t.setTermName("Semester I");
        t.setStartDate(LocalDate.of(2026, 7, 15));
        t.setEndDate(end);
        t.setStatus(status);
        return t;
    }

    private static TimetableSchedulingService stubSchedulingService(SessionManager sessions, AppClock clock) {
        // Construction only — readiness AsyncUi may fail harmlessly with stub JDBC.
        TransactionManager tm = new TransactionManager(stubConnectionProvider());
        return new TimetableSchedulingService(
                tm,
                sessions,
                (c, termId) -> {
                    throw new UnsupportedOperationException("offline EDT construction stub");
                },
                new AcademicTermService(
                        tm, sessions, new WorkingTermContext(), new JdbcAcademicTermDao(),
                        new JdbcDependencyDao(), clock),
                new com.smartslot.dao.jdbc.JdbcTimetableDao(),
                new com.smartslot.dao.jdbc.JdbcTimetableEntryDao(),
                new com.smartslot.dao.jdbc.JdbcSolverRunDao(),
                clock);
    }

    private static AcademicServices stubServices(SessionManager sessions, AppClock clock) {
        TransactionManager tm = new TransactionManager(stubConnectionProvider());
        JdbcDependencyDao dependencyDao = new JdbcDependencyDao();
        JdbcAcademicTermDao termDao = new JdbcAcademicTermDao();
        JdbcDepartmentDao departmentDao = new JdbcDepartmentDao();
        JdbcFacultyDao facultyDao = new JdbcFacultyDao();
        JdbcSubjectDao subjectDao = new JdbcSubjectDao();
        JdbcBatchDao batchDao = new JdbcBatchDao();
        JdbcRoomDao roomDao = new JdbcRoomDao();
        JdbcTimeSlotDao timeSlotDao = new JdbcTimeSlotDao();
        JdbcFacultySubjectDao facultySubjectDao = new JdbcFacultySubjectDao();
        JdbcFacultyAvailabilityDao availabilityDao = new JdbcFacultyAvailabilityDao();
        JdbcTeachingRequirementDao requirementDao = new JdbcTeachingRequirementDao();
        com.smartslot.dao.jdbc.JdbcFacultyLeaveDao leaveDao = new com.smartslot.dao.jdbc.JdbcFacultyLeaveDao();
        com.smartslot.dao.jdbc.JdbcSubstitutionDao substitutionDao = new com.smartslot.dao.jdbc.JdbcSubstitutionDao();
        com.smartslot.dao.jdbc.JdbcTimetableDao timetableDao = new com.smartslot.dao.jdbc.JdbcTimetableDao();
        com.smartslot.dao.jdbc.JdbcTimetableEntryDao entryDao = new com.smartslot.dao.jdbc.JdbcTimetableEntryDao();
        return new AcademicServices(
                sessions,
                new WorkingTermContext(),
                new AcademicTermService(tm, sessions, new WorkingTermContext(), termDao, dependencyDao, clock),
                new DepartmentService(tm, sessions, departmentDao, dependencyDao),
                new FacultyService(tm, sessions, facultyDao, departmentDao, dependencyDao),
                new SubjectService(tm, sessions, subjectDao, departmentDao, dependencyDao),
                new BatchService(tm, sessions, batchDao, departmentDao, roomDao, dependencyDao),
                new RoomService(tm, sessions, roomDao, dependencyDao),
                new TimeSlotService(tm, sessions, timeSlotDao, dependencyDao),
                new QualificationService(tm, sessions, facultySubjectDao, facultyDao, subjectDao, dependencyDao),
                new FacultyAvailabilityService(tm, sessions, availabilityDao, facultyDao, termDao, timeSlotDao),
                new TeachingRequirementService(
                        tm, sessions, requirementDao, termDao, batchDao, subjectDao,
                        facultyDao, facultySubjectDao, dependencyDao),
                new SchedulingReadinessService(
                        tm, termDao, requirementDao, batchDao, subjectDao, facultyDao,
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
                        termDao,
                        timeSlotDao));
    }

    private static com.smartslot.db.ConnectionProvider stubConnectionProvider() {
        return () -> (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[] {Connection.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("prepareStatement".equals(name) || "prepareCall".equals(name)) {
                        return emptyPreparedStatement();
                    }
                    if ("close".equals(name) || "commit".equals(name) || "rollback".equals(name)
                            || "setAutoCommit".equals(name) || "setReadOnly".equals(name)) {
                        return null;
                    }
                    if ("getAutoCommit".equals(name) || "isClosed".equals(name) || "isReadOnly".equals(name)) {
                        return false;
                    }
                    if ("createStatement".equals(name)) {
                        return emptyPreparedStatement();
                    }
                    return defaultValue(method.getReturnType());
                });
    }

    private static PreparedStatement emptyPreparedStatement() {
        return (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[] {PreparedStatement.class},
                (proxy, method, args) -> {
                    if ("executeQuery".equals(method.getName())) {
                        return emptyResultSet();
                    }
                    if ("executeUpdate".equals(method.getName()) || "execute".equals(method.getName())) {
                        return 0;
                    }
                    if ("close".equals(method.getName()) || method.getName().startsWith("set")) {
                        return null;
                    }
                    if ("getConnection".equals(method.getName())) {
                        return stubConnectionProvider().getConnection();
                    }
                    return defaultValue(method.getReturnType());
                });
    }

    private static ResultSet emptyResultSet() {
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[] {ResultSet.class},
                (proxy, method, args) -> {
                    if ("next".equals(method.getName())) {
                        return false;
                    }
                    if ("close".equals(method.getName())) {
                        return null;
                    }
                    return defaultValue(method.getReturnType());
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == long.class || type == int.class || type == short.class || type == byte.class) {
            return 0;
        }
        if (type == double.class || type == float.class) {
            return 0.0;
        }
        return null;
    }
}
