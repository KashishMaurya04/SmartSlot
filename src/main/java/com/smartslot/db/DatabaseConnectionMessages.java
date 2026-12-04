package com.smartslot.db;

import com.smartslot.exception.ConfigurationException;
import com.smartslot.exception.DatabaseConnectionException;

/**
 * Safe, actionable user-facing database connection messages.
 * Never includes passwords, hashes, or raw stack traces.
 */
public final class DatabaseConnectionMessages {

    public static final String CONFIGURATION_MISSING =
            "Database configuration missing. Open Database settings to configure the connection.";

    public static final String CONFIGURATION_INCOMPLETE =
            "Database configuration is incomplete. Provide host, port, database, username and password.";

    public static final String SERVER_UNAVAILABLE =
            "Database server unavailable. Confirm MySQL is running and listening on the configured host/port.";

    public static final String CREDENTIALS_REJECTED =
            "Database credentials rejected. Verify the smartslot_app username and password.";

    public static final String DATABASE_NOT_FOUND =
            "SmartSlot database not found. The JDBC URL must target smartslot_db.";

    public static final String SCHEMA_UNAVAILABLE =
            "Required schema unavailable. Apply the approved SmartSlot migrations before signing in.";

    public static final String CONNECTION_TIMED_OUT =
            "Database connection timed out. Check that MySQL is reachable on the configured host and port.";

    public static final String UNEXPECTED =
            "Unable to reach the database. Verify configuration and try again.";

    public static final String ADMIN_CREDENTIALS_INCORRECT =
            "Administrator username or password incorrect.";

    public static final String IDENTITY_MISMATCH =
            "Connected, but the database identity is unexpected. Expected smartslot_db as smartslot_app.";

    private DatabaseConnectionMessages() {
    }

    public static String forConfiguration(boolean anyConfigPresent) {
        return anyConfigPresent ? CONFIGURATION_INCOMPLETE : CONFIGURATION_MISSING;
    }

    public static String fromThrowable(Throwable throwable) {
        if (throwable instanceof ConfigurationException) {
            String message = throwable.getMessage();
            if (message != null && message.toLowerCase().contains("password")) {
                return CONFIGURATION_INCOMPLETE;
            }
            if (message != null && message.toLowerCase().contains("smartslot_db")) {
                return DATABASE_NOT_FOUND;
            }
            return CONFIGURATION_INCOMPLETE;
        }

        JdbcFailureDiagnostics.Report report = JdbcFailureDiagnostics.analyze(throwable);
        return switch (report.category()) {
            case AUTHENTICATION_FAILURE -> CREDENTIALS_REJECTED;
            case NETWORK_CONNECTION_FAILURE ->
                    isTimeout(report) ? CONNECTION_TIMED_OUT : SERVER_UNAVAILABLE;
            case DATABASE_ACCESS_FAILURE ->
                    isUnknownDatabase(report) ? DATABASE_NOT_FOUND : CREDENTIALS_REJECTED;
            case JDBC_CONFIGURATION_FAILURE, TLS_OR_CERTIFICATE_FAILURE -> CONFIGURATION_INCOMPLETE;
            case DRIVER_COMPATIBILITY_FAILURE -> UNEXPECTED;
            case UNEXPECTED_CONNECTION_FAILURE -> {
                if (throwable instanceof DatabaseConnectionException
                        && throwable.getMessage() != null
                        && throwable.getMessage().toLowerCase().contains("schema")) {
                    yield SCHEMA_UNAVAILABLE;
                }
                yield isTimeout(report) ? CONNECTION_TIMED_OUT : UNEXPECTED;
            }
        };
    }

    public static String withDiagnostics(String userMessage, JdbcFailureDiagnostics.Report report) {
        if (report == null) {
            return userMessage;
        }
        String sqlState = report.sqlState() == null ? "n/a" : report.sqlState();
        String vendor = report.vendorErrorCode() == null ? "n/a" : String.valueOf(report.vendorErrorCode());
        return userMessage + " (SQLState=" + sqlState + ", vendor=" + vendor + ")";
    }

    private static boolean isTimeout(JdbcFailureDiagnostics.Report report) {
        String message = report.sanitizedMessage() == null ? "" : report.sanitizedMessage().toLowerCase();
        return message.contains("timed out")
                || message.contains("timeout")
                || message.contains("connect timed out");
    }

    private static boolean isUnknownDatabase(JdbcFailureDiagnostics.Report report) {
        if (Integer.valueOf(1049).equals(report.vendorErrorCode())) {
            return true;
        }
        String message = report.sanitizedMessage() == null ? "" : report.sanitizedMessage().toLowerCase();
        return message.contains("unknown database");
    }
}
