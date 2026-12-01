package com.smartslot.it;

import com.smartslot.config.AppConfig;
import com.smartslot.db.ConnectionProvider;
import com.smartslot.db.DatabaseHealthCheck;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.exception.ConfigurationException;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.exception.PersistenceException;
import com.smartslot.exception.TransactionException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Shared helpers for Stage 2G Failsafe tests against live smartslot_db.
 * <p>
 * Fixture helper {@link #runInRollback} always rolls back — including when an
 * {@link Error}/{@link AssertionError} escapes the callback — and rolls back
 * <em>before</em> restoring auto-commit (restoring auto-commit first can commit).
 */
public final class IntegrationDbSupport {

    public static final String IT_MARKER = "smartslot.db.it";

    /**
     * Explicitly supported integration baselines.
     * Live Phase 3 Failsafe expects {@link #PHASE3_POST_BOOTSTRAP} after authorized AdminBootstrap.
     * {@link #PHASE2_PRE_BOOTSTRAP} remains the historical Stage 2D seed-only state.
     */
    public enum AcceptedBaseline {
        PHASE2_PRE_BOOTSTRAP,
        PHASE3_POST_BOOTSTRAP
    }

    /**
     * Shared academic + operational seed counts (Stage 2D). Users are baseline-mode specific.
     */
    private static final Map<String, Integer> ACADEMIC_AND_OPERATIONAL_COUNTS = Map.ofEntries(
            Map.entry("academic_terms", 2),
            Map.entry("departments", 3),
            Map.entry("batches", 5),
            Map.entry("faculty", 15),
            Map.entry("subjects", 17),
            Map.entry("faculty_subjects", 47),
            Map.entry("rooms", 8),
            Map.entry("time_slots", 35),
            Map.entry("faculty_availability", 525),
            Map.entry("teaching_requirements", 25),
            Map.entry("timetables", 0),
            Map.entry("timetable_entries", 0),
            Map.entry("faculty_leaves", 5),
            Map.entry("substitutions", 0),
            Map.entry("solver_runs", 0));

    /** Phase 2 pre-bootstrap: seed only, zero users, total 687. */
    public static final Map<String, Integer> PHASE2_PRE_BOOTSTRAP_BASELINE = baselineWithUsers(0);

    /**
     * Phase 3 post-bootstrap: exactly one legitimate ACTIVE ADMIN, total 688.
     * Academic and empty operational counts match Phase 2.
     */
    public static final Map<String, Integer> PHASE3_POST_BOOTSTRAP_BASELINE = baselineWithUsers(1);

    /**
     * Authoritative expectation for the live Phase 3 Failsafe suite (post-bootstrap).
     * Do not replace with observed live counts.
     */
    public static final Map<String, Integer> EXPECTED_BASELINE = PHASE3_POST_BOOTSTRAP_BASELINE;

    public static final int PHASE2_PRE_BOOTSTRAP_TOTAL = totalRecords(PHASE2_PRE_BOOTSTRAP_BASELINE);
    public static final int PHASE3_POST_BOOTSTRAP_TOTAL = totalRecords(PHASE3_POST_BOOTSTRAP_BASELINE);
    /** Expected total for {@link #EXPECTED_BASELINE} (688 after authorized bootstrap). */
    public static final int EXPECTED_TOTAL_RECORDS = PHASE3_POST_BOOTSTRAP_TOTAL;

    public static final List<String> TABLE_ORDER = List.copyOf(EXPECTED_BASELINE.keySet());

    private IntegrationDbSupport() {
    }

    private static Map<String, Integer> baselineWithUsers(int users) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("users", users);
        counts.putAll(ACADEMIC_AND_OPERATIONAL_COUNTS);
        return Map.copyOf(counts);
    }

    public static int totalRecords(Map<String, Integer> counts) {
        return counts.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * Accepts only the two explicitly supported baselines. Rejects arbitrary or partial matches.
     */
    public static AcceptedBaseline resolveSupportedBaseline(Map<String, Integer> counts) {
        if (PHASE3_POST_BOOTSTRAP_BASELINE.equals(counts)) {
            return AcceptedBaseline.PHASE3_POST_BOOTSTRAP;
        }
        if (PHASE2_PRE_BOOTSTRAP_BASELINE.equals(counts)) {
            return AcceptedBaseline.PHASE2_PRE_BOOTSTRAP;
        }
        throw new IllegalStateException(
                "Unsupported database baseline state. Accepted totals are "
                        + PHASE2_PRE_BOOTSTRAP_TOTAL + " (users=0) or "
                        + PHASE3_POST_BOOTSTRAP_TOTAL + " (users=1 ACTIVE ADMIN). Observed="
                        + counts);
    }

    public static boolean looksLikeLeakedItUsername(String username) {
        return username != null && username.toLowerCase().startsWith("it_");
    }

    public static void requireLiveItMode() {
        if (!"true".equalsIgnoreCase(System.getProperty(IT_MARKER))) {
            throw new IllegalStateException(
                    "Integration tests require -Pdb-it (system property smartslot.db.it=true).");
        }
        AppConfig config = AppConfig.fromEnvironment();
        if (!config.isDatabaseConfigComplete()) {
            throw new ConfigurationException(
                    "db-it profile requires SMARTSLOT_DB_PASSWORD (and related env). "
                            + "Missing credentials must fail the build; do not paste passwords into chat.");
        }
    }

    public static PersistenceFactory factory() {
        requireLiveItMode();
        return new PersistenceFactory(AppConfig.fromEnvironment());
    }

    public static void assertSafeDatabase(PersistenceFactory factory) {
        DatabaseHealthCheck.DatabaseHealthReport health = factory.getHealthCheck().check();
        if (!health.isHealthy()) {
            throw new IllegalStateException(
                    "Safety guard failed: database=" + health.databaseName()
                            + " account=" + health.authenticatedAccount()
                            + " selectOne=" + health.selectOneSucceeded());
        }
        factory.getTransactionManager().executeInTransaction(connection -> {
            assertSessionIntegrityEnforced(connection);
            int crossTermParents = countCrossTermParents(connection);
            if (crossTermParents != 0) {
                throw new IllegalStateException(
                        "Safety guard failed: found " + crossTermParents
                                + " timetable row(s) with cross-term parent_timetable_id.");
            }
            return null;
        });
        Map<String, Integer> counts = tableCounts(factory);
        if (counts.size() != 16) {
            throw new IllegalStateException("Expected 16 tables, found " + counts.size());
        }
        AcceptedBaseline resolved = resolveSupportedBaseline(counts);
        if (resolved != AcceptedBaseline.PHASE3_POST_BOOTSTRAP) {
            throw new IllegalStateException(
                    "Phase 3 Failsafe requires post-bootstrap baseline (users=1, total="
                            + PHASE3_POST_BOOTSTRAP_TOTAL + "), but resolved " + resolved);
        }
        for (Map.Entry<String, Integer> expected : EXPECTED_BASELINE.entrySet()) {
            Integer actual = counts.get(expected.getKey());
            if (!Objects.equals(expected.getValue(), actual)) {
                throw new IllegalStateException(
                        "Baseline mismatch for " + expected.getKey()
                                + ": expected " + expected.getValue() + " actual " + actual);
            }
        }
        assertLegitimateAdministratorPresent(factory);
    }

    /**
     * Ensures the single users row is a legitimate ADMIN account, not a leaked IT fixture.
     * Does not delete or modify the administrator.
     */
    public static void assertLegitimateAdministratorPresent(PersistenceFactory factory) {
        factory.getTransactionManager().executeInTransaction(
                (com.smartslot.db.TransactionCallback<Void>) connection -> {
                    try (PreparedStatement ps = connection.prepareStatement(
                            "SELECT username, role, status FROM users");
                         ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException(
                                    "Safety guard failed: expected one administrator, found none.");
                        }
                        String username = rs.getString("username");
                        String role = rs.getString("role");
                        String status = rs.getString("status");
                        if (rs.next()) {
                            throw new IllegalStateException(
                                    "Safety guard failed: more than one users row present.");
                        }
                        if (looksLikeLeakedItUsername(username)) {
                            throw new IllegalStateException(
                                    "Safety guard failed: users row looks like a leaked IT fixture ("
                                            + username + ").");
                        }
                        if (!"ADMIN".equals(role) || !"ACTIVE".equals(status)) {
                            throw new IllegalStateException(
                                    "Safety guard failed: expected ACTIVE ADMIN, found role="
                                            + role + " status=" + status);
                        }
                    }
                    return null;
                });
    }

    /**
     * Abort mutation fixtures if the session has integrity checks disabled.
     * SmartSlot never sets these variables; this detects hostile/session drift.
     */
    public static void assertSessionIntegrityEnforced(Connection connection) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT @@SESSION.foreign_key_checks AS fk_checks, @@SESSION.unique_checks AS uq_checks");
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new IllegalStateException("Unable to read SESSION foreign_key_checks/unique_checks.");
            }
            int fk = rs.getInt("fk_checks");
            int uq = rs.getInt("uq_checks");
            if (fk != 1 || uq != 1) {
                throw new IllegalStateException(
                        "SESSION integrity checks must be enabled for IT mutations, but foreign_key_checks="
                                + fk + " unique_checks=" + uq);
            }
        }
    }

    public static int countCrossTermParents(Connection connection) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT COUNT(*) FROM timetables child "
                        + "INNER JOIN timetables parent ON parent.id = child.parent_timetable_id "
                        + "WHERE child.academic_term_id <> parent.academic_term_id");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    public static Map<String, Integer> tableCounts(PersistenceFactory factory) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        factory.getTransactionManager().executeInTransaction(connection -> {
            for (String table : TABLE_ORDER) {
                counts.put(table, count(connection, table));
            }
            return null;
        });
        return counts;
    }

    public static int count(Connection connection, String table) throws SQLException {
        // Table names are fixed constants from EXPECTED_BASELINE — never user input.
        try (PreparedStatement ps = connection.prepareStatement("SELECT COUNT(*) FROM " + table);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    public static Map<String, String> academicFingerprints(PersistenceFactory factory) {
        Map<String, String> fingerprints = new LinkedHashMap<>();
        factory.getTransactionManager().executeInTransaction(connection -> {
            fingerprints.put("departments", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', code, name, active))),0) FROM departments"));
            fingerprints.put("batches", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', code, programme, semester, student_strength, active))),0) FROM batches"));
            fingerprints.put("faculty", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', faculty_code, full_name, active))),0) FROM faculty"));
            fingerprints.put("subjects", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', code, classification, active))),0) FROM subjects"));
            fingerprints.put("rooms", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', code, room_type, capacity, active))),0) FROM rooms"));
            fingerprints.put("time_slots", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', weekday, period_number, start_time, end_time))),0) FROM time_slots"));
            fingerprints.put("teaching_requirements", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', academic_term_id, batch_id, subject_id, sessions_per_week, periods_per_session, priority, active))),0) FROM teaching_requirements"));
            fingerprints.put("faculty_availability", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', academic_term_id, faculty_id, time_slot_id, is_available))),0) FROM faculty_availability"));
            fingerprints.put("faculty_leaves", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', faculty_id, start_date, end_date, leave_type, status))),0) FROM faculty_leaves"));
            return null;
        });
        return fingerprints;
    }

    private static String fingerprint(Connection connection, String sql) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1) + ":" + rs.getLong(2);
        }
    }

    public static String uniqueToken() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

    /**
     * Runs work on a dedicated connection and always rolls back.
     * Rolls back on success, {@link Exception}, and {@link Error} (including assertion failures).
     * Rollback is performed before restoring auto-commit to avoid accidental commit.
     */
    public static void runInRollback(PersistenceFactory factory, TransactionManagerCallback callback) {
        runInRollback(factory.getConnectionProvider(), callback, true);
    }

    /** Overload for offline harness regression tests with a stub connection provider. */
    public static void runInRollback(ConnectionProvider connectionProvider, TransactionManagerCallback callback) {
        runInRollback(connectionProvider, callback, false);
    }

    private static void runInRollback(
            ConnectionProvider connectionProvider,
            TransactionManagerCallback callback,
            boolean enforceSessionIntegrityChecks) {
        Connection connection = connectionProvider.getConnection();
        boolean originalAutoCommit = true;
        Throwable failure = null;
        try {
            originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            if (enforceSessionIntegrityChecks) {
                assertSessionIntegrityEnforced(connection);
            }
            callback.doWork(connection);
        } catch (Throwable ex) {
            failure = ex;
        } finally {
            closeRollbackOnly(connection, originalAutoCommit, failure);
        }
        if (failure != null) {
            sneakyThrow(failure);
        }
    }

    public static void expectIntegrityFailure(PersistenceFactory factory, TransactionManagerCallback callback) {
        try {
            runInRollback(factory, callback);
            throw new AssertionError("Expected integrity failure, but operation succeeded.");
        } catch (DataIntegrityException expected) {
            // Mapped integrity / CHECK / FK / UNIQUE failure — fixture rolled back.
        } catch (PersistenceException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof SQLException sql
                    && (sql.getErrorCode() == 3819
                    || sql.getErrorCode() == 1062
                    || sql.getErrorCode() == 1452
                    || (sql.getSQLState() != null && sql.getSQLState().startsWith("23")))) {
                return;
            }
            throw ex;
        }
    }

    private static void closeRollbackOnly(
            Connection connection,
            boolean originalAutoCommit,
            Throwable primaryFailure) {
        if (connection == null) {
            return;
        }
        SQLException rollbackFailure = null;
        try {
            if (!connection.isClosed()) {
                try {
                    connection.rollback();
                } catch (SQLException ex) {
                    rollbackFailure = ex;
                }
                // Never restore auto-commit after a failed rollback — that can commit unresolved work.
                if (rollbackFailure == null) {
                    try {
                        connection.setAutoCommit(originalAutoCommit);
                    } catch (SQLException ignored) {
                        // still close / discard
                    }
                }
                connection.close();
            }
        } catch (SQLException closeEx) {
            TransactionException wrapped = new TransactionException(
                    "Failed to close integration rollback connection.", closeEx);
            if (primaryFailure != null) {
                primaryFailure.addSuppressed(wrapped);
            } else if (rollbackFailure != null) {
                wrapped.addSuppressed(rollbackFailure);
                throw wrapped;
            } else {
                throw wrapped;
            }
        }
        if (rollbackFailure != null) {
            TransactionException wrapped = new TransactionException(
                    "Rollback failed while cleaning integration fixtures; connection discarded without restoring auto-commit.",
                    rollbackFailure);
            if (primaryFailure != null) {
                primaryFailure.addSuppressed(wrapped);
            } else {
                throw wrapped;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void sneakyThrow(Throwable failure) throws T {
        throw (T) failure;
    }

    @FunctionalInterface
    public interface TransactionManagerCallback {
        void doWork(Connection connection) throws Exception;
    }
}
