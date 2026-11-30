package com.smartslot.exception;

/** Constraint / integrity violation raised by MySQL. */
public class DataIntegrityException extends PersistenceException {

    public DataIntegrityException(String message, Throwable cause, String sqlState) {
        super(message, cause, sqlState);
    }
}
