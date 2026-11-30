package com.smartslot.db;

import com.smartslot.exception.DatabaseConnectionException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Connection provider backed by a {@link DataSource}. Does not cache connections.
 */
public final class DataSourceConnectionProvider implements ConnectionProvider {

    private final DataSource dataSource;

    public DataSourceConnectionProvider(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
    }

    @Override
    public Connection getConnection() {
        try {
            Connection connection = dataSource.getConnection();
            if (connection == null) {
                throw new DatabaseConnectionException("DataSource returned a null connection.", null);
            }
            return connection;
        } catch (SQLException ex) {
            throw new DatabaseConnectionException("Failed to acquire JDBC connection to smartslot_db.", ex);
        }
    }
}
