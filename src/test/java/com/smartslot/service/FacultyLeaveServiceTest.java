package com.smartslot.service;

import com.smartslot.dao.FacultyDao;
import com.smartslot.dao.FacultyLeaveDao;
import com.smartslot.dao.TimeSlotDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.FacultyLeave;
import com.smartslot.model.enums.LeaveType;
import com.smartslot.session.SessionManager;
import com.smartslot.dto.AuthenticatedUser;
import com.smartslot.model.enums.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;

class FacultyLeaveServiceTest {

    private FacultyLeaveService service;
    private SessionManager sessions;

    @BeforeEach
    void setUp() {
        TransactionManager tm = new TransactionManager(FacultyLeaveServiceTest::shellConnection);
        sessions = new SessionManager();
        sessions.establish(new AuthenticatedUser(1L, "admin", "Admin", UserRole.ADMIN, Instant.now()));
        service = new FacultyLeaveService(
                tm,
                sessions,
                stubLeaveDao(),
                stubFacultyDao(),
                stubSlotDao());
    }

    @Test
    void create_rejectsPartialDaySpanningMultipleDates() {
        FacultyLeave leave = new FacultyLeave();
        leave.setFacultyId(1L);
        leave.setLeaveType(LeaveType.PARTIAL_DAY);
        leave.setStartDate(LocalDate.of(2026, 1, 5));
        leave.setEndDate(LocalDate.of(2026, 1, 6));
        leave.setStartTimeSlotId(1L);
        leave.setEndTimeSlotId(2L);

        assertThrows(ValidationException.class, () -> service.create(leave));
    }

    private static FacultyLeaveDao stubLeaveDao() {
        return (FacultyLeaveDao) Proxy.newProxyInstance(
                FacultyLeaveDao.class.getClassLoader(),
                new Class<?>[] {FacultyLeaveDao.class},
                (p, m, a) -> defaultValue(m.getReturnType()));
    }

    private static FacultyDao stubFacultyDao() {
        return (FacultyDao) Proxy.newProxyInstance(
                FacultyDao.class.getClassLoader(),
                new Class<?>[] {FacultyDao.class},
                (p, m, a) -> {
                    if ("findById".equals(m.getName())) {
                        var f = new com.smartslot.model.Faculty();
                        f.setId(1L);
                        f.setActive(true);
                        return Optional.of(f);
                    }
                    return defaultValue(m.getReturnType());
                });
    }

    private static TimeSlotDao stubSlotDao() {
        return (TimeSlotDao) Proxy.newProxyInstance(
                TimeSlotDao.class.getClassLoader(),
                new Class<?>[] {TimeSlotDao.class},
                (p, m, a) -> defaultValue(m.getReturnType()));
    }

    private static Connection shellConnection() {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[] {Connection.class},
                (p, m, a) -> {
                    String name = m.getName();
                    if ("close".equals(name) || "commit".equals(name) || "rollback".equals(name)
                            || "setAutoCommit".equals(name)) {
                        return null;
                    }
                    if ("getAutoCommit".equals(name) || "isClosed".equals(name)) {
                        return false;
                    }
                    return defaultValue(m.getReturnType());
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        return null;
    }
}