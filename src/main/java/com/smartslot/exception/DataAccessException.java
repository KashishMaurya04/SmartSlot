package com.smartslot.exception;

/** SQL execution failure that is not a mapped integrity violation. */
public class DataAccessException extends PersistenceException {

    public DataAccessException(String message, Throwable cause, String sqlState) {
        super(message, cause, sqlState);
    }
}
