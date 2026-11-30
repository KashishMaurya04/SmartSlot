package com.smartslot.exception;

/**
 * Base unchecked persistence failure. Messages must never include passwords or secrets.
 */
public class PersistenceException extends RuntimeException {

    private final String sqlState;

    public PersistenceException(String message) {
        this(message, null, null);
    }

    public PersistenceException(String message, Throwable cause) {
        this(message, cause, null);
    }

    public PersistenceException(String message, Throwable cause, String sqlState) {
        super(message, cause);
        this.sqlState = sqlState;
    }

    public String getSqlState() {
        return sqlState;
    }
}
