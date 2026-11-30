package com.smartslot.db;

import com.smartslot.exception.DatabaseConnectionException;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataSourceConnectionProviderTest {

    @Test
    void getConnection_wrapsSqlFailure() {
        DataSource dataSource = new DataSource() {
            @Override
            public java.sql.Connection getConnection() throws SQLException {
                throw new SQLException("refused", "08001");
            }

            @Override
            public java.sql.Connection getConnection(String username, String password) {
                throw new UnsupportedOperationException();
            }

            @Override
            public <T> T unwrap(Class<T> iface) {
                throw new UnsupportedOperationException();
            }

            @Override
            public boolean isWrapperFor(Class<?> iface) {
                return false;
            }

            @Override
            public java.io.PrintWriter getLogWriter() {
                return null;
            }

            @Override
            public void setLogWriter(java.io.PrintWriter out) {
            }

            @Override
            public void setLoginTimeout(int seconds) {
            }

            @Override
            public int getLoginTimeout() {
                return 0;
            }

            @Override
            public java.util.logging.Logger getParentLogger() {
                return java.util.logging.Logger.getGlobal();
            }
        };

        DataSourceConnectionProvider provider = new DataSourceConnectionProvider(dataSource);
        DatabaseConnectionException ex = assertThrows(DatabaseConnectionException.class, provider::getConnection);
        assertTrue(ex.getMessage().contains("Failed to acquire JDBC connection"));
        assertEquals("08001", ((SQLException) ex.getCause()).getSQLState());
        assertFalseContainsPassword(ex);
    }

    private static void assertFalseContainsPassword(Throwable ex) {
        String message = String.valueOf(ex.getMessage()).toLowerCase();
        org.junit.jupiter.api.Assertions.assertFalse(message.contains("password="));
        org.junit.jupiter.api.Assertions.assertFalse(message.contains("pwd="));
    }
}
