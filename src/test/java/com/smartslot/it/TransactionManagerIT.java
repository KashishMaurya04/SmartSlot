package com.smartslot.it;

import com.smartslot.dao.jdbc.JdbcDepartmentDao;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.model.Department;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Transaction manager live checks. The multi-insert success path uses a rare committed
 * fixture with targeted cleanup of test-owned department codes only (never broad deletes,
 * never touches timetables 184/185). Cleanup runs in {@code finally}.
 */
class TransactionManagerIT {

    private static PersistenceFactory factory;

    @BeforeAll
    static void setUp() {
        factory = IntegrationDbSupport.factory();
        IntegrationDbSupport.assertSafeDatabase(factory);
    }

    @Test
    void successfulMultiDaoWork_commitsThenCleanupDeletesOnlyTestRows() {
        String codeA = "TA" + IntegrationDbSupport.uniqueToken().substring(0, 6);
        String codeB = "TB" + IntegrationDbSupport.uniqueToken().substring(0, 6);
        long idA = 0L;
        try {
            idA = factory.getTransactionManager().executeInTransaction(connection -> {
                JdbcDepartmentDao dao = new JdbcDepartmentDao();
                long first = dao.insert(connection, dept(codeA, "Txn A"));
                dao.insert(connection, dept(codeB, "Txn B"));
                return first;
            });
            factory.getTransactionManager().executeInTransaction(connection -> {
                JdbcDepartmentDao dao = new JdbcDepartmentDao();
                assertTrue(dao.findByCode(connection, codeA).isPresent());
                assertTrue(dao.findByCode(connection, codeB).isPresent());
                return null;
            });
            assertTrue(idA > 0);
        } finally {
            deleteTestDepartments(codeA, codeB);
        }
        IntegrationDbSupport.assertBaselineUnchanged(factory);
    }

    @Test
    void intentionalFailure_rollsBackAtomicInsertsAndPreservesCause() {
        String code = "TX" + IntegrationDbSupport.uniqueToken().substring(0, 6);
        AtomicReference<Connection> seen = new AtomicReference<>();

        DataIntegrityException thrown = assertThrows(DataIntegrityException.class, () ->
                factory.getTransactionManager().executeInTransaction(connection -> {
                    seen.set(connection);
                    JdbcDepartmentDao dao = new JdbcDepartmentDao();
                    dao.insert(connection, dept(code, "Should Roll Back"));
                    dao.insert(connection, dept("MCA", "Dup"));
                    return null;
                }));

        assertInstanceOf(java.sql.SQLException.class, thrown.getCause());
        assertTrue(thrown.getCause() instanceof java.sql.SQLException sql
                && (sql.getErrorCode() == 1062 || (sql.getSQLState() != null && sql.getSQLState().startsWith("23"))));

        factory.getTransactionManager().executeInTransaction(connection -> {
            assertTrue(new JdbcDepartmentDao().findByCode(connection, code).isEmpty());
            return null;
        });
        IntegrationDbSupport.assertBaselineUnchanged(factory);
    }

    @Test
    void connectionIsClosedAfterTransaction() throws Exception {
        AtomicBoolean closedAfter = new AtomicBoolean(false);
        AtomicReference<Connection> ref = new AtomicReference<>();
        factory.getTransactionManager().executeInTransaction(connection -> {
            ref.set(connection);
            assertFalse(connection.isClosed());
            return "ok";
        });
        assertTrue(ref.get().isClosed());
        closedAfter.set(ref.get().isClosed());
        assertTrue(closedAfter.get());
        IntegrationDbSupport.assertBaselineUnchanged(factory);
    }

    private static void deleteTestDepartments(String codeA, String codeB) {
        factory.getTransactionManager().executeInTransaction(connection -> {
            try (var ps = connection.prepareStatement("DELETE FROM departments WHERE code IN (?, ?)")) {
                ps.setString(1, codeA);
                ps.setString(2, codeB);
                ps.executeUpdate();
            }
            return null;
        });
    }

    private static Department dept(String code, String name) {
        Department department = new Department();
        department.setCode(code);
        department.setName(name);
        department.setActive(true);
        return department;
    }
}
