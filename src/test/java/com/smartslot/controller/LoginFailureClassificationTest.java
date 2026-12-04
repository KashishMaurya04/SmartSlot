package com.smartslot.controller;

import com.smartslot.exception.AuthenticationException;
import com.smartslot.exception.ConfigurationException;
import com.smartslot.service.AuthenticationService;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginFailureClassificationTest {

    @Test
    void unwrapWalksExecutionExceptions() {
        AuthenticationException root = new AuthenticationException(
                AuthenticationService.GENERIC_INVALID_CREDENTIALS);
        Throwable wrapped = new ExecutionException(new ExecutionException(root));
        assertSame(root, DesktopApplicationController.unwrap(wrapped));
    }

    @Test
    void invalidCredentialsStayGeneric() {
        String message = DesktopApplicationController.userFacingLoginMessage(
                new AuthenticationException(AuthenticationService.GENERIC_INVALID_CREDENTIALS));
        assertEquals(AuthenticationService.GENERIC_INVALID_CREDENTIALS, message);
    }

    @Test
    void configurationFailuresSurfaceTheirMessage() {
        String message = DesktopApplicationController.userFacingLoginMessage(
                new ConfigurationException("Database configuration is incomplete."));
        assertTrue(message.contains("Database configuration"));
    }

    @Test
    void persistenceFailuresUseSafeDatabaseMessages() {
        String message = DesktopApplicationController.userFacingLoginMessage(
                new com.smartslot.exception.DatabaseConnectionException(
                        "Failed to acquire JDBC connection",
                        new java.sql.SQLException("Access denied for user 'x'@'y'", "28000", 1045)));
        assertEquals(com.smartslot.db.DatabaseConnectionMessages.CREDENTIALS_REJECTED, message);
    }

    @Test
    void unexpectedFailuresUseInfrastructureMessage() {
        String message = DesktopApplicationController.userFacingLoginMessage(
                new IllegalStateException("boom"));
        assertEquals(AuthenticationService.GENERIC_INFRASTRUCTURE_FAILURE, message);
    }
}
