package com.smartslot.db;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Builds password-safe diagnostic text from JDBC/persistence failure chains.
 * Does not invent SQLState or vendor codes.
 */
public final class JdbcFailureDiagnostics {

    public enum Category {
        AUTHENTICATION_FAILURE,
        NETWORK_CONNECTION_FAILURE,
        TLS_OR_CERTIFICATE_FAILURE,
        JDBC_CONFIGURATION_FAILURE,
        DRIVER_COMPATIBILITY_FAILURE,
        DATABASE_ACCESS_FAILURE,
        UNEXPECTED_CONNECTION_FAILURE
    }

    public record Report(
            Category category,
            String topExceptionClass,
            String sqlState,
            Integer vendorErrorCode,
            String sanitizedMessage,
            List<String> nestedExceptionClasses
    ) {
        public String toConsoleText() {
            StringBuilder sb = new StringBuilder();
            sb.append("failure.category=").append(category).append(System.lineSeparator());
            sb.append("failure.exceptionClass=").append(topExceptionClass).append(System.lineSeparator());
            sb.append("failure.sqlState=").append(sqlState == null ? "n/a" : sqlState)
                    .append(System.lineSeparator());
            sb.append("failure.vendorCode=").append(vendorErrorCode == null ? "n/a" : vendorErrorCode)
                    .append(System.lineSeparator());
            sb.append("failure.message=").append(sanitizedMessage).append(System.lineSeparator());
            sb.append("failure.causeChain=").append(String.join(" -> ", nestedExceptionClasses));
            return sb.toString();
        }
    }

    private JdbcFailureDiagnostics() {
    }

    public static Report analyze(Throwable throwable) {
        if (throwable == null) {
            return new Report(
                    Category.UNEXPECTED_CONNECTION_FAILURE,
                    "n/a",
                    null,
                    null,
                    "No exception was provided.",
                    List.of());
        }

        SQLException sql = findSqlException(throwable);
        String sqlState = sql == null ? null : sql.getSQLState();
        Integer vendorCode = sql == null ? null : sql.getErrorCode();
        String message = sanitize(firstUsefulMessage(throwable, sql));
        List<String> chain = exceptionClassChain(throwable);
        Category category = classify(sqlState, vendorCode, message, chain);

        return new Report(
                category,
                throwable.getClass().getName(),
                sqlState,
                vendorCode,
                message,
                List.copyOf(chain));
    }

    static Category classify(String sqlState, Integer vendorCode, String message, List<String> chain) {
        String lower = message == null ? "" : message.toLowerCase(Locale.ROOT);
        String classes = String.join(" ", chain).toLowerCase(Locale.ROOT);

        if ("28000".equals(sqlState) || Integer.valueOf(1045).equals(vendorCode)
                || lower.contains("access denied")) {
            return Category.AUTHENTICATION_FAILURE;
        }
        if (lower.contains("public key retrieval") || lower.contains("ssl")
                || lower.contains("certificate") || lower.contains("pkix")
                || "08004".equals(sqlState) && lower.contains("ssl")) {
            return Category.TLS_OR_CERTIFICATE_FAILURE;
        }
        if ("08S01".equals(sqlState) || Integer.valueOf(0).equals(vendorCode) && lower.contains("communications link failure")
                || lower.contains("connection refused")
                || lower.contains("connect timed out")
                || lower.contains("timed out")
                || lower.contains("timeout")
                || lower.contains("network")) {
            return Category.NETWORK_CONNECTION_FAILURE;
        }
        if (Integer.valueOf(1049).equals(vendorCode) || lower.contains("unknown database")) {
            return Category.DATABASE_ACCESS_FAILURE;
        }
        if (Integer.valueOf(1044).equals(vendorCode)
                || lower.contains("access denied for user") && lower.contains("to database")) {
            return Category.DATABASE_ACCESS_FAILURE;
        }
        if (classes.contains("classnotfound") || lower.contains("no suitable driver")
                || lower.contains("unsupported")) {
            return Category.DRIVER_COMPATIBILITY_FAILURE;
        }
        if (lower.contains("url") || lower.contains("timezone") || lower.contains("configuration")) {
            return Category.JDBC_CONFIGURATION_FAILURE;
        }
        return Category.UNEXPECTED_CONNECTION_FAILURE;
    }

    public static String sanitize(String message) {
        if (message == null || message.isBlank()) {
            return "n/a";
        }
        // Preserve MySQL's standard "(using password: YES|NO)" while redacting credential payloads/URLs.
        return message
                .replaceAll("(?i)(password\\s*=\\s*)(?!YES\\b|NO\\b)([^,&\\s]+)", "$1***")
                .replaceAll("(?i)(pwd\\s*=\\s*)([^,&\\s]+)", "$1***")
                .replaceAll("(?i)jdbc:mysql://\\S+", "jdbc:mysql://***");
    }

    private static SQLException findSqlException(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof SQLException sql) {
                return sql;
            }
            current = current.getCause();
        }
        return null;
    }

    private static String firstUsefulMessage(Throwable throwable, SQLException sql) {
        if (sql != null && sql.getMessage() != null && !sql.getMessage().isBlank()) {
            return sql.getMessage();
        }
        Throwable current = throwable;
        while (current != null) {
            if (current.getMessage() != null && !current.getMessage().isBlank()) {
                return current.getMessage();
            }
            current = current.getCause();
        }
        return throwable.getClass().getSimpleName();
    }

    private static List<String> exceptionClassChain(Throwable throwable) {
        List<String> classes = new ArrayList<>();
        Throwable current = throwable;
        int depth = 0;
        while (current != null && depth < 8) {
            classes.add(current.getClass().getName());
            current = current.getCause();
            depth++;
        }
        return classes;
    }
}
