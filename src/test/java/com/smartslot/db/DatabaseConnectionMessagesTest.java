package com.smartslot.db;

import com.smartslot.exception.ConfigurationException;
import com.smartslot.exception.DatabaseConnectionException;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseConnectionMessagesTest {

    @Test
    void classifiesAccessDeniedAsCredentialsRejected() {
        SQLException sql = new SQLException("Access denied for user 'smartslot_app'@'localhost'", "28000", 1045);
        String message = DatabaseConnectionMessages.fromThrowable(
                new DatabaseConnectionException("Failed to acquire JDBC connection", sql));
        assertEquals(DatabaseConnectionMessages.CREDENTIALS_REJECTED, message);
        assertFalse(message.toLowerCase().contains("password="));
    }

    @Test
    void classifiesUnknownDatabase() {
        SQLException sql = new SQLException("Unknown database 'smartslot_dbx'", "42000", 1049);
        String message = DatabaseConnectionMessages.fromThrowable(
                new DatabaseConnectionException("Failed", sql));
        assertEquals(DatabaseConnectionMessages.DATABASE_NOT_FOUND, message);
    }

    @Test
    void classifiesTimeout() {
        SQLException sql = new SQLException("Connect timed out connecting to 127.0.0.1", "08S01", 0);
        String message = DatabaseConnectionMessages.fromThrowable(
                new DatabaseConnectionException("Failed", sql));
        assertEquals(DatabaseConnectionMessages.CONNECTION_TIMED_OUT, message);
    }

    @Test
    void classifiesConnectionRefusedAsServerUnavailable() {
        SQLException sql = new SQLException("Communications link failure: Connection refused", "08S01", 0);
        String message = DatabaseConnectionMessages.fromThrowable(
                new DatabaseConnectionException("Failed", sql));
        assertEquals(DatabaseConnectionMessages.SERVER_UNAVAILABLE, message);
    }

    @Test
    void configurationExceptionMapsSafely() {
        String message = DatabaseConnectionMessages.fromThrowable(
                new ConfigurationException("Database password is missing."));
        assertEquals(DatabaseConnectionMessages.CONFIGURATION_INCOMPLETE, message);
    }

    @Test
    void withDiagnostics_neverIncludesSecrets() {
        JdbcFailureDiagnostics.Report report = JdbcFailureDiagnostics.analyze(
                new SQLException("Access denied for user 'x'@'y' (using password: YES)", "28000", 1045));
        String text = DatabaseConnectionMessages.withDiagnostics(
                DatabaseConnectionMessages.CREDENTIALS_REJECTED, report);
        assertTrue(text.contains("SQLState=28000"));
        assertFalse(text.toLowerCase().contains("password=secret"));
    }
}
