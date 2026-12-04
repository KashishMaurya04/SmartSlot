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
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyLeave;
import com.smartslot.model.Timetable;
import com.smartslot.model.enums.LeaveStatus;
import com.smartslot.model.enums.LeaveType;
import com.smartslot.model.enums.TimetableStatus;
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

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class SubstitutionDataLoadingEdtTest {

    @BeforeAll
    static void setupLaf() {
        FlatLightLaf.setup();
        UiTheme.applyFlatLafDefaults();
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void catalogApply_populatesLeavesDrafts_enablesAnalyze_andClearsOnIncomplete() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                SessionManager sessions = new SessionManager();
                sessions.establish(new AuthenticatedUser(
                        1L, "admin", "Administrator", UserRole.ADMIN, Instant.now()));
                WorkingTermContext workingTerm = new WorkingTermContext();
                workingTerm.select(1L);
                AcademicServices services = stubServices(sessions, workingTerm);
                SubstitutionManagementPanel panel = new SubstitutionManagementPanel(services);

                assertFalse(panel.analyzeEnabledForTest(), "Analyze must stay disabled until catalog applied");

                FacultyLeave leave = leave(8L, LocalDate.of(2026, 8, 21), LocalDate.of(2026, 8, 21));
                Faculty faculty = faculty(2L, "FAC002", "Ravi Sharma");
                Timetable draft = draft(184L, "Backtracking", 1);

                panel.applyCatalogForTest(new SubstitutionManagementPanel.CatalogSnapshot(
                        List.of(leave),
                        List.of(faculty),
                        1L,
                        false,
                        List.of(draft)));

                assertEquals(1, panel.approvedLeaveCountForTest());
                assertEquals(1, panel.draftOptionCountForTest());
                assertEquals("2026-08-21", panel.dateTextForTest());
                assertTrue(panel.analyzeEnabledForTest(), "Complete simulation selection should enable Analyze");
                assertTrue(panel.statusTextForTest().toLowerCase().contains("ready"));

                panel.onModuleShown(); // triggers async reload against empty shell DB — should not crash
                assertTrue(panel.toolbarPreferredHeightForTest() >= 56);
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
    void emptyCatalog_showsExplicitStatus_andKeepsAnalyzeDisabled() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                SessionManager sessions = new SessionManager();
                sessions.establish(new AuthenticatedUser(
                        1L, "admin", "Administrator", UserRole.ADMIN, Instant.now()));
                WorkingTermContext workingTerm = new WorkingTermContext();
                AcademicServices services = stubServices(sessions, workingTerm);
                SubstitutionManagementPanel panel = new SubstitutionManagementPanel(services);
                panel.applyCatalogForTest(new SubstitutionManagementPanel.CatalogSnapshot(
                        List.of(), List.of(), null, false, List.of()));
                assertEquals(0, panel.approvedLeaveCountForTest());
                assertEquals(0, panel.draftOptionCountForTest());
                assertFalse(panel.analyzeEnabledForTest());
                assertTrue(panel.statusTextForTest().toLowerCase().contains("term")
                        || panel.statusTextForTest().toLowerCase().contains("approved"));
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }

    private static FacultyLeave leave(long id, LocalDate start, LocalDate end) {
        FacultyLeave leave = new FacultyLeave();
        leave.setId(id);
        leave.setFacultyId(2L);
        leave.setStatus(LeaveStatus.APPROVED);
        leave.setLeaveType(LeaveType.FULL_DAY);
        leave.setStartDate(start);
        leave.setEndDate(end);
        return leave;
    }

    private static Faculty faculty(long id, String code, String name) {
        Faculty f = new Faculty();
        f.setId(id);
        f.setFacultyCode(code);
        f.setFullName(name);
        f.setDepartmentId(1L);
        f.setActive(true);
        return f;
    }

    private static Timetable draft(long id, String name, int version) {
        Timetable t = new Timetable();
        t.setId(id);
        t.setName(name);
        t.setVersionNumber(version);
        t.setStatus(TimetableStatus.DRAFT);
        t.setQualityScore(new BigDecimal("70.14"));
        t.setAcademicTermId(1L);
        return t;
    }

    private static AcademicServices stubServices(SessionManager sessions, WorkingTermContext workingTerm) {
        TransactionManager tm = new TransactionManager(SubstitutionDataLoadingEdtTest::shellConnection);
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
