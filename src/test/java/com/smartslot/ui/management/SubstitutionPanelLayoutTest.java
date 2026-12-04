package com.smartslot.ui.management;

import com.formdev.flatlaf.FlatLightLaf;
import com.smartslot.app.AcademicServices;
import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcBatchDao;
import com.smartslot.dao.jdbc.JdbcDependencyDao;
import com.smartslot.dao.jdbc.JdbcDepartmentDao;
import com.smartslot.dao.jdbc.JdbcFacultyAvailabilityDao;
import com.smartslot.dao.jdbc.JdbcFacultyDao;
import com.smartslot.dao.jdbc.JdbcFacultyLeaveDao;
import com.smartslot.dao.jdbc.JdbcFacultySubjectDao;
import com.smartslot.dao.jdbc.JdbcRoomDao;
import com.smartslot.dao.jdbc.JdbcSubjectDao;
import com.smartslot.dao.jdbc.JdbcSubstitutionDao;
import com.smartslot.dao.jdbc.JdbcTeachingRequirementDao;
import com.smartslot.dao.jdbc.JdbcTimeSlotDao;
import com.smartslot.dao.jdbc.JdbcTimetableDao;
import com.smartslot.dao.jdbc.JdbcTimetableEntryDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.model.enums.UserRole;
import com.smartslot.service.AcademicTermService;
import com.smartslot.service.BatchService;
import com.smartslot.service.DepartmentService;
import com.smartslot.service.FacultyAvailabilityService;
import com.smartslot.service.FacultyLeaveService;
import com.smartslot.service.FacultyService;
import com.smartslot.service.QualificationService;
import com.smartslot.service.RoomService;
import com.smartslot.service.SchedulingReadinessService;
import com.smartslot.service.SubjectService;
import com.smartslot.service.SubstitutionService;
import com.smartslot.service.TeachingRequirementService;
import com.smartslot.service.TimeSlotService;
import com.smartslot.session.SessionManager;
import com.smartslot.session.WorkingTermContext;
import com.smartslot.ui.theme.UiTheme;
import com.smartslot.util.AppClock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;

import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.time.Instant;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class SubstitutionPanelLayoutTest {

    @BeforeAll
    static void setupLaf() {
        FlatLightLaf.setup();
        UiTheme.applyFlatLafDefaults();
    }

    @Test
    void leaveDateHelpers_initializeAndRejectOutsideRange() {
        com.smartslot.model.FacultyLeave leave = new com.smartslot.model.FacultyLeave();
        leave.setId(8L);
        leave.setStatus(com.smartslot.model.enums.LeaveStatus.APPROVED);
        leave.setLeaveType(com.smartslot.model.enums.LeaveType.FULL_DAY);
        leave.setStartDate(LocalDate.of(2026, 8, 21));
        leave.setEndDate(LocalDate.of(2026, 8, 23));
        assertEquals(LocalDate.of(2026, 8, 21), SubstitutionCatalogSupport.initialDateForLeave(leave));
        assertNull(SubstitutionCatalogSupport.validateAnalysisDate(leave, LocalDate.of(2026, 8, 21)));
        assertNull(SubstitutionCatalogSupport.validateAnalysisDate(leave, LocalDate.of(2026, 8, 23)));
        assertNotNull(SubstitutionCatalogSupport.validateAnalysisDate(leave, LocalDate.of(2026, 12, 4)));
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void toolbarAndEmptyTables_remainCompactAndButtonsFullySized() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                SessionManager sessions = new SessionManager();
                sessions.establish(new AuthenticatedUser(
                        1L, "admin", "Administrator", UserRole.ADMIN, Instant.now()));
                AcademicServices services = stubServices(sessions);
                SubstitutionManagementPanel panel = new SubstitutionManagementPanel(services);
                panel.setSize(1100, 800);
                panel.doLayout();

                int toolbarH = panel.toolbarPreferredHeightForTest();
                assertTrue(toolbarH >= 56, "filter+action rows need full control height, was " + toolbarH);

                Dimension analyze = panel.analyzeButtonSizeForTest();
                assertTrue(analyze.height >= 28, "Analyze button height clipped: " + analyze.height);
                assertTrue(analyze.width >= 80, "Analyze button width clipped: " + analyze.width);

                JScrollPane sessionScroll = panel.sessionScrollForTest();
                assertTrue(sessionScroll.getPreferredSize().height < 120,
                        "empty affected sessions table should stay compact, height="
                                + sessionScroll.getPreferredSize().height);

                panel.setSize(720, 800);
                panel.doLayout();
                assertTrue(panel.toolbarPreferredHeightForTest() >= 56);
                assertTrue(panel.analyzeButtonSizeForTest().height >= 28);
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }

    private static AcademicServices stubServices(SessionManager sessions) {
        TransactionManager tm = new TransactionManager(SubstitutionPanelLayoutTest::shellConnection);
        WorkingTermContext workingTerm = new WorkingTermContext();
        AppClock clock = AppClock.system();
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
        JdbcFacultyLeaveDao leaveDao = new JdbcFacultyLeaveDao();
        JdbcSubstitutionDao substitutionDao = new JdbcSubstitutionDao();
        JdbcTimetableDao timetableDao = new JdbcTimetableDao();
        JdbcTimetableEntryDao entryDao = new JdbcTimetableEntryDao();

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
                new FacultyLeaveService(tm, sessions, leaveDao, facultyDao, timeSlotDao),
                new SubstitutionService(
                        tm, sessions, leaveDao, substitutionDao, timetableDao, entryDao,
                        facultyDao, facultySubjectDao, availabilityDao, academicTermDao, timeSlotDao));
    }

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
                    case "executeQuery" -> emptyResultSet();
                    case "executeUpdate", "execute" -> 0;
                    case "close", "setString", "setLong", "setInt", "setBoolean", "setObject",
                         "setDate", "setTimestamp", "setNull", "clearParameters", "addBatch" -> null;
                    case "getConnection" -> null;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "EmptyPreparedStatement";
                    default -> {
                        Class<?> rt = method.getReturnType();
                        if (rt == boolean.class) {
                            yield false;
                        }
                        if (rt == int.class || rt == long.class) {
                            yield 0;
                        }
                        yield null;
                    }
                });
    }

    private static ResultSet emptyResultSet() {
        ResultSetMetaData meta = (ResultSetMetaData) Proxy.newProxyInstance(
                ResultSetMetaData.class.getClassLoader(),
                new Class<?>[] {ResultSetMetaData.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getColumnCount" -> 0;
                    default -> null;
                });
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[] {ResultSet.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "next" -> false;
                    case "close" -> null;
                    case "getMetaData" -> meta;
                    case "wasNull" -> false;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "EmptyResultSet";
                    default -> null;
                });
    }
}
