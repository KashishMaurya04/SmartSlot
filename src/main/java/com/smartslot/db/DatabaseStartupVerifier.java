package com.smartslot.db;

import com.smartslot.config.AppConfig;
import com.smartslot.exception.ConfigurationException;
import com.smartslot.exception.DatabaseConnectionException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Read-only startup verification: configuration completeness, connectivity,
 * database/account identity, and required base-table presence.
 * Never provisions, migrates, seeds, or restarts MySQL.
 */
public final class DatabaseStartupVerifier {

    public static final Set<String> REQUIRED_BASE_TABLES = Set.of(
            "users",
            "academic_terms",
            "departments",
            "batches",
            "faculty",
            "subjects",
            "faculty_subjects",
            "rooms",
            "time_slots",
            "faculty_availability",
            "teaching_requirements",
            "timetables",
            "timetable_entries",
            "faculty_leaves",
            "substitutions",
            "solver_runs"
    );

    private DatabaseStartupVerifier() {
    }

    public static StartupVerificationResult verify(AppConfig config) {
        Objects.requireNonNull(config, "config");
        if (!config.isDatabaseConfigComplete()) {
            return StartupVerificationResult.failed(
                    StartupFailureKind.CONFIGURATION_INCOMPLETE,
                    DatabaseConnectionMessages.CONFIGURATION_INCOMPLETE,
                    null);
        }
        try {
            config.requireCompleteDatabaseConfig();
        } catch (ConfigurationException ex) {
            return StartupVerificationResult.failed(
                    StartupFailureKind.CONFIGURATION_INCOMPLETE,
                    DatabaseConnectionMessages.fromThrowable(ex),
                    null);
        }

        DataSource dataSource;
        try {
            dataSource = JdbcDataSourceFactory.create(config);
        } catch (RuntimeException ex) {
            return StartupVerificationResult.failed(
                    StartupFailureKind.CONFIGURATION_INCOMPLETE,
                    DatabaseConnectionMessages.fromThrowable(ex),
                    JdbcFailureDiagnostics.analyze(ex));
        }

        ConnectionProvider provider = new DataSourceConnectionProvider(dataSource);
        try {
            DatabaseHealthCheck.DatabaseHealthReport health = new DatabaseHealthCheck(provider).check();
            if (!health.isHealthy()) {
                return StartupVerificationResult.failed(
                        StartupFailureKind.IDENTITY_MISMATCH,
                        DatabaseConnectionMessages.IDENTITY_MISMATCH,
                        null,
                        health);
            }
            SchemaPresence schema = checkSchema(provider);
            if (!schema.complete()) {
                return StartupVerificationResult.failed(
                        StartupFailureKind.SCHEMA_UNAVAILABLE,
                        DatabaseConnectionMessages.SCHEMA_UNAVAILABLE
                                + " Missing: " + String.join(", ", schema.missingTables()),
                        null,
                        health,
                        schema);
            }
            return StartupVerificationResult.ok(health, schema);
        } catch (RuntimeException ex) {
            JdbcFailureDiagnostics.Report diagnostics = JdbcFailureDiagnostics.analyze(ex);
            StartupFailureKind kind = mapFailureKind(diagnostics);
            return StartupVerificationResult.failed(
                    kind,
                    DatabaseConnectionMessages.fromThrowable(ex),
                    diagnostics);
        }
    }

    public static SchemaPresence checkSchema(ConnectionProvider connectionProvider) {
        List<String> missing = new ArrayList<>();
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     """
                             SELECT table_name
                             FROM information_schema.tables
                             WHERE table_schema = DATABASE()
                               AND table_type = 'BASE TABLE'
                             """)) {
            try (ResultSet rs = statement.executeQuery()) {
                java.util.HashSet<String> present = new java.util.HashSet<>();
                while (rs.next()) {
                    present.add(rs.getString(1).toLowerCase());
                }
                for (String required : REQUIRED_BASE_TABLES) {
                    if (!present.contains(required)) {
                        missing.add(required);
                    }
                }
            }
        } catch (SQLException ex) {
            throw new DatabaseConnectionException("Required schema check failed.", ex);
        }
        return new SchemaPresence(List.copyOf(missing));
    }

    private static StartupFailureKind mapFailureKind(JdbcFailureDiagnostics.Report report) {
        String message = report.sanitizedMessage() == null ? "" : report.sanitizedMessage().toLowerCase();
        return switch (report.category()) {
            case AUTHENTICATION_FAILURE -> StartupFailureKind.CREDENTIALS_REJECTED;
            case NETWORK_CONNECTION_FAILURE ->
                    message.contains("timed out") || message.contains("timeout")
                            ? StartupFailureKind.CONNECTION_TIMED_OUT
                            : StartupFailureKind.SERVER_UNAVAILABLE;
            case DATABASE_ACCESS_FAILURE ->
                    Integer.valueOf(1049).equals(report.vendorErrorCode()) || message.contains("unknown database")
                            ? StartupFailureKind.DATABASE_NOT_FOUND
                            : StartupFailureKind.CREDENTIALS_REJECTED;
            case JDBC_CONFIGURATION_FAILURE, TLS_OR_CERTIFICATE_FAILURE ->
                    StartupFailureKind.CONFIGURATION_INCOMPLETE;
            default -> StartupFailureKind.UNEXPECTED;
        };
    }

    public enum StartupFailureKind {
        CONFIGURATION_INCOMPLETE,
        SERVER_UNAVAILABLE,
        CREDENTIALS_REJECTED,
        DATABASE_NOT_FOUND,
        SCHEMA_UNAVAILABLE,
        CONNECTION_TIMED_OUT,
        IDENTITY_MISMATCH,
        UNEXPECTED
    }

    public record SchemaPresence(List<String> missingTables) {
        public boolean complete() {
            return missingTables == null || missingTables.isEmpty();
        }
    }

    public record StartupVerificationResult(
            boolean healthy,
            StartupFailureKind failureKind,
            String userMessage,
            JdbcFailureDiagnostics.Report diagnostics,
            DatabaseHealthCheck.DatabaseHealthReport health,
            SchemaPresence schema
    ) {
        public static StartupVerificationResult ok(
                DatabaseHealthCheck.DatabaseHealthReport health,
                SchemaPresence schema) {
            return new StartupVerificationResult(
                    true,
                    null,
                    "Connected to " + health.databaseName() + " as " + health.authenticatedAccount(),
                    null,
                    health,
                    schema);
        }

        public static StartupVerificationResult failed(
                StartupFailureKind kind,
                String message,
                JdbcFailureDiagnostics.Report diagnostics) {
            return failed(kind, message, diagnostics, null, null);
        }

        public static StartupVerificationResult failed(
                StartupFailureKind kind,
                String message,
                JdbcFailureDiagnostics.Report diagnostics,
                DatabaseHealthCheck.DatabaseHealthReport health) {
            return failed(kind, message, diagnostics, health, null);
        }

        public static StartupVerificationResult failed(
                StartupFailureKind kind,
                String message,
                JdbcFailureDiagnostics.Report diagnostics,
                DatabaseHealthCheck.DatabaseHealthReport health,
                SchemaPresence schema) {
            return new StartupVerificationResult(false, kind, message, diagnostics, health, schema);
        }
    }
}
