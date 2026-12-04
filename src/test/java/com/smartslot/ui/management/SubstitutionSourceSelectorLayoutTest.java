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

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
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

class SubstitutionSourceSelectorLayoutTest {

    @BeforeAll
    static void setupLaf() {
        FlatLightLaf.setup();
        UiTheme.applyFlatLafDefaults();
    }

    @Test
    @DisabledIfSystemProperty(named = "java.awt.headless", matches = "true")
    void sourceAndDraftSelectors_visibleWithinBounds_afterCatalogAndNarrowWidth() throws Exception {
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

                assertTrue(panel.sourceSelectorVisibleForTest(), "source visible after construction");

                Faculty faculty = faculty(
                        2L,
                        "FAC002",
                        "Ravi Sharma With An Exceptionally Long Display Name For Layout Stress");
                FacultyLeave leave = leave(8L, 2L, LocalDate.of(2026, 8, 21), LocalDate.of(2026, 8, 21));
                List<Timetable> drafts = List.of(
                        draft(184L, "Backtracking Draft", 1),
                        draft(185L, "Backtracking Draft", 2),
                        draft(212L, "Greedy Draft", 3));

                panel.applyCatalogForTest(new SubstitutionManagementPanel.CatalogSnapshot(
                        List.of(leave), List.of(faculty), 1L, false, drafts));

                JFrame frame = new JFrame("subs-layout");
                frame.setContentPane(panel);
                frame.setSize(1100, 800);
                frame.pack();
                frame.setSize(1100, 800);
                frame.setVisible(true);
                panel.layoutForTest(1100, 800);

                assertTrue(panel.sourceSelectorVisibleForTest());
                assertTrue(panel.draftSelectorVisibleForTest(), "draft visible in simulation");
                assertEquals(3, panel.draftOptionCountForTest());
                assertTrue(panel.analyzeEnabledForTest());
                assertFalse(panel.writeActionsEnabledForTest());

                Rectangle sourceBounds = panel.sourceBoxBoundsInPanelForTest();
                Rectangle draftBounds = panel.draftBoxBoundsInPanelForTest();
                assertTrue(sourceBounds.y >= 0 && sourceBounds.height > 0);
                assertTrue(draftBounds.y >= 0 && draftBounds.height > 0);
                assertTrue(sourceBounds.y + sourceBounds.height <= panel.getHeight());
                assertTrue(draftBounds.y + draftBounds.height <= panel.getHeight());
                assertTrue(sourceBounds.x + sourceBounds.width <= panel.getWidth() + 8);
                assertTrue(draftBounds.x + draftBounds.width <= panel.getWidth() + 8);

                Long preserved = panel.selectedDraftIdForTest();
                panel.layoutForTest(720, 800);
                assertTrue(panel.sourceSelectorVisibleForTest());
                assertTrue(panel.draftSelectorVisibleForTest());
                assertTrue(panel.toolbarPreferredHeightForTest() >= 90,
                        "three stacked rows need height, was " + panel.toolbarPreferredHeightForTest());

                panel.applyCatalogForTest(new SubstitutionManagementPanel.CatalogSnapshot(
                        List.of(leave), List.of(faculty), 1L, false, drafts));
                assertEquals(preserved, panel.selectedDraftIdForTest(), "draft selection preserved on refresh");

                frame.dispose();
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }

    private static FacultyLeave leave(long id, long facultyId, LocalDate start, LocalDate end) {
        FacultyLeave leave = new FacultyLeave();
        leave.setId(id);
        leave.setFacultyId(facultyId);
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
        TransactionManager tm = new TransactionManager(SubstitutionSourceSelectorLayoutTest::shellConnection);
        AppClock clock = AppClock.system();
        return new AcademicServices(
                sessions,
                workingTerm,
                new AcademicTermService(tm, sessions, workingTerm, new JdbcAcademicTermDao(),
                        new JdbcDependencyDao(), clock),
                new DepartmentService(tm, sessions, new JdbcDepartmentDao(), new JdbcDependencyDao()),
                new FacultyService(tm, sessions, new JdbcFacultyDao(), new JdbcDepartmentDao(),
                        new JdbcDependencyDao()),
                new SubjectService(tm, sessions, new JdbcSubjectDao(), new JdbcDepartmentDao(),
                        new JdbcDependencyDao()),
                new BatchService(tm, sessions, new JdbcBatchDao(), new JdbcDepartmentDao(),
                        new JdbcRoomDao(), new JdbcDependencyDao()),
                new RoomService(tm, sessions, new JdbcRoomDao(), new JdbcDependencyDao()),
                new TimeSlotService(tm, sessions, new JdbcTimeSlotDao(), new JdbcDependencyDao()),
                new QualificationService(tm, sessions, new JdbcFacultySubjectDao(), new JdbcFacultyDao(),
                        new JdbcSubjectDao(), new JdbcDependencyDao()),
                new FacultyAvailabilityService(tm, sessions, new JdbcFacultyAvailabilityDao(),
                        new JdbcFacultyDao(), new JdbcAcademicTermDao(), new JdbcTimeSlotDao()),
                new TeachingRequirementService(tm, sessions, new JdbcTeachingRequirementDao(),
                        new JdbcAcademicTermDao(), new JdbcBatchDao(), new JdbcSubjectDao(),
                        new JdbcFacultyDao(), new JdbcFacultySubjectDao(), new JdbcDependencyDao()),
                new SchedulingReadinessService(tm, new JdbcAcademicTermDao(), new JdbcTeachingRequirementDao(),
                        new JdbcBatchDao(), new JdbcSubjectDao(), new JdbcFacultyDao(),
                        new JdbcFacultySubjectDao(), new JdbcRoomDao(), new JdbcTimeSlotDao(),
                        new JdbcFacultyAvailabilityDao(), clock),
                new FacultyLeaveService(tm, sessions, new JdbcFacultyLeaveDao(), new JdbcFacultyDao(),
                        new JdbcTimeSlotDao()),
                new SubstitutionService(tm, sessions, new JdbcFacultyLeaveDao(), new JdbcSubstitutionDao(),
                        new JdbcTimetableDao(), new JdbcTimetableEntryDao(), new JdbcFacultyDao(),
                        new JdbcFacultySubjectDao(), new JdbcFacultyAvailabilityDao(),
                        new JdbcAcademicTermDao(), new JdbcTimeSlotDao()));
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
                (proxy, method, args) -> "getColumnCount".equals(method.getName()) ? 0 : null);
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
                    default -> null;
                });
    }
}
