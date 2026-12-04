package com.smartslot.config;

import java.util.Objects;

/**
 * Non-secret database connection settings suitable for local JSON persistence.
 */
public final class DatabaseConnectionSettings {

    public static final String DEFAULT_HOST = "127.0.0.1";
    public static final int DEFAULT_PORT = 3306;
    public static final String DEFAULT_DATABASE = "smartslot_db";
    public static final String DEFAULT_USERNAME = "smartslot_app";

    private final String host;
    private final int port;
    private final String database;
    private final String username;

    public DatabaseConnectionSettings(String host, int port, String database, String username) {
        this.host = Objects.requireNonNull(host, "host").trim();
        this.port = port;
        this.database = Objects.requireNonNull(database, "database").trim();
        this.username = Objects.requireNonNull(username, "username").trim();
    }

    public static DatabaseConnectionSettings defaults() {
        return new DatabaseConnectionSettings(
                DEFAULT_HOST, DEFAULT_PORT, DEFAULT_DATABASE, DEFAULT_USERNAME);
    }

    public String host() {
        return host;
    }

    public int port() {
        return port;
    }

    public String database() {
        return database;
    }

    public String username() {
        return username;
    }

    public String toJdbcUrl() {
        return "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?serverTimezone=Asia/Kolkata"
                + "&characterEncoding=UTF-8";
    }

    public AppConfig toAppConfig(String password) {
        return AppConfig.of(toJdbcUrl(), username, password);
    }

    public boolean isValidShape() {
        return !host.isBlank()
                && port > 0
                && port <= 65535
                && DEFAULT_DATABASE.equals(database)
                && !username.isBlank();
    }
}
