package com.smartslot.it.support;

import com.smartslot.db.ConnectionProvider;
import com.smartslot.db.MysqlAdvisoryLocks;
import com.smartslot.exception.DataAccessException;

import javax.sql.DataSource;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.util.Objects;

/**
 * Supplies one shared JDBC connection for service-level Failsafe tests.
 * <p>
 * Outer physical transaction stays open for the test lifetime (never committed via the proxy).
 * Each production {@link com.smartslot.db.TransactionManager} unit of work is isolated with a
 * JDBC savepoint:
 * <ul>
 *   <li>{@code setAutoCommit(false)} while idle → create savepoint (logical begin)</li>
 *   <li>{@code commit()} → {@code releaseSavepoint} (keep work in the outer TX)</li>
 *   <li>{@code rollback()} → {@code rollback(savepoint)} (discard only that unit)</li>
 *   <li>{@code close()} / post-commit {@code setAutoCommit(false)} → lifecycle bookkeeping only</li>
 * </ul>
 * {@code setAutoCommit(true)} is never applied to the physical connection during the test.
 * Call {@link #rollbackAll()} / {@link #close()} in {@code @AfterEach} for full physical rollback
 * and advisory-lock release.
 */
public final class SharedRollbackConnectionProvider implements ConnectionProvider, AutoCloseable {

    private enum LogicalState {
        /** Ready for the next TM unit. */
        IDLE,
        /** Savepoint active for the current TM unit. */
        OPEN,
        /** Commit/rollback completed; waiting for TM close before the next unit. */
        BETWEEN
    }

    private final DataSource dataSource;
    private Connection real;
    private Connection proxy;
    private LogicalState logicalState = LogicalState.IDLE;
    private Savepoint currentSavepoint;
    private int savepointSequence;

    public SharedRollbackConnectionProvider(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    @Override
    public synchronized Connection getConnection() {
        try {
            ensureOpen();
            return proxy;
        } catch (SQLException ex) {
            throw new DataAccessException("Unable to open shared rollback connection.", ex, null);
        }
    }

    public synchronized void rollbackAll() {
        if (real == null) {
            return;
        }
        try {
            if (!real.isClosed()) {
                clearLogicalUnit();
                MysqlAdvisoryLocks.releaseAllLocks(real);
                real.rollback();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Shared rollback failed.", ex, null);
        }
    }

    @Override
    public synchronized void close() {
        if (real == null) {
            return;
        }
        try {
            if (!real.isClosed()) {
                try {
                    clearLogicalUnit();
                    MysqlAdvisoryLocks.releaseAllLocks(real);
                    try {
                        real.rollback();
                    } catch (SQLException rollbackEx) {
                        throw new DataAccessException(
                                "Shared rollback failed during close.", rollbackEx, null);
                    }
                } finally {
                    try {
                        real.setAutoCommit(true);
                    } catch (SQLException ignored) {
                        // still close
                    }
                    real.close();
                }
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to close shared rollback connection.", ex, null);
        } finally {
            real = null;
            proxy = null;
            clearLogicalUnit();
        }
    }

    private void ensureOpen() throws SQLException {
        if (real != null && !real.isClosed()) {
            return;
        }
        real = dataSource.getConnection();
        real.setAutoCommit(false);
        clearLogicalUnit();
        proxy = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                new Handler());
    }

    private void clearLogicalUnit() {
        currentSavepoint = null;
        logicalState = LogicalState.IDLE;
    }

    private void beginLogicalUnit() throws SQLException {
        if (logicalState != LogicalState.IDLE) {
            // OPEN: idempotent begin; BETWEEN: TM restore setAutoCommit(false) after commit/rollback
            return;
        }
        currentSavepoint = real.setSavepoint("smartslot_it_" + (++savepointSequence));
        logicalState = LogicalState.OPEN;
    }

    private void completeLogicalCommit() throws SQLException {
        if (logicalState == LogicalState.OPEN && currentSavepoint != null) {
            try {
                real.releaseSavepoint(currentSavepoint);
            } catch (SQLException ignored) {
                // Driver may reject release; work remains correctly in the outer TX.
            }
        }
        currentSavepoint = null;
        logicalState = LogicalState.BETWEEN;
    }

    private void completeLogicalRollback() throws SQLException {
        if (logicalState == LogicalState.OPEN && currentSavepoint != null) {
            real.rollback(currentSavepoint);
            try {
                real.releaseSavepoint(currentSavepoint);
            } catch (SQLException ignored) {
                // Savepoint may already be cleared by the driver after rollback-to.
            }
        }
        currentSavepoint = null;
        logicalState = LogicalState.BETWEEN;
    }

    private void endLogicalClose() throws SQLException {
        if (logicalState == LogicalState.OPEN && currentSavepoint != null) {
            // Defensive: TM should have rolled back before close on failure paths.
            real.rollback(currentSavepoint);
            try {
                real.releaseSavepoint(currentSavepoint);
            } catch (SQLException ignored) {
                // best-effort
            }
        }
        currentSavepoint = null;
        logicalState = LogicalState.IDLE;
    }

    private final class Handler implements InvocationHandler {
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            String name = method.getName();
            synchronized (SharedRollbackConnectionProvider.this) {
                try {
                    if ("commit".equals(name)) {
                        completeLogicalCommit();
                        return null;
                    }
                    if ("rollback".equals(name)) {
                        if (args != null && args.length == 1 && args[0] instanceof Savepoint) {
                            return method.invoke(real, args);
                        }
                        completeLogicalRollback();
                        return null;
                    }
                    if ("close".equals(name)) {
                        endLogicalClose();
                        return null;
                    }
                    if ("setAutoCommit".equals(name)) {
                        boolean autoCommit = args != null && args.length > 0 && Boolean.TRUE.equals(args[0]);
                        if (!autoCommit) {
                            beginLogicalUnit();
                        }
                        // Never enable auto-commit on the physical connection mid-test.
                        return null;
                    }
                    if ("getAutoCommit".equals(name)) {
                        return Boolean.FALSE;
                    }
                    if ("isClosed".equals(name)) {
                        return Boolean.FALSE;
                    }
                } catch (SQLException ex) {
                    throw ex;
                }
            }
            try {
                return method.invoke(real, args);
            } catch (java.lang.reflect.InvocationTargetException ex) {
                throw ex.getCause() == null ? ex : ex.getCause();
            }
        }
    }
}
