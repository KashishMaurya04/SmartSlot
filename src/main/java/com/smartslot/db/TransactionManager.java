package com.smartslot.db;

import com.smartslot.dao.support.SqlExceptionTranslator;
import com.smartslot.exception.DataAccessException;
import com.smartslot.exception.PersistenceException;
import com.smartslot.exception.TransactionException;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Owns transaction boundaries for multi-DAO units of work.
 * <p>
 * Participating DAO methods must accept the provided {@link Connection} and must not
 * commit, rollback, or close it. Nested transactions are not supported.
 * <p>
 * On any failure — including {@link Error}/{@link AssertionError} — the transaction is
 * rolled back before auto-commit is restored. Restoring auto-commit with a pending
 * transaction can commit in JDBC/MySQL drivers.
 * <p>
 * MySQL DDL may implicitly commit and is outside this manager's scope.
 */
public final class TransactionManager {

    private final ConnectionProvider connectionProvider;

    public TransactionManager(ConnectionProvider connectionProvider) {
        this.connectionProvider = Objects.requireNonNull(connectionProvider, "connectionProvider");
    }

    public <T> T executeInTransaction(TransactionCallback<T> callback) {
        Objects.requireNonNull(callback, "callback");
        Connection connection = connectionProvider.getConnection();
        boolean originalAutoCommit = true;
        boolean completed = false;
        Throwable failure = null;
        T result = null;
        try {
            originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            result = callback.doInTransaction(connection);
            connection.commit();
            completed = true;
            return result;
        } catch (PersistenceException ex) {
            failure = ex;
        } catch (SQLException ex) {
            failure = SqlExceptionTranslator.translate("Transactional SQL execution failed.", ex);
        } catch (RuntimeException ex) {
            failure = ex;
        } catch (Exception ex) {
            failure = new DataAccessException("Unexpected transactional failure.", ex, null);
        } catch (Error error) {
            failure = error;
        } finally {
            boolean rollbackFailed = false;
            if (!completed) {
                rollbackFailed = rollbackQuietly(connection, failure);
            }
            restoreAndClose(connection, originalAutoCommit, failure, rollbackFailed);
        }
        if (failure instanceof RuntimeException runtime) {
            throw runtime;
        }
        if (failure instanceof Error error) {
            throw error;
        }
        throw new DataAccessException("Unexpected transactional failure.", failure, null);
    }

    public void executeInTransaction(ThrowingConsumer<Connection> callback) {
        executeInTransaction(connection -> {
            callback.accept(connection);
            return null;
        });
    }

    @FunctionalInterface
    public interface ThrowingConsumer<T> {
        void accept(T value) throws SQLException;
    }

    /**
     * @return {@code true} if rollback threw; connection must be discarded without restoring auto-commit
     */
    private static boolean rollbackQuietly(Connection connection, Throwable primary) {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.rollback();
            }
            return false;
        } catch (SQLException rollbackEx) {
            TransactionException wrapped =
                    new TransactionException("Rollback failed after transactional error.", rollbackEx);
            if (primary != null) {
                primary.addSuppressed(wrapped);
            }
            return true;
        }
    }

    private static void restoreAndClose(
            Connection connection,
            boolean originalAutoCommit,
            Throwable primary,
            boolean rollbackFailed) {
        if (connection == null) {
            return;
        }
        try {
            if (!connection.isClosed()) {
                // If rollback already failed, do not restore auto-commit (may commit unresolved work).
                if (!rollbackFailed) {
                    try {
                        connection.setAutoCommit(originalAutoCommit);
                    } catch (SQLException ignored) {
                        // Closing is still required.
                    }
                }
                connection.close();
            }
        } catch (SQLException ex) {
            TransactionException wrapped = new TransactionException("Failed to close transactional connection.", ex);
            if (primary != null) {
                primary.addSuppressed(wrapped);
            } else {
                throw wrapped;
            }
        }
    }
}
