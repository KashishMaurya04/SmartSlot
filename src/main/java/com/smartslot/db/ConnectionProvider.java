package com.smartslot.db;

import java.sql.Connection;

/**
 * Supplies JDBC connections. Callers own closing unless a transaction manager manages the lifecycle.
 */
@FunctionalInterface
public interface ConnectionProvider {

    Connection getConnection();
}
