package com.smartslot.config;

/**
 * Origin of a resolved {@link AppConfig}.
 */
public enum ConfigSource {
    /** One or more {@code SMARTSLOT_DB_*} environment variables were explicitly set. */
    ENVIRONMENT,
    /** Loaded from the per-user local store under {@code %LOCALAPPDATA%\\SmartSlot}. */
    LOCAL_PERSISTENT,
    /** Constructed programmatically (tests, setup dialog, tools). */
    PROGRAMMATIC,
    /** No usable configuration was found. */
    MISSING
}
