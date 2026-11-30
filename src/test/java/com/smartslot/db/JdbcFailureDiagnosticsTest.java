package com.smartslot.db;

import com.smartslot.exception.DatabaseConnectionException;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcFailureDiagnosticsTest {

    @Test
    void analyze_classifiesAccessDeniedAsAuthenticationFailure() {
        SQLException sql = new SQLException(
                "Access denied for user 'smartslot_app'@'localhost' (using password: YES)",
                "28000",
                1045);
        DatabaseConnectionException wrapped =
                new DatabaseConnectionException("Failed to acquire JDBC connection to smartslot_db.", sql);

        JdbcFailureDiagnostics.Report report = JdbcFailureDiagnostics.analyze(wrapped);

        assertEquals(JdbcFailureDiagnostics.Category.AUTHENTICATION_FAILURE, report.category());
        assertEquals("28000", report.sqlState());
        assertEquals(1045, report.vendorErrorCode());
        assertTrue(report.sanitizedMessage().contains("Access denied"));
        assertTrue(wrapped.getMessage().contains("SQLState=28000"));
        assertTrue(wrapped.getMessage().contains("vendorCode=1045"));
        assertEquals(sql, wrapped.getCause());
    }

    @Test
    void analyze_classifiesCommunicationsLinkAsNetworkFailure() {
        SQLException sql = new SQLException("Communications link failure", "08S01", 0);
        JdbcFailureDiagnostics.Report report = JdbcFailureDiagnostics.analyze(sql);
        assertEquals(JdbcFailureDiagnostics.Category.NETWORK_CONNECTION_FAILURE, report.category());
        assertEquals("08S01", report.sqlState());
    }

    @Test
    void sanitize_redactsEmbeddedPasswordAssignments() {
        String sanitized = JdbcFailureDiagnostics.sanitize("boom password=super-secret&x=1");
        assertFalse(sanitized.contains("super-secret"));
        assertTrue(sanitized.contains("password=***"));
    }
}
