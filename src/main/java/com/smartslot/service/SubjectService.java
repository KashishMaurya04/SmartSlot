package com.smartslot.service;

import com.smartslot.dao.jdbc.JdbcDependencyDao;
import com.smartslot.dao.jdbc.JdbcDepartmentDao;
import com.smartslot.dao.jdbc.JdbcSubjectDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.exception.DependencyException;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.Department;
import com.smartslot.model.Subject;
import com.smartslot.model.enums.SubjectClassification;
import com.smartslot.service.support.AcademicConstraints;
import com.smartslot.service.support.SessionGuard;
import com.smartslot.session.SessionManager;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class SubjectService {

    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;
    private final JdbcSubjectDao subjectDao;
    private final JdbcDepartmentDao departmentDao;
    private final JdbcDependencyDao dependencyDao;

    public SubjectService(
            TransactionManager transactionManager,
            SessionManager sessionManager,
            JdbcSubjectDao subjectDao,
            JdbcDepartmentDao departmentDao,
            JdbcDependencyDao dependencyDao) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.sessionManager = Objects.requireNonNull(sessionManager);
        this.subjectDao = Objects.requireNonNull(subjectDao);
        this.departmentDao = Objects.requireNonNull(departmentDao);
        this.dependencyDao = Objects.requireNonNull(dependencyDao);
    }

    public List<Subject> listAll() {
        return transactionManager.executeInTransaction(subjectDao::findAll);
    }

    public List<Subject> listActive() {
        return transactionManager.executeInTransaction(subjectDao::findActive);
    }

    public long create(
            long departmentId,
            String code,
            String name,
            SubjectClassification classification,
            boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        Subject subject = build(null, departmentId, code, name, classification, active);
        try {
            return transactionManager.executeInTransaction(c -> {
                validateDepartment(c, departmentId, active);
                return subjectDao.insert(c, subject);
            });
        } catch (DataIntegrityException ex) {
            throw duplicate(ex, "A subject with this code already exists in the selected department.");
        }
    }

    public void update(
            long id,
            long departmentId,
            String code,
            String name,
            SubjectClassification classification,
            boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        try {
            transactionManager.executeInTransaction(c -> {
                Subject existing = subjectDao.findById(c, id)
                        .orElseThrow(() -> new ValidationException("Subject was not found."));
                if (existing.isActive() && !active) {
                    assertSafeDeactivation(c, id);
                }
                validateDepartment(c, departmentId, active);
                Subject updated = build(id, departmentId, code, name, classification, active);
                if (subjectDao.update(c, updated) != 1) {
                    throw new ValidationException("Subject could not be updated.");
                }
                return null;
            });
        } catch (DataIntegrityException ex) {
            throw duplicate(ex, "A subject with this code already exists in the selected department.");
        }
    }

    public void setActive(long id, boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        transactionManager.executeInTransaction(c -> {
            Subject existing = subjectDao.findById(c, id)
                    .orElseThrow(() -> new ValidationException("Subject was not found."));
            if (existing.isActive() && !active) {
                assertSafeDeactivation(c, id);
            }
            if (active) {
                validateDepartment(c, existing.getDepartmentId(), true);
            }
            existing.setActive(active);
            if (subjectDao.update(c, existing) != 1) {
                throw new ValidationException("Subject could not be updated.");
            }
            return null;
        });
    }

    private Subject build(
            Long id,
            long departmentId,
            String code,
            String name,
            SubjectClassification classification,
            boolean active) {
        if (classification == null) {
            throw new ValidationException("Subject classification is required.");
        }
        Subject subject = new Subject();
        subject.setId(id);
        subject.setDepartmentId(departmentId);
        subject.setCode(AcademicConstraints.normalizeCode(code, "Subject code"));
        subject.setName(AcademicConstraints.requireText(name, "Subject name", AcademicConstraints.NAME_MAX));
        subject.setClassification(classification);
        subject.setActive(active);
        return subject;
    }

    private void validateDepartment(java.sql.Connection c, long departmentId, boolean requireActive)
            throws java.sql.SQLException {
        Department department = departmentDao.findById(c, departmentId)
                .orElseThrow(() -> new ValidationException("Department was not found."));
        if (requireActive && !department.isActive()) {
            throw new ValidationException("Active subjects require an active department.");
        }
    }

    private void assertSafeDeactivation(java.sql.Connection c, long subjectId) throws java.sql.SQLException {
        int requirements = dependencyDao.countActiveRequirementsForSubject(c, subjectId);
        if (requirements > 0) {
            throw new DependencyException(
                    "Cannot deactivate subject while " + requirements
                            + " active teaching requirement(s) depend on it.",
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
