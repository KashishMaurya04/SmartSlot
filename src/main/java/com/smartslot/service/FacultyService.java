package com.smartslot.service;

import com.smartslot.dao.jdbc.JdbcDependencyDao;
import com.smartslot.dao.jdbc.JdbcDepartmentDao;
import com.smartslot.dao.jdbc.JdbcFacultyDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.exception.DependencyException;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.Department;
import com.smartslot.model.Faculty;
import com.smartslot.service.support.AcademicConstraints;
import com.smartslot.service.support.SessionGuard;
import com.smartslot.session.SessionManager;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class FacultyService {

    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;
    private final JdbcFacultyDao facultyDao;
    private final JdbcDepartmentDao departmentDao;
    private final JdbcDependencyDao dependencyDao;

    public FacultyService(
            TransactionManager transactionManager,
            SessionManager sessionManager,
            JdbcFacultyDao facultyDao,
            JdbcDepartmentDao departmentDao,
            JdbcDependencyDao dependencyDao) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.sessionManager = Objects.requireNonNull(sessionManager);
        this.facultyDao = Objects.requireNonNull(facultyDao);
        this.departmentDao = Objects.requireNonNull(departmentDao);
        this.dependencyDao = Objects.requireNonNull(dependencyDao);
    }

    public List<Faculty> listAll() {
        return transactionManager.executeInTransaction(facultyDao::findAll);
    }

    public List<Faculty> listActive() {
        return transactionManager.executeInTransaction(facultyDao::findActive);
    }

    public long create(
            long departmentId,
            String facultyCode,
            String fullName,
            String email,
            Integer maxWeeklyPeriods,
            boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        Faculty faculty = build(null, departmentId, facultyCode, fullName, email, maxWeeklyPeriods, active);
        try {
            return transactionManager.executeInTransaction(c -> {
                validateDepartment(c, departmentId, active);
                return facultyDao.insert(c, faculty);
            });
        } catch (DataIntegrityException ex) {
            throw duplicate(ex, "A faculty member with this code already exists.");
        }
    }

    public void update(
            long id,
            long departmentId,
            String facultyCode,
            String fullName,
            String email,
            Integer maxWeeklyPeriods,
            boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        try {
            transactionManager.executeInTransaction(c -> {
                Faculty existing = facultyDao.findById(c, id)
                        .orElseThrow(() -> new ValidationException("Faculty was not found."));
                if (existing.isActive() && !active) {
                    assertSafeDeactivation(c, id);
                }
                validateDepartment(c, departmentId, active);
                Faculty updated = build(id, departmentId, facultyCode, fullName, email, maxWeeklyPeriods, active);
                if (facultyDao.update(c, updated) != 1) {
                    throw new ValidationException("Faculty could not be updated.");
                }
                return null;
            });
        } catch (DataIntegrityException ex) {
            throw duplicate(ex, "A faculty member with this code already exists.");
        }
    }

    public void setActive(long id, boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        transactionManager.executeInTransaction(c -> {
            Faculty existing = facultyDao.findById(c, id)
                    .orElseThrow(() -> new ValidationException("Faculty was not found."));
            if (existing.isActive() && !active) {
                assertSafeDeactivation(c, id);
            }
            if (active) {
                validateDepartment(c, existing.getDepartmentId(), true);
            }
            existing.setActive(active);
            if (facultyDao.update(c, existing) != 1) {
                throw new ValidationException("Faculty could not be updated.");
            }
            return null;
        });
    }

    private Faculty build(
            Long id,
            long departmentId,
            String facultyCode,
            String fullName,
            String email,
            Integer maxWeeklyPeriods,
            boolean active) {
        Faculty faculty = new Faculty();
        faculty.setId(id);
        faculty.setDepartmentId(departmentId);
        faculty.setFacultyCode(AcademicConstraints.normalizeCode(facultyCode, "Faculty code"));
        faculty.setFullName(AcademicConstraints.requireText(fullName, "Faculty name", AcademicConstraints.NAME_MAX));
        faculty.setEmail(AcademicConstraints.optionalEmail(email));
        faculty.setMaxWeeklyPeriods(AcademicConstraints.optionalPositive(maxWeeklyPeriods, "Maximum weekly periods"));
        faculty.setActive(active);
        return faculty;
    }

    private void validateDepartment(java.sql.Connection c, long departmentId, boolean requireActive)
            throws java.sql.SQLException {
        Department department = departmentDao.findById(c, departmentId)
                .orElseThrow(() -> new ValidationException("Department was not found."));
        if (requireActive && !department.isActive()) {
            throw new ValidationException("Active faculty require an active department.");
        }
    }

    private void assertSafeDeactivation(java.sql.Connection c, long facultyId) throws java.sql.SQLException {
        int requirements = dependencyDao.countActiveRequirementsForFaculty(c, facultyId);
        if (requirements > 0) {
            throw new DependencyException(
                    "Cannot deactivate faculty while " + requirements
                            + " active teaching requirement(s) assign this faculty.",
                    "teaching-requirements");
        }
    }

    private static ValidationException duplicate(DataIntegrityException ex, String message) {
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
