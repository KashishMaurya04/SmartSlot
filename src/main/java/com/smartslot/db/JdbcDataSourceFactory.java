package com.smartslot.db;

import com.mysql.cj.jdbc.MysqlDataSource;
import com.smartslot.config.AppConfig;
import com.smartslot.exception.ConfigurationException;

import javax.sql.DataSource;
import java.time.Duration;

/**
 * Creates a MySQL {@link DataSource} from {@link AppConfig} without a custom pool.
 */
public final class JdbcDataSourceFactory {

    public static final int DEFAULT_CONNECT_TIMEOUT_MS = (int) Duration.ofSeconds(5).toMillis();
    public static final int DEFAULT_SOCKET_TIMEOUT_MS = (int) Duration.ofSeconds(30).toMillis();

    private JdbcDataSourceFactory() {
    }

    public static DataSource create(AppConfig config) {
        AppConfig validated = config.requireCompleteDatabaseConfig();
        try {
            MysqlDataSource dataSource = new MysqlDataSource();
            dataSource.setUrl(validated.getDatabaseUrl());
            dataSource.setUser(validated.getDatabaseUser());
            dataSource.setPassword(validated.requireDatabasePassword());
            dataSource.setConnectTimeout(DEFAULT_CONNECT_TIMEOUT_MS);
            dataSource.setSocketTimeout(DEFAULT_SOCKET_TIMEOUT_MS);
            return dataSource;
        } catch (ConfigurationException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ConfigurationException("Unable to create MySQL DataSource from AppConfig.", ex);
        }
    }
}
