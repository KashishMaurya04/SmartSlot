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

    /** Phase 2 pre-bootstrap: seed only, zero users, total 687. */
    public static final Map<String, Integer> PHASE2_PRE_BOOTSTRAP_BASELINE =
            com.smartslot.db.AcceptedBaselines.PHASE2_PRE_BOOTSTRAP;

    /**
     * Phase 3 post-bootstrap: exactly one legitimate ACTIVE ADMIN, total 688.
     * Academic and empty operational counts match Phase 2.
     */
    public static final Map<String, Integer> PHASE3_POST_BOOTSTRAP_BASELINE =
            com.smartslot.db.AcceptedBaselines.PHASE3_POST_BOOTSTRAP;

    /**
     * Authoritative expectation for the live Phase 3 Failsafe suite (post-bootstrap).
     * Do not replace with observed live counts.
     */
    public static final Map<String, Integer> EXPECTED_BASELINE = PHASE3_POST_BOOTSTRAP_BASELINE;

    public static final int PHASE2_PRE_BOOTSTRAP_TOTAL = com.smartslot.db.AcceptedBaselines.PHASE2_TOTAL;
    public static final int PHASE3_POST_BOOTSTRAP_TOTAL = com.smartslot.db.AcceptedBaselines.PHASE3_TOTAL;
    /** Expected total for {@link #EXPECTED_BASELINE} (688 after authorized bootstrap). */
    public static final int EXPECTED_TOTAL_RECORDS = PHASE3_POST_BOOTSTRAP_TOTAL;

    public static final List<String> TABLE_ORDER = com.smartslot.db.AcceptedBaselines.TABLE_ORDER;

    private IntegrationDbSupport() {
    }

    public static int totalRecords(Map<String, Integer> counts) {
        return com.smartslot.db.AcceptedBaselines.total(counts);
    }

    /**
     * Accepts only the two explicitly supported baselines. Rejects arbitrary or partial matches.
     */
    public static AcceptedBaseline resolveSupportedBaseline(Map<String, Integer> counts) {
        com.smartslot.db.AcceptedBaselines.Mode mode = com.smartslot.db.AcceptedBaselines.resolve(counts);
        return mode == com.smartslot.db.AcceptedBaselines.Mode.PHASE3_POST_BOOTSTRAP
                ? AcceptedBaseline.PHASE3_POST_BOOTSTRAP
                : AcceptedBaseline.PHASE2_PRE_BOOTSTRAP;
    }

    public static boolean looksLikeLeakedItUsername(String username) {
        return username != null && username.toLowerCase().startsWith("it_");
    }

    public static void requireLiveItMode() {
        if (!"true".equalsIgnoreCase(System.getProperty(IT_MARKER))) {
            throw new IllegalStateException(
                    "Integration tests require -Pdb-it (system property smartslot.db.it=true).");
        }
        // Same precedence as desktop: explicit SMARTSLOT_DB_* else local DPAPI store.
        // Incomplete explicit env does not fall back to local store.
        AppConfig config = resolveLiveItConfig();
        if (!config.isDatabaseConfigComplete()) {
            throw new ConfigurationException(
                    "db-it profile requires complete database configuration "
                            + "(SMARTSLOT_DB_* environment variables or saved DPAPI local settings). "
                            + "Missing credentials must fail the build; do not paste passwords into chat.");
        }
    }

    public static PersistenceFactory factory() {
        requireLiveItMode();
        return new PersistenceFactory(resolveLiveItConfig());
    }

    /** Resolves JDBC config for Failsafe without printing or logging secrets. */
    public static AppConfig resolveLiveItConfig() {
        return com.smartslot.config.AppConfigResolver.createDefault().resolve().config();
    }

    /**
     * Suite entry guard. Strict reference mode requires exact 688 / PHASE3_POST_BOOTSTRAP.
     * Non-reference datasets require explicit managed authorization and an immutable captured baseline.
     * Does not rewrite the strict 688 reference definition to match demonstration totals.
     */
    public static void assertSafeDatabase(PersistenceFactory factory) {
        com.smartslot.it.support.DatasetModeContext.ensureInitialized(factory);
    }

    /**
     * After each IT method: re-assert the active mode's expected counts/fingerprints.
     * Reference → exact 688 map. Managed → captured pre-test snapshot (not a silent recapture).
     */
    public static void assertBaselineUnchanged(PersistenceFactory factory) {
        com.smartslot.it.support.DatasetModeContext.assertUnchanged(factory);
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

    /**
     * Credential-safe fingerprints for all 16 tables.
     * Excludes: password_hash, diagnostic_summary free text dumps, config_snapshot_json secrets,
     * session_group_id randomness (entries use period_offset + resource keys instead).
     */
    public static Map<String, String> academicFingerprints(PersistenceFactory factory) {
        Map<String, String> fingerprints = new LinkedHashMap<>();
        factory.getTransactionManager().executeInTransaction(connection -> {
            fingerprints.put("users", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', id, username, role, status))),0) FROM users"));
            fingerprints.put("academic_terms", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', id, academic_year, term_name, start_date, end_date, status))),0) FROM academic_terms"));
            fingerprints.put("departments", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', code, name, active))),0) FROM departments"));
            fingerprints.put("batches", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', code, programme, semester, student_strength, active))),0) FROM batches"));
            fingerprints.put("faculty", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', faculty_code, full_name, active))),0) FROM faculty"));
            fingerprints.put("subjects", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', code, classification, active))),0) FROM subjects"));
            fingerprints.put("faculty_subjects", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', faculty_id, subject_id))),0) FROM faculty_subjects"));
            fingerprints.put("rooms", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', code, room_type, capacity, active))),0) FROM rooms"));
            fingerprints.put("time_slots", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', weekday, period_number, start_time, end_time))),0) FROM time_slots"));
            fingerprints.put("faculty_availability", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', academic_term_id, faculty_id, time_slot_id, is_available))),0) FROM faculty_availability"));
            fingerprints.put("teaching_requirements", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', academic_term_id, batch_id, subject_id, sessions_per_week, periods_per_session, priority, active))),0) FROM teaching_requirements"));
            fingerprints.put("timetables", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', id, academic_term_id, name, version_number, status, COALESCE(quality_score,0)))),0) FROM timetables"));
            fingerprints.put("timetable_entries", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', timetable_id, teaching_requirement_id, batch_id, subject_id, faculty_id, room_id, time_slot_id, period_offset))),0) FROM timetable_entries"));
            fingerprints.put("faculty_leaves", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', faculty_id, start_date, end_date, leave_type, status))),0) FROM faculty_leaves"));
            fingerprints.put("substitutions", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', id, timetable_entry_id, time_slot_id, substitute_faculty_id, substitution_date, status))),0) FROM substitutions"));
            fingerprints.put("solver_runs", fingerprint(connection,
                    "SELECT COUNT(*), COALESCE(SUM(CRC32(CONCAT_WS('#', id, academic_term_id, COALESCE(timetable_id,0), algorithm_name, status, COALESCE(scheduled_session_count,0)))),0) FROM solver_runs"));
            return null;
        });
        if (fingerprints.size() != 16) {
            throw new IllegalStateException("Expected 16 fingerprints, got " + fingerprints.size());
        }
        return fingerprints;
    }

    /**
     * Identity/health checks without asserting the strict 688 reference baseline.
     * Used by Phase 5 managed-mode IT against the demonstration dataset.
     */
    public static void assertHealthyDatabaseIdentity(PersistenceFactory factory) {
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
        assertLegitimateAdministratorPresent(factory);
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
