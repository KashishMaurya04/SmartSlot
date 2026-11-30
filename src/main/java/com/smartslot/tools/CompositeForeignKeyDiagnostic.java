package com.smartslot.tools;

import com.smartslot.config.AppConfig;
import com.smartslot.db.DatabaseHealthCheck;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.exception.ConfigurationException;
import com.smartslot.exception.TransactionException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Rollback-only diagnostic for MySQL composite self-FK
 * {@code fk_timetables_parent_same_term}.
 * <p>
 * Uses direct prepared SQL (bypasses DAO application safeguards) to observe
 * database-level enforcement with {@code foreign_key_checks=1}.
 *
 * <pre>
 * mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.CompositeForeignKeyDiagnostic"
 * </pre>
 *
 * Exit: 0 rejected (DB enforced), 1 accepted (limitation confirmed), 2 config, 3 other failure.
 * Never commits diagnostic fixtures.
 */
public final class CompositeForeignKeyDiagnostic {

    private static final Map<String, Integer> PHASE2_BASELINE = Map.ofEntries(
            Map.entry("users", 0),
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

    private static final List<String> TABLE_ORDER = List.copyOf(PHASE2_BASELINE.keySet());

    private CompositeForeignKeyDiagnostic() {
    }

    public static void main(String[] args) {
        System.out.println("CompositeForeignKeyDiagnostic starting (rollback-only; Swing not launched).");
        try {
            System.exit(run());
        } catch (ConfigurationException ex) {
            System.err.println("CONFIG_ERROR: " + safe(ex.getMessage()));
            System.err.println("Configure SMARTSLOT_DB_* privately; do not paste passwords into chat.");
            System.exit(2);
        } catch (Exception ex) {
            System.err.println("DIAGNOSTIC_ERROR: " + safe(ex.getMessage()));
            System.exit(3);
        }
    }

    static int run() throws Exception {
        AppConfig config = AppConfig.fromEnvironment().requireCompleteDatabaseConfig();
        PersistenceFactory factory = new PersistenceFactory(config);

        assertSafeBaseline(factory);
        System.out.println("baseline_guard=PASS expected_total=687");

        DiagnosticOutcome outcome = executeRollbackDiagnostic(factory);

        Map<String, Integer> after = tableCounts(factory);
        int total = after.values().stream().mapToInt(Integer::intValue).sum();
        boolean baselineOk = total == 687 && Objects.equals(0, after.get("timetables")) && after.size() == 16;
        for (Map.Entry<String, Integer> expected : PHASE2_BASELINE.entrySet()) {
            if (!Objects.equals(expected.getValue(), after.get(expected.getKey()))) {
                baselineOk = false;
                break;
            }
        }
        System.out.println("post_rollback_total=" + total);
        System.out.println("post_rollback_timetables=" + after.get("timetables"));
        System.out.println("post_rollback_baseline=" + (baselineOk ? "PASS" : "FAIL"));
        if (!baselineOk) {
            System.err.println("Baseline drifted after diagnostic; inspect before further IT.");
            return 3;
        }

        System.out.println("FK_DIAGNOSTIC_RESULT=" + outcome.result());
        if (outcome.sqlState() != null) {
            System.out.println("sql_state=" + outcome.sqlState());
        }
        if (outcome.vendorCode() != null) {
            System.out.println("vendor_code=" + outcome.vendorCode());
        }
        if (outcome.detail() != null) {
            System.out.println("detail=" + outcome.detail());
        }
        System.out.println("innodb_native_foreign_keys_note="
                + "Operator previously reported GLOBAL innodb_native_foreign_keys=OFF; "
                + "this tool does not change that setting.");

        return outcome.acceptedByServer() ? 1 : 0;
    }

    private static void assertSafeBaseline(PersistenceFactory factory) {
        DatabaseHealthCheck.DatabaseHealthReport health = factory.getHealthCheck().check();
        if (!health.isHealthy()) {
            throw new IllegalStateException(
                    "Safety guard failed: database=" + health.databaseName()
                            + " account=" + health.authenticatedAccount());
        }
        if (!"smartslot_db".equalsIgnoreCase(health.databaseName())) {
            throw new IllegalStateException("Expected database smartslot_db, got " + health.databaseName());
        }
        Map<String, Integer> counts = tableCounts(factory);
        for (Map.Entry<String, Integer> expected : PHASE2_BASELINE.entrySet()) {
            Integer actual = counts.get(expected.getKey());
            if (!Objects.equals(expected.getValue(), actual)) {
                throw new IllegalStateException(
                        "Baseline mismatch for " + expected.getKey()
                                + ": expected " + expected.getValue() + " actual " + actual);
            }
        }
    }

    private static Map<String, Integer> tableCounts(PersistenceFactory factory) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        factory.getTransactionManager().executeInTransaction(connection -> {
            for (String table : TABLE_ORDER) {
                try (PreparedStatement ps = connection.prepareStatement("SELECT COUNT(*) FROM " + table);
                     ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    counts.put(table, rs.getInt(1));
                }
            }
            return null;
        });
        return counts;
    }

    private static DiagnosticOutcome executeRollbackDiagnostic(PersistenceFactory factory) {
        Connection connection = factory.getConnectionProvider().getConnection();
        boolean originalAutoCommit = true;
        Throwable failure = null;
        DiagnosticOutcome outcome = null;
        try {
            originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            assertSessionIntegrityEnforced(connection);

            try (PreparedStatement identity = connection.prepareStatement(
                    "SELECT DATABASE() AS db_name, CURRENT_USER() AS acct");
                 ResultSet rs = identity.executeQuery()) {
                rs.next();
                System.out.println("database=" + rs.getString("db_name"));
                System.out.println("account=" + rs.getString("acct"));
            }

            long termA;
            long termB;
            try (PreparedStatement terms = connection.prepareStatement(
                    "SELECT id FROM academic_terms ORDER BY id ASC LIMIT 2");
                 ResultSet rs = terms.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("Need academic_terms row for term A.");
                }
                termA = rs.getLong(1);
                if (!rs.next()) {
                    throw new IllegalStateException("Need a second academic_terms row for term B.");
                }
                termB = rs.getLong(1);
            }
            System.out.println("term_a=" + termA);
            System.out.println("term_b=" + termB);

            String token = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
            String parentName = "FKDIAG_PARENT_" + token;
            String childName = "FKDIAG_CHILD_" + token;

            long parentId;
            try (PreparedStatement insertParent = connection.prepareStatement(
                    "INSERT INTO timetables (academic_term_id, name, version_number, parent_timetable_id, status) "
                            + "VALUES (?, ?, ?, NULL, 'DRAFT')",
                    Statement.RETURN_GENERATED_KEYS)) {
                insertParent.setLong(1, termA);
                insertParent.setString(2, parentName);
                insertParent.setInt(3, 880_001);
                insertParent.executeUpdate();
                try (ResultSet keys = insertParent.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new IllegalStateException("Parent insert produced no generated key.");
                    }
                    parentId = keys.getLong(1);
                }
            }
            System.out.println("parent_inserted_id=" + parentId + " term=" + termA);

            try (PreparedStatement insertChild = connection.prepareStatement(
                    "INSERT INTO timetables (academic_term_id, name, version_number, parent_timetable_id, status) "
                            + "VALUES (?, ?, ?, ?, 'DRAFT')")) {
                insertChild.setLong(1, termB);
                insertChild.setString(2, childName);
                insertChild.setInt(3, 880_002);
                insertChild.setLong(4, parentId);
                insertChild.executeUpdate();
            }

            try (PreparedStatement inspect = connection.prepareStatement(
                    "SELECT child.id AS child_id, child.academic_term_id AS child_term, "
                            + "child.parent_timetable_id AS parent_id, parent.academic_term_id AS parent_term "
                            + "FROM timetables child "
                            + "INNER JOIN timetables parent ON parent.id = child.parent_timetable_id "
                            + "WHERE child.name = ? AND child.academic_term_id <> parent.academic_term_id")) {
                inspect.setString(1, childName);
                try (ResultSet rs = inspect.executeQuery()) {
                    if (!rs.next()) {
                        outcome = DiagnosticOutcome.accepted(
                                "Server accepted INSERT but cross-term join found no row (unexpected).");
                    } else {
                        outcome = DiagnosticOutcome.accepted(
                                "cross_term_confirmed child_id=" + rs.getLong("child_id")
                                        + " child_term=" + rs.getLong("child_term")
                                        + " parent_id=" + rs.getLong("parent_id")
                                        + " parent_term=" + rs.getLong("parent_term"));
                    }
                }
            }
        } catch (SQLException sql) {
            outcome = DiagnosticOutcome.rejected(sql.getSQLState(), sql.getErrorCode(), sanitizeSqlMessage(sql));
        } catch (Throwable ex) {
            failure = ex;
        } finally {
            closeRollbackOnly(connection, originalAutoCommit, failure);
        }
        if (failure != null) {
            sneakyThrow(failure);
        }
        if (outcome == null) {
            throw new IllegalStateException("Diagnostic produced no outcome.");
        }
        return outcome;
    }

    private static void assertSessionIntegrityEnforced(Connection connection) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT @@SESSION.foreign_key_checks AS fk_checks, @@SESSION.unique_checks AS uq_checks");
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                throw new IllegalStateException("Unable to read SESSION foreign_key_checks/unique_checks.");
            }
            int fk = rs.getInt("fk_checks");
            int uq = rs.getInt("uq_checks");
            System.out.println("session_foreign_key_checks=" + fk);
            System.out.println("session_unique_checks=" + uq);
            if (fk != 1 || uq != 1) {
                throw new IllegalStateException(
                        "SESSION integrity checks must be enabled, but foreign_key_checks="
                                + fk + " unique_checks=" + uq);
            }
        }
    }

    private static void closeRollbackOnly(Connection connection, boolean originalAutoCommit, Throwable primary) {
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
                if (rollbackFailure == null) {
                    try {
                        connection.setAutoCommit(originalAutoCommit);
                    } catch (SQLException ignored) {
                        // discard
                    }
                }
                connection.close();
            }
        } catch (SQLException closeEx) {
            TransactionException wrapped =
                    new TransactionException("Failed to close FK diagnostic connection.", closeEx);
            if (primary != null) {
                primary.addSuppressed(wrapped);
            } else if (rollbackFailure != null) {
                wrapped.addSuppressed(rollbackFailure);
                throw wrapped;
            } else {
                throw wrapped;
            }
        }
        if (rollbackFailure != null) {
            TransactionException wrapped = new TransactionException(
                    "Rollback failed during FK diagnostic; connection discarded without restoring auto-commit.",
                    rollbackFailure);
            if (primary != null) {
                primary.addSuppressed(wrapped);
            } else {
                throw wrapped;
            }
        }
    }

    private static String sanitizeSqlMessage(SQLException sql) {
        String message = sql.getMessage() == null ? "" : sql.getMessage().replaceAll("\\s+", " ").trim();
        if (message.length() > 240) {
            message = message.substring(0, 240) + "...";
        }
        if (message.toLowerCase().contains("fk_timetables_parent_same_term")) {
            return "constraint=fk_timetables_parent_same_term; " + message;
        }
        return message;
    }

    private static String safe(String message) {
        if (message == null) {
            return "(no message)";
        }
        return message.replaceAll("(?i)password\\s*=\\s*[^,&\\s]+", "password=***");
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void sneakyThrow(Throwable failure) throws T {
        throw (T) failure;
    }

    private record DiagnosticOutcome(
            String result,
            boolean acceptedByServer,
            String sqlState,
            Integer vendorCode,
            String detail) {

        static DiagnosticOutcome rejected(String sqlState, int vendorCode, String detail) {
            return new DiagnosticOutcome("REJECTED", false, sqlState, vendorCode, detail);
        }

        static DiagnosticOutcome accepted(String detail) {
            return new DiagnosticOutcome("ACCEPTED", true, null, null, detail);
        }
    }
}
