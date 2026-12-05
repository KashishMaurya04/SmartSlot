package com.smartslot.tools;

import com.smartslot.config.AppConfig;
import com.smartslot.config.AppConfigResolver;
import com.smartslot.db.AcceptedBaselines;
import com.smartslot.db.DatabaseHealthCheck;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.exception.ConfigurationException;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Read-only logical SQL backup of {@code smartslot_db} using the runtime DML account.
 * <p>
 * Resolves credentials via {@link AppConfigResolver} (env or DPAPI). Never prints passwords.
 * Writes under an operator-chosen directory outside Git (default recommendation: {@code _backups/}).
 * Dumps may contain password hashes and academic data — treat as sensitive; never commit.
 */
public final class LogicalDatabaseBackup {

    private LogicalDatabaseBackup() {
    }

    public static void main(String[] args) {
        String outProp = System.getProperty("smartslot.backup.out");
        if (outProp == null || outProp.isBlank()) {
            System.err.println("CONFIG_ERROR: set -Dsmartslot.backup.out=<path-to-.sql-file>");
            System.exit(2);
            return;
        }
        Path out = Path.of(outProp).toAbsolutePath().normalize();
        String pathText = out.toString().replace('\\', '/').toLowerCase();
        if (pathText.contains("/target/") || pathText.contains("/src/") || pathText.endsWith("/docs")) {
            System.err.println("CONFIG_ERROR: refuse backup path under target/, src/, or docs/");
            System.exit(2);
            return;
        }
        try {
            AppConfig config = AppConfigResolver.createDefault().resolve().config();
            if (!config.isDatabaseConfigComplete()) {
                throw new ConfigurationException(
                        "Database configuration incomplete. Use SMARTSLOT_DB_* or Database settings.");
            }
            PersistenceFactory factory = new PersistenceFactory(config);
            DatabaseHealthCheck.DatabaseHealthReport health = factory.getHealthCheck().check();
            if (!health.isHealthy()) {
                System.err.println("FAIL: health check did not confirm smartslot_db via smartslot_app@");
                System.exit(3);
                return;
            }
            Files.createDirectories(out.getParent());
            Map<String, Integer> counts = new LinkedHashMap<>();
            try (Connection connection = factory.getConnectionProvider().getConnection();
                 BufferedWriter writer = Files.newBufferedWriter(out, StandardCharsets.UTF_8)) {
                writer.write("-- SmartSlot logical backup (SELECT-only via runtime account)\n");
                writer.write("-- generatedAt=" + Instant.now() + "\n");
                writer.write("-- database=" + health.databaseName() + "\n");
                writer.write("-- account=" + health.authenticatedAccount() + "\n");
                writer.write("-- WARNING: may contain password hashes and academic data. Do not commit.\n");
                writer.write("SET NAMES utf8mb4;\n");
                writer.write("SET FOREIGN_KEY_CHECKS=0;\n\n");
                for (String table : AcceptedBaselines.TABLE_ORDER) {
                    int rows = dumpTable(connection, writer, table);
                    counts.put(table, rows);
                    writer.write("\n");
                }
                writer.write("SET FOREIGN_KEY_CHECKS=1;\n");
            }
            int total = counts.values().stream().mapToInt(Integer::intValue).sum();
            String sha = sha256(out);
            System.out.println("BACKUP_OK path=" + out);
            System.out.println("tables=" + counts.size());
            System.out.println("total_rows=" + total);
            System.out.println("sha256=" + sha);
            System.out.println("bytes=" + Files.size(out));
            System.exit(0);
        } catch (ConfigurationException ex) {
            System.err.println("CONFIG_ERROR: " + ex.getMessage());
            System.exit(2);
        } catch (Exception ex) {
            System.err.println("FAIL: " + ex.getMessage());
            System.exit(3);
        }
    }

    private static int dumpTable(Connection connection, BufferedWriter writer, String table)
            throws SQLException, IOException {
        writer.write("-- table " + table + "\n");
        writer.write("DELETE FROM `" + table + "`;\n");
        int count = 0;
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM `" + table + "`");
             ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData meta = rs.getMetaData();
            int cols = meta.getColumnCount();
            while (rs.next()) {
                StringBuilder sb = new StringBuilder();
                sb.append("INSERT INTO `").append(table).append("` (");
                for (int i = 1; i <= cols; i++) {
                    if (i > 1) {
                        sb.append(", ");
                    }
                    sb.append('`').append(meta.getColumnLabel(i)).append('`');
                }
                sb.append(") VALUES (");
                for (int i = 1; i <= cols; i++) {
                    if (i > 1) {
                        sb.append(", ");
                    }
                    Object value = rs.getObject(i);
                    sb.append(sqlLiteral(value));
                }
                sb.append(");\n");
                writer.write(sb.toString());
                count++;
            }
        }
        writer.write("-- rows=" + count + "\n");
        return count;
    }

    private static String sqlLiteral(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof byte[] bytes) {
            return "X'" + HexFormat.of().formatHex(bytes) + "'";
        }
        String text = value.toString();
        return "'" + text.replace("\\", "\\\\").replace("'", "''") + "'";
    }

    private static String sha256(Path file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update(Files.readAllBytes(file));
        return HexFormat.of().formatHex(digest.digest());
    }
}
