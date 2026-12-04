package com.smartslot.config;

import java.util.Objects;

/**
 * {@link AppConfig} plus deterministic source metadata for diagnostics and UI.
 */
public final class ResolvedAppConfig {

    private final AppConfig config;
    private final ConfigSource source;
    private final String detail;

    public ResolvedAppConfig(AppConfig config, ConfigSource source, String detail) {
        this.config = Objects.requireNonNull(config, "config");
        this.source = Objects.requireNonNull(source, "source");
        this.detail = detail == null ? "" : detail;
    }

    public static ResolvedAppConfig missing(String detail) {
        return new ResolvedAppConfig(
                AppConfig.of(AppConfig.DEFAULT_DB_URL, "smartslot_app", null),
                ConfigSource.MISSING,
                detail);
    }

    public AppConfig config() {
        return config;
    }

    public ConfigSource source() {
        return source;
    }

    public String detail() {
        return detail;
    }

    public boolean isComplete() {
        return source != ConfigSource.MISSING && config.isDatabaseConfigComplete();
    }
}
