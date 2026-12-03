package com.smartslot.service;

import com.smartslot.dao.jdbc.JdbcDependencyDao;
import com.smartslot.dao.jdbc.JdbcDepartmentDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.exception.DependencyException;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.Department;
import com.smartslot.service.support.AcademicConstraints;
import com.smartslot.service.support.SessionGuard;
import com.smartslot.session.SessionManager;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class DepartmentService {

    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;
    private final JdbcDepartmentDao departmentDao;
    private final JdbcDependencyDao dependencyDao;

    public DepartmentService(
            TransactionManager transactionManager,
            SessionManager sessionManager,
            JdbcDepartmentDao departmentDao,
            JdbcDependencyDao dependencyDao) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.sessionManager = Objects.requireNonNull(sessionManager);
        this.departmentDao = Objects.requireNonNull(departmentDao);
        this.dependencyDao = Objects.requireNonNull(dependencyDao);
    }

    public List<Department> listAll() {
        return transactionManager.executeInTransaction(departmentDao::findAll);
    }

    public List<Department> listActive() {
        return transactionManager.executeInTransaction(departmentDao::findActive);
    }

    public long create(String code, String name, boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        Department department = new Department();
        department.setCode(AcademicConstraints.normalizeCode(code, "Department code"));
        department.setName(AcademicConstraints.requireText(name, "Department name", AcademicConstraints.NAME_MAX));
        department.setActive(active);
        try {
            return transactionManager.executeInTransaction(
                    (com.smartslot.db.TransactionCallback<Long>) c -> departmentDao.insert(c, department));
        } catch (DataIntegrityException ex) {
            throw duplicateOrRethrow(ex, "A department with this code already exists.");
        }
    }

    public void update(long id, String code, String name, boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        String normalizedCode = AcademicConstraints.normalizeCode(code, "Department code");
        String normalizedName = AcademicConstraints.requireText(name, "Department name", AcademicConstraints.NAME_MAX);
        try {
            transactionManager.executeInTransaction(c -> {
                Department existing = departmentDao.findById(c, id)
                        .orElseThrow(() -> new ValidationException("Department was not found."));
                if (existing.isActive() && !active) {
                    assertSafeDeactivation(c, id);
                }
                existing.setCode(normalizedCode);
                existing.setName(normalizedName);
                existing.setActive(active);
                int updated = departmentDao.update(c, existing);
                if (updated != 1) {
                    throw new ValidationException("Department could not be updated.");
                }
                return null;
            });
        } catch (DataIntegrityException ex) {
            throw duplicateOrRethrow(ex, "A department with this code already exists.");
        }
    }

    public void setActive(long id, boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        transactionManager.executeInTransaction(c -> {
            Department existing = departmentDao.findById(c, id)
                    .orElseThrow(() -> new ValidationException("Department was not found."));
            if (existing.isActive() && !active) {
                assertSafeDeactivation(c, id);
            }
            existing.setActive(active);
            if (departmentDao.update(c, existing) != 1) {
                throw new ValidationException("Department could not be updated.");
            }
            return null;
        });
    }

    private void assertSafeDeactivation(java.sql.Connection c, long id) throws java.sql.SQLException {
        int faculty = dependencyDao.countActiveFacultyInDepartment(c, id);
        int subjects = dependencyDao.countActiveSubjectsInDepartment(c, id);
        int batches = dependencyDao.countActiveBatchesInDepartment(c, id);
        if (faculty + subjects + batches > 0) {
            throw new DependencyException(
                    "Cannot deactivate department while it has active faculty (" + faculty
                            + "), subjects (" + subjects + ") or batches (" + batches + ").",
                    "department-dependents");
        }
    }

    private static ValidationException duplicateOrRethrow(DataIntegrityException ex, String message) {
        String sqlState = ex.getSqlState();
        if (sqlState != null && sqlState.startsWith("23")) {
            return new ValidationException(message);
        }
        String lower = String.valueOf(ex.getMessage()).toLowerCase(Locale.ROOT);
        if (lower.contains("duplicate") || lower.contains("unique")) {
            return new ValidationException(message);
        }
        throw ex;
    }
}
