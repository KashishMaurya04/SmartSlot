package com.smartslot.dao;

import com.smartslot.model.Department;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface DepartmentDao {
    Optional<Department> findById(Connection connection, long id);
    Optional<Department> findByCode(Connection connection, String code);
    List<Department> findAll(Connection connection);
    List<Department> findActive(Connection connection);
    long insert(Connection connection, Department department);
    int update(Connection connection, Department department);
}
