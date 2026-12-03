package com.smartslot.exception;

/** Operation rejected because no authenticated administrator session is present. */
public class AuthorizationException extends RuntimeException {

    public AuthorizationException(String message) {
        super(message);
    }
}
