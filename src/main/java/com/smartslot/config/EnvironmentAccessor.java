package com.smartslot.config;

/**
 * Abstraction over {@link System#getenv(String)} for deterministic tests.
 */
@FunctionalInterface
public interface EnvironmentAccessor {

    String get(String name);

    static EnvironmentAccessor system() {
        return System::getenv;
    }
}
