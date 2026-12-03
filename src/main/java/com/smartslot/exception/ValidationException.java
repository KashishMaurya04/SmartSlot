package com.smartslot.exception;

/**
 * Business-field validation failure. Safe for UI display; never contains SQL or secrets.
 */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
