package com.smartslot.db;

import com.smartslot.exception.PersistenceException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Named MySQL advisory locks for application-level serialization of critical writes.
 * <p>
 * Locks are connection-scoped. Prefer {@link #acquireForTransaction(Connection, String)} inside a
 * {@link TransactionManager} unit of work and <em>do not</em> release before commit/rollback —
 * MySQL releases the lock when the connection ends (after TransactionManager closes it).
 * Early {@link #releaseLock} before commit would allow concurrent writers to race.
 * <p>
 * Protects SmartSlot application paths only; direct SQL is not covered.
 */
public final class MysqlAdvisoryLocks {

    public static final String ACTIVE_TERM = "smartslot.term.active";

    private MysqlAdvisoryLocks() {
    }

    public static String timeSlotWeekday(int weekday) {
        return "smartslot.timeslot.weekday." + weekday;
    }

    /** Serializes draft version allocation for one academic term within application paths. */
    public static String timetableVersion(long academicTermId) {
        return "smartslot.timetable.version." + academicTermId;
    }

    /**
     * Acquire a lock for the remainder of the current connection/transaction.
     * Do not release before the surrounding TransactionManager commits or rolls back.
     */
    public static void acquireForTransaction(Connection connection, String lockName) throws SQLException {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(lockName, "lockName");
        if (!tryLock(connection, lockName, 15)) {
            throw new PersistenceException(
                    "Could not acquire coordination lock '" + lockName + "'. Try again shortly.");
        }
    }

    /**
     * @deprecated Prefer {@link #acquireForTransaction}; early release before commit is unsafe.
     */
    @Deprecated
    public static void withLock(Connection connection, String lockName, SqlWork work) throws SQLException {
        acquireForTransaction(connection, lockName);
        work.run();
        // Intentionally do not RELEASE_LOCK here — hold through commit on this connection.
    }

    public static boolean tryLock(Connection connection, String lockName, int timeoutSeconds)
            throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT GET_LOCK(?, ?)")) {
            ps.setString(1, lockName);
            ps.setInt(2, timeoutSeconds);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                int result = rs.getInt(1);
                return !rs.wasNull() && result == 1;
            }
        }
    }

    public static void releaseLock(Connection connection, String lockName) {
        try (PreparedStatement ps = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
            ps.setString(1, lockName);
            try (ResultSet rs = ps.executeQuery()) {
                // ignore
            }
        } catch (SQLException ignored) {
            // best-effort release
        }
    }

    /** Best-effort release of all advisory locks on the connection (test harness cleanup). */
    public static void releaseAllLocks(Connection connection) {
        if (connection == null) {
            return;
        }
        try (PreparedStatement ps = connection.prepareStatement("SELECT RELEASE_ALL_LOCKS()");
             ResultSet rs = ps.executeQuery()) {
            // ignore
        } catch (SQLException ignored) {
            // best-effort
        }
    }

    @FunctionalInterface
    public interface SqlWork {
        void run() throws SQLException;
    }
}
