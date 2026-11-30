package com.smartslot.dao.support;

import com.smartslot.exception.DataIntegrityException;
import com.smartslot.model.Timetable;
import com.smartslot.model.enums.TimetableStatus;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimetableParentConsistencyTest {

    @Test
    void nullParent_isAllowedWithoutLookup() {
        Connection connection = stubConnection(null, null);
        Timetable root = timetable(null, 4L, null);
        assertDoesNotThrow(() -> TimetableParentConsistency.validateForWrite(connection, root));
    }

    @Test
    void sameTermParent_isAllowed() {
        Connection connection = stubConnection(10L, 4L);
        Timetable child = timetable(null, 4L, 10L);
        assertDoesNotThrow(() -> TimetableParentConsistency.validateForWrite(connection, child));
    }

    @Test
    void crossTermParent_isRejected() {
        Connection connection = stubConnection(10L, 5L);
        Timetable child = timetable(null, 4L, 10L);
        DataIntegrityException ex = assertThrows(DataIntegrityException.class,
                () -> TimetableParentConsistency.validateForWrite(connection, child));
        assertTrue(ex.getMessage().contains("same academic_term_id"));
    }

    @Test
    void missingParent_isRejected() {
        Connection connection = stubConnection(null, null);
        Timetable child = timetable(null, 4L, 999L);
        DataIntegrityException ex = assertThrows(DataIntegrityException.class,
                () -> TimetableParentConsistency.validateForWrite(connection, child));
        assertTrue(ex.getMessage().contains("does not exist"));
    }

    @Test
    void selfParent_isRejected() {
        Connection connection = stubConnection(7L, 4L);
        Timetable self = timetable(7L, 4L, 7L);
        DataIntegrityException ex = assertThrows(DataIntegrityException.class,
                () -> TimetableParentConsistency.validateForWrite(connection, self));
        assertTrue(ex.getMessage().contains("itself"));
    }

    @Test
    void updatePath_sameTermParent_isAllowed() {
        Connection connection = stubConnection(10L, 4L);
        Timetable existing = timetable(20L, 4L, 10L);
        assertDoesNotThrow(() -> TimetableParentConsistency.validateForWrite(connection, existing));
    }

    @Test
    void updatePath_crossTermParent_isRejected() {
        Connection connection = stubConnection(10L, 5L);
        Timetable existing = timetable(20L, 4L, 10L);
        assertThrows(DataIntegrityException.class,
                () -> TimetableParentConsistency.validateForWrite(connection, existing));
    }

    private static Timetable timetable(Long id, long termId, Long parentId) {
        Timetable t = new Timetable();
        t.setId(id);
        t.setAcademicTermId(termId);
        t.setName("unit");
        t.setVersionNumber(1);
        t.setParentTimetableId(parentId);
        t.setStatus(TimetableStatus.DRAFT);
        t.setQualityScore(BigDecimal.TEN);
        return t;
    }

    /**
     * @param parentIdWhenFound null means SELECT returns empty (missing parent)
     * @param parentTermId      term returned when parent exists
     */
    private static Connection stubConnection(Long parentIdWhenFound, Long parentTermId) {
        AtomicLong boundParentId = new AtomicLong();
        AtomicBoolean nextCalled = new AtomicBoolean(false);
        AtomicReference<PreparedStatement> psHolder = new AtomicReference<>();

        ResultSet rs = (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "next" -> {
                        if (parentIdWhenFound == null) {
                            yield false;
                        }
                        if (!nextCalled.getAndSet(true) && boundParentId.get() == parentIdWhenFound) {
                            yield true;
                        }
                        yield false;
                    }
                    case "getLong" -> parentTermId == null ? 0L : parentTermId;
                    case "close" -> null;
                    case "isClosed" -> false;
                    default -> throw new UnsupportedOperationException(method.getName());
                });

        PreparedStatement ps = (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "setLong" -> {
                        boundParentId.set((Long) args[1]);
                        nextCalled.set(false);
                        yield null;
                    }
                    case "executeQuery" -> rs;
                    case "close" -> null;
                    case "isClosed" -> false;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        psHolder.set(ps);

        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "prepareStatement" -> {
                        String sql = (String) args[0];
                        if (!sql.contains("FROM timetables") || !sql.contains("FOR UPDATE")) {
                            throw new SQLException("Unexpected SQL: " + sql);
                        }
                        yield psHolder.get();
                    }
                    case "close" -> null;
                    case "isClosed" -> false;
                    case "toString" -> "StubConnection";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
