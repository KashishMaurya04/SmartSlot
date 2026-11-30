package com.smartslot.exception;

/** Transaction begin/commit/rollback failure. */
public class TransactionException extends PersistenceException {

    public TransactionException(String message, Throwable cause) {
        super(message, cause, cause instanceof java.sql.SQLException sql ? sql.getSQLState() : null);
    }
}
