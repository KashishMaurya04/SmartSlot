package com.smartslot.ui.reports;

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
import com.smartslot.dao.jdbc.JdbcSchedulingSnapshotRepository;
import com.smartslot.dao.jdbc.JdbcSolverRunDao;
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
import com.smartslot.service.TimetableSchedulingService;
import com.smartslot.service.report.ReportDocument;
import com.smartslot.service.report.ReportType;
import com.smartslot.service.report.ReportingService;
import com.smartslot.session.SessionManager;
import com.smartslot.session.WorkingTermContext;
import com.smartslot.ui.reports.ReportsPanel.FilterKey;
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
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class ReportsPanelLayoutTest {

    @BeforeAll
    static void lookAndFeel() {
        FlatLightLaf.setup();
    }

    @AfterEach
    void cleanupWorkers() {
        UiWorkers.cancelAll();
        UiWorkers.resumeAccepting();
    }

    @Test
    void relevantFiltersMatchServiceCapabilities() {
        assertEquals(
                EnumSet.of(FilterKey.TERM, FilterKey.TIMETABLE, FilterKey.VIEW_MODE,
                        FilterKey.BATCH, FilterKey.FACULTY, FilterKey.ROOM),
                ReportsPanel.relevantFilters(ReportType.TIMETABLE));
        assertEquals(
                EnumSet.of(FilterKey.TERM, FilterKey.TIMETABLE, FilterKey.DEPARTMENT, FilterKey.FACULTY),
                ReportsPanel.relevantFilters(ReportType.FACULTY_WORKLOAD));
        assertEquals(
                EnumSet.of(FilterKey.TERM, FilterKey.TIMETABLE, FilterKey.ROOM),
                ReportsPanel.relevantFilters(ReportType.ROOM_UTILIZATION));
        assertEquals(
                EnumSet.of(FilterKey.TERM, FilterKey.TIMETABLE),
                ReportsPanel.relevantFilters(ReportType.ALGORITHM_PERFORMANCE));
        assertEquals(
                EnumSet.of(FilterKey.TERM, FilterKey.FACULTY, FilterKey.LEAVE_FROM, FilterKey.LEAVE_TO),
                ReportsPanel.relevantFilters(ReportType.LEAVE_SUBSTITUTION));
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void panelLayoutEmptyStateAndFilterVisibilityOnEdt() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Graphical environment required");

        AtomicReference<ReportsPanel> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            UiTheme.applyFlatLafDefaults();
            UiWorkers.resumeAccepting();
            SessionManager sessions = new SessionManager();
            sessions.establish(new AuthenticatedUser(
                    1L, "admin", "Administrator", UserRole.ADMIN, Instant.now()));
            AcademicServices services = stubServices(sessions);
            TimetableSchedulingService scheduling = stubScheduling(sessions, services);
            ReportingService reporting = new ReportingService(services, scheduling);
            ReportsPanel panel = new ReportsPanel(services, scheduling, reporting);
            panel.setSize(new Dimension(1100, 800));
            panel.doLayout();
            ref.set(panel);

            assertTrue(panel.isEmptyStateShowingForTest());
            assertFalse(panel.isExportEnabledForTest());

            panel.selectReportTypeForTest(ReportType.ROOM_UTILIZATION);
            assertTrue(panel.isFilterVisibleForTest(FilterKey.ROOM));
            assertFalse(panel.isFilterVisibleForTest(FilterKey.BATCH));
            assertFalse(panel.isFilterVisibleForTest(FilterKey.LEAVE_FROM));

            panel.selectReportTypeForTest(ReportType.LEAVE_SUBSTITUTION);
            assertTrue(panel.isFilterVisibleForTest(FilterKey.LEAVE_FROM));
            assertFalse(panel.isFilterVisibleForTest(FilterKey.TIMETABLE));

            ReportDocument doc = new ReportDocument(
                    ReportType.FACULTY_WORKLOAD,
                    "Faculty workload report",
                    "sub",
                    List.of("meta"),
                    List.of("summary"),
                    List.of("Code", "Name"),
                    List.of(List.of("F1", "Ada")),
                    LocalDateTime.now(),
                    true,
                    false,
                    "");
            panel.showDocumentForTest(doc);
            assertTrue(panel.isResultCardShowingForTest());
            assertTrue(panel.isExportEnabledForTest());

            panel.invalidatePreviewForTest("Report type changed — regenerate preview.");
            assertTrue(panel.isEmptyStateShowingForTest());
            assertFalse(panel.isExportEnabledForTest());

            panel.setSize(new Dimension(720, 640));
            panel.doLayout();
            panel.selectReportTypeForTest(ReportType.TIMETABLE);
            assertTrue(panel.isFilterVisibleForTest(FilterKey.VIEW_MODE));
        });
        assertTrue(ref.get().getWidth() >= 700);
    }

    private static AcademicServices stubServices(SessionManager sessions) {
        TransactionManager tm = new TransactionManager(ReportsPanelLayoutTest::shellConnection);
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
        JdbcFacultyLeaveDao leaveDao = new JdbcFacultyLeaveDao();
        JdbcSubstitutionDao substitutionDao = new JdbcSubstitutionDao();
        JdbcTimetableDao timetableDao = new JdbcTimetableDao();
        JdbcTimetableEntryDao entryDao = new JdbcTimetableEntryDao();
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
                new FacultyLeaveService(tm, sessions, leaveDao, facultyDao, timeSlotDao),
                new SubstitutionService(
                        tm, sessions, leaveDao, substitutionDao, timetableDao, entryDao,
                        facultyDao, facultySubjectDao, availabilityDao, academicTermDao, timeSlotDao));
    }

    private static TimetableSchedulingService stubScheduling(SessionManager sessions, AcademicServices services) {
        TransactionManager tm = new TransactionManager(ReportsPanelLayoutTest::shellConnection);
        return new TimetableSchedulingService(
                tm,
                sessions,
                new JdbcSchedulingSnapshotRepository(),
                services.academicTerms(),
                new JdbcTimetableDao(),
                new JdbcTimetableEntryDao(),
                new JdbcSolverRunDao(),
                AppClock.system());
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
