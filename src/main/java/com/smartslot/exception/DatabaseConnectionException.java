package com.smartslot.exception;

import java.sql.SQLException;

/** Failure acquiring or validating a JDBC connection. */
public class DatabaseConnectionException extends PersistenceException {

    public DatabaseConnectionException(String message, Throwable cause) {
        super(enrich(message, cause), cause, extractSqlState(cause));
    }

    private static String extractSqlState(Throwable cause) {
        SQLException sql = findSqlException(cause);
        return sql == null ? null : sql.getSQLState();
    }

    private static String enrich(String message, Throwable cause) {
        SQLException sql = findSqlException(cause);
        if (sql == null) {
            return message;
        }
        StringBuilder sb = new StringBuilder(message == null ? "Database connection failed." : message);
        if (sql.getSQLState() != null) {
            sb.append(" SQLState=").append(sql.getSQLState());
        }
        sb.append(" vendorCode=").append(sql.getErrorCode());
        return sb.toString();
    }

    private static SQLException findSqlException(Throwable cause) {
        Throwable current = cause;
        while (current != null) {
            if (current instanceof SQLException sql) {
                return sql;
            }
            current = current.getCause();
        }
        return null;
    }
}
