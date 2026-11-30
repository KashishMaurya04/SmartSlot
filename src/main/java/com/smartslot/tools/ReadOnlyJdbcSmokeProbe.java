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
 * Phase 2 baseline mode expects all 16 tables at the accepted Stage 2D counts (687 total).
 * Later development may legitimately populate operational tables; use baseline mode only for Phase 2 closure.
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
        System.out.println("mode=PHASE2_BASELINE_ACCEPTANCE");
        try {
            int exitCode = run();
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

    private static int run() {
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
            for (String table : PHASE2_BASELINE_COUNTS.keySet()) {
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
        for (Map.Entry<String, Integer> expected : PHASE2_BASELINE_COUNTS.entrySet()) {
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
        System.out.println("count.total=" + total + " expected=687 match=" + (total == 687));

        if (!countsOk || total != 687) {
            System.err.println("FAIL: one or more of the 16 Phase 2 baseline table counts did not match.");
            return 4;
        }

        System.out.println("SMOKE_OK: read-only JDBC Phase 2 baseline probe passed.");
        return 0;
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
