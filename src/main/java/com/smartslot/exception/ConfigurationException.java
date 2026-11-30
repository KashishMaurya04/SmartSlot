package com.smartslot.exception;

/** Missing or invalid SmartSlot configuration. */
public class ConfigurationException extends PersistenceException {

    public ConfigurationException(String message) {
        super(message);
    }

    public ConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
