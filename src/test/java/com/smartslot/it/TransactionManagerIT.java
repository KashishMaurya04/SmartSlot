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

        // Rare committed fixture path with targeted cleanup (no broad deletes).
        long idA = factory.getTransactionManager().executeInTransaction(connection -> {
            JdbcDepartmentDao dao = new JdbcDepartmentDao();
            Department a = dept(codeA, "Txn A");
            Department b = dept(codeB, "Txn B");
            long first = dao.insert(connection, a);
            dao.insert(connection, b);
            return first;
        });

        factory.getTransactionManager().executeInTransaction(connection -> {
            JdbcDepartmentDao dao = new JdbcDepartmentDao();
            assertTrue(dao.findByCode(connection, codeA).isPresent());
            assertTrue(dao.findByCode(connection, codeB).isPresent());
            try (var ps = connection.prepareStatement("DELETE FROM departments WHERE code IN (?, ?)")) {
                ps.setString(1, codeA);
                ps.setString(2, codeB);
                assertEquals(2, ps.executeUpdate());
            }
            return null;
        });

        assertTrue(idA > 0);
        IntegrationDbSupport.assertSafeDatabase(factory);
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
                    // Duplicate MCA forces integrity failure after prior insert.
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
        IntegrationDbSupport.assertSafeDatabase(factory);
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
    }

    private static Department dept(String code, String name) {
        Department department = new Department();
        department.setCode(code);
        department.setName(name);
        department.setActive(true);
        return department;
    }
}
