package com.smartslot.db;

import com.smartslot.exception.DatabaseConnectionException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Read-only connectivity probe. Does not mutate data.
 */
public final class DatabaseHealthCheck {

    private final ConnectionProvider connectionProvider;

    public DatabaseHealthCheck(ConnectionProvider connectionProvider) {
        this.connectionProvider = Objects.requireNonNull(connectionProvider, "connectionProvider");
    }

    public DatabaseHealthReport check() {
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT 1 AS ok, DATABASE() AS db_name, CURRENT_USER() AS authenticated_account, VERSION() AS server_version")) {
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new DatabaseConnectionException("Health check query returned no rows.", null);
                }
                return new DatabaseHealthReport(
                        rs.getInt("ok") == 1,
                        rs.getString("db_name"),
                        rs.getString("authenticated_account"),
                        rs.getString("server_version"));
            }
        } catch (SQLException ex) {
            throw new DatabaseConnectionException("Database health check failed.", ex);
        }
    }

    public record DatabaseHealthReport(
            boolean selectOneSucceeded,
            String databaseName,
            String authenticatedAccount,
            String serverVersion
    ) {
        public boolean isHealthy() {
            return selectOneSucceeded
                    && "smartslot_db".equals(databaseName)
                    && authenticatedAccount != null
                    && authenticatedAccount.startsWith("smartslot_app@");
        }
    }
}
