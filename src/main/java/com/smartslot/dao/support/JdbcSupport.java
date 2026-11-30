package com.smartslot.dao.support;

import com.smartslot.db.ConnectionProvider;
import com.smartslot.exception.DataAccessException;
import com.smartslot.exception.PersistenceException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class JdbcSupport {

    private JdbcSupport() {
    }

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    @FunctionalInterface
    public interface PreparedStatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    public static <T> Optional<T> queryOptional(
            Connection connection,
            String sql,
            PreparedStatementBinder binder,
            RowMapper<T> mapper) {
        List<T> rows = queryList(connection, sql, binder, mapper);
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        if (rows.size() > 1) {
            throw new DataAccessException("Expected at most one row, found " + rows.size() + ".", null, null);
        }
        return Optional.of(rows.getFirst());
    }

    public static <T> List<T> queryList(
            Connection connection,
            String sql,
            PreparedStatementBinder binder,
            RowMapper<T> mapper) {
        Objects.requireNonNull(connection, "connection");
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            if (binder != null) {
                binder.bind(ps);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<T> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapper.map(rs));
                }
                return List.copyOf(results);
            }
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Query failed.", ex);
        }
    }

    public static long insertAndReturnKey(
            Connection connection,
            String sql,
            PreparedStatementBinder binder) {
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            binder.bind(ps);
            int affected = ps.executeUpdate();
            if (affected != 1) {
                throw new DataAccessException("Insert affected " + affected + " rows; expected 1.", null, null);
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DataAccessException("Insert succeeded but no generated key was returned.", null, null);
                }
                return keys.getLong(1);
            }
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Insert failed.", ex);
        }
    }

    public static int update(
            Connection connection,
            String sql,
            PreparedStatementBinder binder) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.bind(ps);
            return ps.executeUpdate();
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Update failed.", ex);
        }
    }

    public static <T> T withConnection(ConnectionProvider provider, SqlFunction<Connection, T> work) {
        try (Connection connection = provider.getConnection()) {
            return work.apply(connection);
        } catch (PersistenceException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Connection-scoped SQL failed.", ex);
        } catch (Exception ex) {
            throw new DataAccessException("Unexpected persistence failure.", ex, null);
        }
    }

    @FunctionalInterface
    public interface SqlFunction<T, R> {
        R apply(T value) throws SQLException;
    }

    public static LocalDate getLocalDate(ResultSet rs, String column) throws SQLException {
        java.sql.Date value = rs.getDate(column);
        return value == null ? null : value.toLocalDate();
    }

    public static LocalTime getLocalTime(ResultSet rs, String column) throws SQLException {
        java.sql.Time value = rs.getTime(column);
        return value == null ? null : value.toLocalTime();
    }

    public static LocalDateTime getLocalDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }

    public static Instant getInstant(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }

    public static Long getNullableLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    public static Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    public static boolean getBooleanFlag(ResultSet rs, String column) throws SQLException {
        return rs.getInt(column) == 1;
    }

    public static void setNullableLong(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.BIGINT);
        } else {
            ps.setLong(index, value);
        }
    }

    public static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    public static void setLocalDate(PreparedStatement ps, int index, LocalDate value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.DATE);
        } else {
            ps.setDate(index, java.sql.Date.valueOf(value));
        }
    }

    public static void setLocalTime(PreparedStatement ps, int index, LocalTime value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.TIME);
        } else {
            ps.setTime(index, java.sql.Time.valueOf(value));
        }
    }
}
