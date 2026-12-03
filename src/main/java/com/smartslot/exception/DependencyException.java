package com.smartslot.exception;

/**
 * Operation blocked because dependent academic records would become inconsistent.
 */
public class DependencyException extends RuntimeException {

    private final String dependencyCategory;

    public DependencyException(String message, String dependencyCategory) {
        super(message);
        this.dependencyCategory = dependencyCategory;
    }

    public String getDependencyCategory() {
        return dependencyCategory;
    }
}
