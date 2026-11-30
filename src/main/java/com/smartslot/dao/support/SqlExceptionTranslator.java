package com.smartslot.dao.support;

import com.smartslot.exception.DataAccessException;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.exception.PersistenceException;

import java.sql.SQLException;

public final class SqlExceptionTranslator {

    private SqlExceptionTranslator() {
    }

    public static PersistenceException translate(String message, SQLException ex) {
        String sqlState = ex.getSQLState();
        int vendorCode = ex.getErrorCode();
        // 23xxx = integrity class; 1062 duplicate; 1451/1452 FK; 3819 CHECK constraint
        if ((sqlState != null && sqlState.startsWith("23"))
                || vendorCode == 1062
                || vendorCode == 1451
                || vendorCode == 1452
                || vendorCode == 3819) {
            return new DataIntegrityException(message + " Integrity constraint violated.", ex, sqlState);
        }
        return new DataAccessException(message, ex, sqlState);
    }
}
