package com.smartslot.tools;

import com.smartslot.config.AppConfig;
import com.smartslot.db.AcceptedBaselines;
import com.smartslot.db.DatabaseHealthCheck;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.exception.ConfigurationException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Read-only operator audit for managed demonstration datasets.
 * Performs SELECT-only probes; never INSERT/UPDATE/DELETE/DDL.
 * <p>
 * Modes ({@code -Dsmartslot.audit.mode=...}):
 * <ul>
 *   <li>{@code verify} — identity, 16 counts (current demo <strong>883</strong>),
 *       drafts 184/185/212, solver runs 109/110/155</li>
 *   <li>{@code capture} — write credential-safe counts+fingerprints to {@code -Dsmartslot.audit.out=path}
 *       (store under {@code _evidence/}, never under {@code target/})</li>
 *   <li>{@code compare} — compare {@code -Dsmartslot.audit.before=} vs {@code -Dsmartslot.audit.after=}</li>
 * </ul>
 * Strict reference baseline remains {@link AcceptedBaselines#PHASE3_TOTAL} (688).
 * Historical demonstration evidence {@link #DEMO_818_COUNTS} is retained and not used by verify.
 */
public final class ManagedDatasetAudit {

    public static final String MODE_PROPERTY = "smartslot.audit.mode";
    public static final String OUT_PROPERTY = "smartslot.audit.out";
    public static final String BEFORE_PROPERTY = "smartslot.audit.before";
    public static final String AFTER_PROPERTY = "smartslot.audit.after";

    public static final String MODE_VERIFY = "verify";
    public static final String MODE_CAPTURE = "capture";
    public static final String MODE_COMPARE = "compare";

    /** Recommended root for audit files (gitignored; survives {@code mvn clean}). */
    public static final String EVIDENCE_ROOT = "_evidence";

    /** Historical operator-accepted demonstration totals (818). Retained for evidence only. */
    public static final Map<String, Integer> DEMO_818_COUNTS = Map.ofEntries(
            Map.entry("users", 1),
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
            Map.entry("timetables", 2),
            Map.entry("timetable_entries", 126),
            Map.entry("faculty_leaves", 5),
            Map.entry("substitutions", 0),
            Map.entry("solver_runs", 2));

    public static final int DEMO_818_TOTAL = DEMO_818_COUNTS.values().stream().mapToInt(Integer::intValue).sum();

    /**
     * Current operator-accepted demonstration totals (883) for {@code verify} mode.
     * Does not replace the strict 688 reference baseline.
     */
    public static final Map<String, Integer> DEMO_883_COUNTS = Map.ofEntries(
            Map.entry("users", 1),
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
            Map.entry("timetables", 3),
            Map.entry("timetable_entries", 189),
            Map.entry("faculty_leaves", 5),
            Map.entry("substitutions", 0),
            Map.entry("solver_runs", 3));

    public static final int DEMO_883_TOTAL = DEMO_883_COUNTS.values().stream().mapToInt(Integer::intValue).sum();

    /** Alias for the baseline currently enforced by {@link #runVerify()}. */
    public static final Map<String, Integer> CURRENT_DEMO_COUNTS = DEMO_883_COUNTS;
    public static final int CURRENT_DEMO_TOTAL = DEMO_883_TOTAL;

    public static final long EXPECTED_DRAFT_A = 184L;
    public static final long EXPECTED_DRAFT_B = 185L;
    public static final long EXPECTED_DRAFT_C = 212L;
    public static final long EXPECTED_SOLVER_A = 109L;
    public static final long EXPECTED_SOLVER_B = 110L;
    public static final long EXPECTED_SOLVER_C = 155L;

    public static final List<Long> EXPECTED_DRAFT_IDS =
            List.of(EXPECTED_DRAFT_A, EXPECTED_DRAFT_B, EXPECTED_DRAFT_C);
    public static final List<Long> EXPECTED_SOLVER_IDS =
            List.of(EXPECTED_SOLVER_A, EXPECTED_SOLVER_B, EXPECTED_SOLVER_C);

    private ManagedDatasetAudit() {
    }

    public static void main(String[] args) {
        String mode = System.getProperty(MODE_PROPERTY, MODE_VERIFY);
        System.out.println("ManagedDatasetAudit mode=" + mode);
        try {
            int code = switch (mode.toLowerCase()) {
                case MODE_VERIFY -> runVerify();
                case MODE_CAPTURE -> runCapture();
                case MODE_COMPARE -> runCompare();
                default -> {
                    System.err.println("CONFIG_ERROR: unknown " + MODE_PROPERTY + "=" + mode
                            + " (supported: verify, capture, compare)");
                    yield 2;
                }
            };
            System.exit(code);
        } catch (ConfigurationException ex) {
            System.err.println("CONFIG_ERROR: " + ex.getMessage());
            System.exit(2);
        } catch (Exception ex) {
            System.err.println("FAIL: " + ex.getMessage());
            System.exit(3);
        }
    }

    static int runVerify() {
        PersistenceFactory factory = requireFactory();
        DatabaseHealthCheck.DatabaseHealthReport health = factory.getHealthCheck().check();
        printHealth(health);
        if (!health.isHealthy()) {
            System.err.println("FAIL: health check did not confirm smartslot_db via smartslot_app@.");
            return 3;
        }

        Map<String, Integer> counts = tableCounts(factory);
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        System.out.println("tables=" + counts.size());
        for (String table : AcceptedBaselines.TABLE_ORDER) {
            Integer expected = CURRENT_DEMO_COUNTS.get(table);
            Integer actual = counts.get(table);
            System.out.println("count." + table + "=" + actual
                    + (Objects.equals(expected, actual) ? " OK" : " MISMATCH expected=" + expected));
        }
        System.out.println("total=" + total
                + (total == CURRENT_DEMO_TOTAL ? " OK" : " MISMATCH expected=" + CURRENT_DEMO_TOTAL));
        System.out.println("strict_reference_baseline_unchanged=" + AcceptedBaselines.PHASE3_TOTAL);
        System.out.println("historical_demo_818_preserved_constant=" + DEMO_818_TOTAL);

        if (counts.size() != 16 || total != CURRENT_DEMO_TOTAL || !CURRENT_DEMO_COUNTS.equals(counts)) {
            System.err.println("FAIL: demonstration count baseline mismatch (expected current demo 883).");
            return 4;
        }

        return factory.getTransactionManager().executeInTransaction(connection -> {
            boolean draftsOk = true;
            for (long draftId : EXPECTED_DRAFT_IDS) {
                String evidence = timetableEvidence(connection, draftId);
                System.out.println("draft." + draftId + "=" + evidence);
                if (evidence.startsWith("MISSING") || !evidence.contains("|DRAFT|")) {
                    draftsOk = false;
                }
            }
            boolean solversOk = true;
            for (long solverId : EXPECTED_SOLVER_IDS) {
                String evidence = solverEvidence(connection, solverId);
                System.out.println("solver." + solverId + "=" + evidence);
                if (evidence.startsWith("MISSING")) {
                    solversOk = false;
                }
            }

            String linked184 = draftSolverLink(connection, EXPECTED_DRAFT_A, EXPECTED_SOLVER_A, "BACKTRACKING", "70.14");
            String linked185 = draftSolverLink(connection, EXPECTED_DRAFT_B, EXPECTED_SOLVER_B, "BACKTRACKING", "70.14");
            String linked212 = draftSolverLink(connection, EXPECTED_DRAFT_C, EXPECTED_SOLVER_C, "GREEDY", "74.67");
            System.out.println("link." + EXPECTED_DRAFT_A + "=" + linked184);
            System.out.println("link." + EXPECTED_DRAFT_B + "=" + linked185);
            System.out.println("link." + EXPECTED_DRAFT_C + "=" + linked212);

            int entries = countWhere(connection, "SELECT COUNT(*) FROM timetable_entries");
            System.out.println("timetable_entries_total=" + entries);

            if (!draftsOk || !solversOk
                    || linked184.startsWith("FAIL")
                    || linked185.startsWith("FAIL")
                    || linked212.startsWith("FAIL")) {
                System.err.println("FAIL: expected drafts/solver runs/link metadata missing or mismatched.");
                return 4;
            }
            if (entries != 189) {
                System.err.println("FAIL: expected 189 timetable_entries.");
                return 4;
            }
            System.out.println("VERIFY_OK demonstration_dataset=883");
            return 0;
        });
    }

    static int runCapture() throws IOException {
        String out = System.getProperty(OUT_PROPERTY);
        if (out == null || out.isBlank()) {
            throw new ConfigurationException(
                    OUT_PROPERTY + " is required for capture mode. "
                            + "Store under " + EVIDENCE_ROOT + "/ (outside target/) so mvn clean cannot delete it.");
        }
        Path path = Path.of(out).toAbsolutePath().normalize();
        if (path.toString().replace('\\', '/').contains("/target/")) {
            throw new ConfigurationException(
                    "Refuse capture into target/: " + path
                            + " — use " + EVIDENCE_ROOT + "/ so evidence survives mvn clean.");
        }
        PersistenceFactory factory = requireFactory();
        DatabaseHealthCheck.DatabaseHealthReport health = factory.getHealthCheck().check();
        printHealth(health);
        if (!health.isHealthy()) {
            System.err.println("FAIL: health check failed.");
            return 3;
        }
        Snapshot snapshot = capture(factory);
        Files.createDirectories(path.getParent() == null ? Path.of(".") : path.getParent());
        Files.writeString(path, formatSnapshot(snapshot), StandardCharsets.UTF_8);
        System.out.println("CAPTURE_OK path=" + path);
        System.out.println("total=" + snapshot.total());
        System.out.println("fingerprint_tables=" + snapshot.fingerprints().size());
        return 0;
    }

    static int runCompare() throws IOException {
        String beforePath = System.getProperty(BEFORE_PROPERTY);
        String afterPath = System.getProperty(AFTER_PROPERTY);
        if (beforePath == null || beforePath.isBlank() || afterPath == null || afterPath.isBlank()) {
            throw new ConfigurationException(
                    BEFORE_PROPERTY + " and " + AFTER_PROPERTY + " are required for compare mode.");
        }
        Snapshot before = parseSnapshot(Files.readString(Path.of(beforePath), StandardCharsets.UTF_8));
        Snapshot after = parseSnapshot(Files.readString(Path.of(afterPath), StandardCharsets.UTF_8));
        boolean ok = compareSnapshots(before, after, true);
        if (ok) {
            System.out.println("COMPARE_OK counts_and_fingerprints_unchanged=true");
            return 0;
        }
        System.err.println("FAIL: before/after mismatch.");
        return 4;
    }

    static Snapshot capture(PersistenceFactory factory) {
        Map<String, Integer> counts = tableCounts(factory);
        Map<String, String> fingerprints = credentialSafeFingerprints(factory);
        String admin = adminIdentity(factory);
        String drafts = factory.getTransactionManager().executeInTransaction(connection -> {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < EXPECTED_DRAFT_IDS.size(); i++) {
                if (i > 0) {
                    sb.append(" || ");
                }
                sb.append(timetableEvidence(connection, EXPECTED_DRAFT_IDS.get(i)));
            }
            return sb.toString();
        });
        String solvers = factory.getTransactionManager().executeInTransaction(connection -> {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < EXPECTED_SOLVER_IDS.size(); i++) {
                if (i > 0) {
                    sb.append(" || ");
                }
                sb.append(solverEvidence(connection, EXPECTED_SOLVER_IDS.get(i)));
            }
            return sb.toString();
        });
        return new Snapshot(
                Instant.now().toString(),
                counts,
                fingerprints,
                admin,
                drafts,
                solvers,
                counts.values().stream().mapToInt(Integer::intValue).sum());
    }

    static boolean compareSnapshots(Snapshot before, Snapshot after, boolean print) {
        boolean ok = true;
        if (!before.counts().equals(after.counts())) {
            ok = false;
            if (print) {
                System.err.println("COUNT_MISMATCH before=" + before.counts() + " after=" + after.counts());
            }
        }
        if (!before.fingerprints().equals(after.fingerprints())) {
            ok = false;
            if (print) {
                for (String table : AcceptedBaselines.TABLE_ORDER) {
                    String b = before.fingerprints().get(table);
                    String a = after.fingerprints().get(table);
                    if (!Objects.equals(b, a)) {
                        System.err.println("FP_MISMATCH table=" + table + " before=" + b + " after=" + a);
                    }
                }
            }
        }
        if (!Objects.equals(before.adminIdentity(), after.adminIdentity())) {
            ok = false;
            if (print) {
                System.err.println("ADMIN_MISMATCH");
            }
        }
        if (!Objects.equals(before.draftEvidence(), after.draftEvidence())) {
            ok = false;
            if (print) {
                System.err.println("DRAFT_MISMATCH before=" + before.draftEvidence()
                        + " after=" + after.draftEvidence());
            }
        }
        if (!Objects.equals(before.solverEvidence(), after.solverEvidence())) {
            ok = false;
            if (print) {
                System.err.println("SOLVER_MISMATCH before=" + before.solverEvidence()
                        + " after=" + after.solverEvidence());
            }
        }
        if (before.total() != after.total()) {
            ok = false;
            if (print) {
                System.err.println("TOTAL_MISMATCH before=" + before.total() + " after=" + after.total());
            }
        }
        return ok;
    }

    static String formatSnapshot(Snapshot snapshot) {
        StringBuilder sb = new StringBuilder();
        sb.append("schema=ManagedDatasetAudit/v2").append('\n');
        sb.append("capturedAt=").append(snapshot.capturedAt()).append('\n');
        sb.append("total=").append(snapshot.total()).append('\n');
        sb.append("adminIdentity=").append(snapshot.adminIdentity()).append('\n');
        sb.append("draftEvidence=").append(snapshot.draftEvidence()).append('\n');
        sb.append("solverEvidence=").append(snapshot.solverEvidence()).append('\n');
        sb.append("[counts]").append('\n');
        for (String table : AcceptedBaselines.TABLE_ORDER) {
            sb.append(table).append('=').append(snapshot.counts().get(table)).append('\n');
        }
        sb.append("[fingerprints]").append('\n');
        for (String table : AcceptedBaselines.TABLE_ORDER) {
            sb.append(table).append('=').append(snapshot.fingerprints().get(table)).append('\n');
        }
        return sb.toString();
    }

    static Snapshot parseSnapshot(String text) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, String> fingerprints = new LinkedHashMap<>();
        String capturedAt = "";
        String admin = "";
        String drafts = "";
        String solvers = "";
        int total = 0;
        String section = "";
        for (String raw : text.split("\\R")) {
            String line = raw.trim();
            if (line.isEmpty()) {
                continue;
            }
            if ("[counts]".equals(line)) {
                section = "counts";
                continue;
            }
            if ("[fingerprints]".equals(line)) {
                section = "fingerprints";
                continue;
            }
            int eq = line.indexOf('=');
            if (eq < 0) {
                continue;
            }
            String key = line.substring(0, eq);
            String value = line.substring(eq + 1);
            if (section.isEmpty()) {
                switch (key) {
                    case "capturedAt" -> capturedAt = value;
                    case "total" -> total = Integer.parseInt(value);
                    case "adminIdentity" -> admin = value;
                    case "draftEvidence" -> drafts = value;
                    case "solverEvidence" -> solvers = value;
                    default -> {
                    }
                }
            } else if ("counts".equals(section)) {
                counts.put(key, Integer.parseInt(value));
            } else if ("fingerprints".equals(section)) {
                fingerprints.put(key, value);
            }
        }
        return new Snapshot(capturedAt, counts, fingerprints, admin, drafts, solvers, total);
    }

    /**
     * Credential-safe aggregates for all 16 tables. Never includes password hashes or secrets.
     * Excludes: password_hash, diagnostic free text, config_snapshot_json, session_group_id,
     * created_at/updated_at timestamps (not part of CRC payloads).
     */
    public static Map<String, String> credentialSafeFingerprints(PersistenceFactory factory) {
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

    private static PersistenceFactory requireFactory() {
        // Same precedence as desktop startup: explicit SMARTSLOT_DB_* else local DPAPI store.
        AppConfig config = com.smartslot.config.AppConfigResolver.createDefault().resolve().config();
        if (!config.isDatabaseConfigComplete()) {
            throw new ConfigurationException(
                    "Database configuration incomplete. Set SMARTSLOT_DB_* or complete Database settings "
                            + "(DPAPI local store); do not paste passwords into chat.");
        }
        return new PersistenceFactory(config);
    }

    private static void printHealth(DatabaseHealthCheck.DatabaseHealthReport health) {
        System.out.println("health.database=" + health.databaseName());
        System.out.println("health.account=" + health.authenticatedAccount());
        System.out.println("health.ok=" + health.isHealthy());
    }

    private static Map<String, Integer> tableCounts(PersistenceFactory factory) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        factory.getTransactionManager().executeInTransaction(connection -> {
            for (String table : AcceptedBaselines.TABLE_ORDER) {
                counts.put(table, countWhere(connection, "SELECT COUNT(*) FROM " + table));
            }
            return null;
        });
        return counts;
    }

    private static String adminIdentity(PersistenceFactory factory) {
        return factory.getTransactionManager().executeInTransaction(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "SELECT id, username, role, status FROM users");
                 ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return "NONE";
                }
                String identity = rs.getLong("id") + "|" + rs.getString("username")
                        + "|" + rs.getString("role") + "|" + rs.getString("status");
                if (rs.next()) {
                    return "MULTI_USER";
                }
                return identity;
            }
        });
    }

    private static String timetableEvidence(Connection connection, long id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT id, academic_term_id, name, version_number, status, "
                        + "COALESCE(quality_score,0), "
                        + "(SELECT COUNT(*) FROM timetable_entries e WHERE e.timetable_id=t.id) AS entry_count "
                        + "FROM timetables t WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return "MISSING";
                }
                return rs.getLong(1) + "|" + rs.getLong(2) + "|" + rs.getString(3)
                        + "|v" + rs.getInt(4) + "|" + rs.getString(5)
                        + "|q" + rs.getBigDecimal(6) + "|entries=" + rs.getInt(7);
            }
        }
    }

    private static String solverEvidence(Connection connection, long id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT id, academic_term_id, COALESCE(timetable_id,0), algorithm_name, status, "
                        + "COALESCE(scheduled_session_count,0), COALESCE(required_session_count,0) "
                        + "FROM solver_runs WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return "MISSING";
                }
                return rs.getLong(1) + "|" + rs.getLong(2) + "|tt" + rs.getLong(3)
                        + "|" + rs.getString(4) + "|" + rs.getString(5)
                        + "|sess=" + rs.getInt(6) + "/" + rs.getInt(7);
            }
        }
    }

    /**
     * Confirms draft↔solver linkage, DRAFT status, version, algorithm, quality, 58 sessions / 63 periods.
     */
    private static String draftSolverLink(
            Connection connection,
            long timetableId,
            long solverRunId,
            String expectedAlgorithm,
            String expectedQualityPrefix) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT t.version_number, t.status, COALESCE(t.quality_score,0), "
                        + "(SELECT COUNT(*) FROM timetable_entries e WHERE e.timetable_id=t.id) AS periods, "
                        + "sr.id, sr.algorithm_name, COALESCE(sr.scheduled_session_count,0), "
                        + "COALESCE(sr.required_session_count,0), COALESCE(sr.timetable_id,0) "
                        + "FROM timetables t "
                        + "JOIN solver_runs sr ON sr.id=? "
                        + "WHERE t.id=?")) {
            ps.setLong(1, solverRunId);
            ps.setLong(2, timetableId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return "FAIL:MISSING";
                }
                int version = rs.getInt(1);
                String status = rs.getString(2);
                String quality = rs.getBigDecimal(3).toPlainString();
                int periods = rs.getInt(4);
                long solverId = rs.getLong(5);
                String algorithm = rs.getString(6);
                int scheduled = rs.getInt(7);
                int required = rs.getInt(8);
                long linkedTt = rs.getLong(9);

                boolean ok = "DRAFT".equalsIgnoreCase(status)
                        && solverId == solverRunId
                        && linkedTt == timetableId
                        && expectedAlgorithm.equalsIgnoreCase(algorithm)
                        && quality.startsWith(expectedQualityPrefix)
                        && periods == 63
                        && scheduled == 58
                        && required == 58
                        && ((timetableId == EXPECTED_DRAFT_A && version == 1)
                        || (timetableId == EXPECTED_DRAFT_B && version == 2)
                        || (timetableId == EXPECTED_DRAFT_C && version == 3));
                String detail = "v" + version + "|" + status + "|q" + quality
                        + "|periods=" + periods + "|algo=" + algorithm
                        + "|sess=" + scheduled + "/" + required
                        + "|sr=" + solverId + "|tt=" + linkedTt;
                return ok ? "OK|" + detail : "FAIL|" + detail;
            }
        }
    }

    private static int countWhere(Connection connection, String sql) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static String fingerprint(Connection connection, String sql) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1) + ":" + rs.getLong(2);
        }
    }

    public record Snapshot(
            String capturedAt,
            Map<String, Integer> counts,
            Map<String, String> fingerprints,
            String adminIdentity,
            String draftEvidence,
            String solverEvidence,
            int total) {
        public Snapshot {
            counts = Map.copyOf(new TreeMap<>(counts));
            fingerprints = Map.copyOf(new TreeMap<>(fingerprints));
        }
    }
}
