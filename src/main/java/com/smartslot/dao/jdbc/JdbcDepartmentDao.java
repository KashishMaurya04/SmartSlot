package com.smartslot.dao.jdbc;

import com.smartslot.dao.DepartmentDao;
import com.smartslot.dao.support.JdbcSupport;
import com.smartslot.model.Department;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public final class JdbcDepartmentDao implements DepartmentDao {

    private static final String SELECT_COLS =
            "id, code, name, active, created_at, updated_at";

    @Override
    public Optional<Department> findById(Connection connection, long id) {
        return JdbcSupport.queryOptional(
                connection,
                "SELECT " + SELECT_COLS + " FROM departments WHERE id = ?",
                ps -> ps.setLong(1, id),
                JdbcDepartmentDao::mapRow);
    }

    @Override
    public Optional<Department> findByCode(Connection connection, String code) {
        return JdbcSupport.queryOptional(
                connection,
                "SELECT " + SELECT_COLS + " FROM departments WHERE code = ?",
                ps -> ps.setString(1, code),
                JdbcDepartmentDao::mapRow);
    }

    @Override
    public List<Department> findAll(Connection connection) {
        return JdbcSupport.queryList(
                connection,
                "SELECT " + SELECT_COLS + " FROM departments ORDER BY code",
                null,
                JdbcDepartmentDao::mapRow);
    }

    @Override
    public List<Department> findActive(Connection connection) {
        return JdbcSupport.queryList(
                connection,
                "SELECT " + SELECT_COLS + " FROM departments WHERE active = 1 ORDER BY code",
                null,
                JdbcDepartmentDao::mapRow);
    }

    @Override
    public long insert(Connection connection, Department department) {
        return JdbcSupport.insertAndReturnKey(
                connection,
                "INSERT INTO departments (code, name, active) VALUES (?, ?, ?)",
                ps -> {
                    ps.setString(1, department.getCode());
                    ps.setString(2, department.getName());
                    ps.setInt(3, department.isActive() ? 1 : 0);
                });
    }

    @Override
    public int update(Connection connection, Department department) {
        return JdbcSupport.update(
                connection,
                "UPDATE departments SET code = ?, name = ?, active = ? WHERE id = ?",
                ps -> {
                    ps.setString(1, department.getCode());
                    ps.setString(2, department.getName());
                    ps.setInt(3, department.isActive() ? 1 : 0);
                    ps.setLong(4, department.getId());
                });
    }

    private static Department mapRow(ResultSet rs) throws SQLException {
        Department department = new Department();
        department.setId(rs.getLong("id"));
        department.setCode(rs.getString("code"));
        department.setName(rs.getString("name"));
        department.setActive(JdbcSupport.getBooleanFlag(rs, "active"));
        department.setCreatedAt(JdbcSupport.getLocalDateTime(rs, "created_at"));
        department.setUpdatedAt(JdbcSupport.getLocalDateTime(rs, "updated_at"));
        return department;
    }
}
