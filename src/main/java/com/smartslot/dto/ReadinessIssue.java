package com.smartslot.dto;

import java.util.Objects;

public final class ReadinessIssue {

    public enum Severity {
        BLOCKING,
        WARNING,
        INFO
    }

    private final Severity severity;
    private final String code;
    private final String message;

    public ReadinessIssue(Severity severity, String code, String message) {
        this.severity = Objects.requireNonNull(severity);
        this.code = Objects.requireNonNull(code);
        this.message = Objects.requireNonNull(message);
    }

    public Severity getSeverity() {
        return severity;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
