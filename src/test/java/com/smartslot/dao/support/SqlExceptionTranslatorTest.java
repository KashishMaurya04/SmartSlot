package com.smartslot.dao.support;

import com.smartslot.exception.DataAccessException;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.exception.PersistenceException;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

class SqlExceptionTranslatorTest {

    @Test
    void translate_mapsIntegritySqlStateToDataIntegrityException() {
        SQLException cause = new SQLException("duplicate", "23000");
        PersistenceException translated = SqlExceptionTranslator.translate("Insert failed.", cause);
        assertInstanceOf(DataIntegrityException.class, translated);
        assertEquals("23000", translated.getSqlState());
        assertSame(cause, translated.getCause());
    }

    @Test
    void translate_mapsOtherSqlStateToDataAccessException() {
        SQLException cause = new SQLException("syntax", "42000");
        PersistenceException translated = SqlExceptionTranslator.translate("Query failed.", cause);
        assertInstanceOf(DataAccessException.class, translated);
        assertEquals("42000", translated.getSqlState());
    }

    @Test
    void translate_mapsMysqlCheckConstraintVendorCode() {
        SQLException cause = new SQLException("Check constraint violated", "HY000", 3819);
        PersistenceException translated = SqlExceptionTranslator.translate("Insert failed.", cause);
        assertInstanceOf(DataIntegrityException.class, translated);
        assertEquals("HY000", translated.getSqlState());
    }
}
