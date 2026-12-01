package com.smartslot.tools;

import com.smartslot.config.AppConfig;
import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcSchedulingSnapshotRepository;
import com.smartslot.db.DatabaseHealthCheck;
import com.smartslot.db.JdbcFailureDiagnostics;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.dto.SchedulingSnapshot;
import com.smartslot.exception.ConfigurationException;
import com.smartslot.exception.PersistenceException;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.enums.TermStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Optional operator-side read-only JDBC smoke probe. Performs no writes and does not open Swing.
 *
 * <pre>
 * mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ReadOnlyJdbcSmokeProbe"
 * </pre>
 *
 * Exit codes: 0 success, 2 missing/incomplete config, 3 connectivity/health failure, 4 count mismatch.
 * <p>
 * Modes ({@code -Dsmartslot.smoke.mode=...}):
 * <ul>
 *   <li>{@code phase2} (default) — users=0, total=687</li>
 *   <li>{@code phase3-admin} — users=1, total=688 after authorized AdminBootstrap</li>
 * </ul>
 */
public final class ReadOnlyJdbcSmokeProbe {

    /** Phase 2 accepted baseline — includes empty operational tables. */
    private static final Map<String, Integer> PHASE2_BASELINE_COUNTS = Map.ofEntries(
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

    private ReadOnlyJdbcSmokeProbe() {
    }

    public static void main(String[] args) {
        System.out.println("ReadOnlyJdbcSmokeProbe starting (Swing not launched).");
        String mode = System.getProperty("smartslot.smoke.mode", "phase2");
        System.out.println("mode=" + mode);
        try {
            int exitCode = run(mode);
            System.exit(exitCode);
        } catch (ConfigurationException ex) {
            System.err.println("CONFIG_ERROR: " + safeMessage(ex));
            System.err.println("Configure SMARTSLOT_DB_* privately; do not paste passwords into chat.");
            printDiagnostics(ex);
            System.exit(2);
        } catch (PersistenceException ex) {
            System.err.println("PERSISTENCE_ERROR: " + safeMessage(ex));
            printDiagnostics(ex);
            printOperatorHint(ex);
            System.exit(3);
        } catch (Exception ex) {
            System.err.println("UNEXPECTED_ERROR: " + safeMessage(ex));
            printDiagnostics(ex);
            System.exit(3);
        }
    }

    private static int run(String mode) {
        Map<String, Integer> expectedCounts = expectedCountsForMode(mode);
        int expectedTotal = expectedCounts.values().stream().mapToInt(Integer::intValue).sum();

        AppConfig config = AppConfig.fromEnvironment();
        if (!config.isDatabaseConfigComplete()) {
            System.err.println("PENDING: SMARTSLOT_DB_PASSWORD (and related env) not configured.");
            System.err.println("Configure environment privately; do not paste passwords into chat.");
            System.err.println("config=" + config);
            return 2;
        }

        System.out.println("config.user=" + config.getDatabaseUser());
        System.out.println("config.urlContainsSmartSlotDb=" + config.getDatabaseUrl().contains("smartslot_db"));
        System.out.println("config.passwordConfigured=" + config.hasDatabasePassword());

        PersistenceFactory factory = new PersistenceFactory(config);
        DatabaseHealthCheck.DatabaseHealthReport health = factory.getHealthCheck().check();
        System.out.println("health.selectOne=" + health.selectOneSucceeded());
        System.out.println("health.database=" + health.databaseName());
        System.out.println("health.account=" + health.authenticatedAccount());
        System.out.println("health.version=" + health.serverVersion());
        System.out.println("health.ok=" + health.isHealthy());

        if (!health.isHealthy()) {
            System.err.println("FAIL: health check did not confirm smartslot_db via smartslot_app.");
            return 3;
        }

        Map<String, Integer> actual = new LinkedHashMap<>();
        factory.getTransactionManager().executeInTransaction(connection -> {
            for (String table : expectedCounts.keySet()) {
                actual.put(table, count(connection, table));
            }

            List<AcademicTerm> terms = new JdbcAcademicTermDao().findAll(connection);
            AcademicTerm snapshotTerm = terms.stream()
                    .filter(t -> t.getStatus() == TermStatus.ACTIVE)
                    .findFirst()
                    .orElseGet(() -> terms.isEmpty() ? null : terms.getFirst());
            if (snapshotTerm == null) {
                throw new PersistenceException("No academic term available for SchedulingSnapshot load.");
            }
            SchedulingSnapshot snapshot = new JdbcSchedulingSnapshotRepository()
                    .loadForTerm(connection, snapshotTerm.getId());
            System.out.println("snapshot.termId=" + snapshot.getAcademicTerm().getId());
            System.out.println("snapshot.activeBatches=" + snapshot.getActiveBatches().size());
            System.out.println("snapshot.activeSubjects=" + snapshot.getActiveSubjects().size());
            System.out.println("snapshot.activeFaculty=" + snapshot.getActiveFaculty().size());
            System.out.println("snapshot.qualifications=" + snapshot.getQualifications().size());
            System.out.println("snapshot.activeRooms=" + snapshot.getActiveRooms().size());
            System.out.println("snapshot.orderedTeachingSlots=" + snapshot.getOrderedTeachingSlots().size());
            System.out.println("snapshot.availability=" + snapshot.getAvailability().size());
            System.out.println("snapshot.activeRequirements=" + snapshot.getActiveRequirements().size());
            return null;
        });

        boolean countsOk = true;
        int total = 0;
        for (Map.Entry<String, Integer> expected : expectedCounts.entrySet()) {
            int value = actual.getOrDefault(expected.getKey(), -1);
            total += Math.max(value, 0);
            boolean match = value == expected.getValue();
            System.out.println("count." + expected.getKey() + "=" + value
                    + " expected=" + expected.getValue()
                    + " match=" + match);
            if (!match) {
                countsOk = false;
            }
        }
        System.out.println("count.total=" + total + " expected=" + expectedTotal
                + " match=" + (total == expectedTotal));

        if (!countsOk || total != expectedTotal) {
            System.err.println("FAIL: one or more of the 16 baseline table counts did not match mode=" + mode);
            return 4;
        }

        System.out.println("SMOKE_OK: read-only JDBC baseline probe passed for mode=" + mode);
        return 0;
    }

    private static Map<String, Integer> expectedCountsForMode(String mode) {
        if ("phase3-admin".equalsIgnoreCase(mode)) {
            Map<String, Integer> counts = new LinkedHashMap<>(PHASE2_BASELINE_COUNTS);
            counts.put("users", 1);
            return counts;
        }
        if (mode == null || mode.isBlank() || "phase2".equalsIgnoreCase(mode)
                || "PHASE2_BASELINE_ACCEPTANCE".equalsIgnoreCase(mode)) {
            return PHASE2_BASELINE_COUNTS;
        }
        throw new ConfigurationException("Unknown smartslot.smoke.mode: " + mode
                + " (supported: phase2, phase3-admin)");
    }

    private static int count(Connection connection, String table) throws java.sql.SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT COUNT(*) FROM " + table);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static void printDiagnostics(Throwable ex) {
        System.err.println(JdbcFailureDiagnostics.analyze(ex).toConsoleText());
    }

    private static void printOperatorHint(Throwable ex) {
        JdbcFailureDiagnostics.Report report = JdbcFailureDiagnostics.analyze(ex);
        if (report.category() == JdbcFailureDiagnostics.Category.AUTHENTICATION_FAILURE) {
            System.err.println("OPERATOR_HINT: MySQL rejected authentication for smartslot_app.");
            System.err.println("OPERATOR_HINT: Privately verify the password with the mysql client, then reset SMARTSLOT_DB_PASSWORD in this PowerShell session (exact value; no accidental extra characters).");
            System.err.println("OPERATOR_HINT: Do not paste the password into chat.");
        }
    }

    private static String safeMessage(Throwable ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            return ex.getClass().getSimpleName();
        }
        return JdbcFailureDiagnostics.sanitize(message);
    }
}
