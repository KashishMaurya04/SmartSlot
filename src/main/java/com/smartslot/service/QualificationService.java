package com.smartslot.service;

import com.smartslot.dao.jdbc.JdbcDependencyDao;
import com.smartslot.dao.jdbc.JdbcFacultyDao;
import com.smartslot.dao.jdbc.JdbcFacultySubjectDao;
import com.smartslot.dao.jdbc.JdbcSubjectDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.exception.DependencyException;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultySubject;
import com.smartslot.model.Subject;
import com.smartslot.service.support.SessionGuard;
import com.smartslot.session.SessionManager;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class QualificationService {

    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;
    private final JdbcFacultySubjectDao facultySubjectDao;
    private final JdbcFacultyDao facultyDao;
    private final JdbcSubjectDao subjectDao;
    private final JdbcDependencyDao dependencyDao;

    public QualificationService(
            TransactionManager transactionManager,
            SessionManager sessionManager,
            JdbcFacultySubjectDao facultySubjectDao,
            JdbcFacultyDao facultyDao,
            JdbcSubjectDao subjectDao,
            JdbcDependencyDao dependencyDao) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.sessionManager = Objects.requireNonNull(sessionManager);
        this.facultySubjectDao = Objects.requireNonNull(facultySubjectDao);
        this.facultyDao = Objects.requireNonNull(facultyDao);
        this.subjectDao = Objects.requireNonNull(subjectDao);
        this.dependencyDao = Objects.requireNonNull(dependencyDao);
    }

    public List<FacultySubject> listAll() {
        return transactionManager.executeInTransaction(facultySubjectDao::findAll);
    }

    public List<FacultySubject> listByFaculty(long facultyId) {
        return transactionManager.executeInTransaction(
                (com.smartslot.db.TransactionCallback<List<FacultySubject>>)
                        c -> facultySubjectDao.findByFacultyId(c, facultyId));
    }

    public void add(long facultyId, long subjectId) {
        SessionGuard.requireAdministrator(sessionManager);
        try {
            transactionManager.executeInTransaction(c -> {
                Faculty faculty = facultyDao.findById(c, facultyId)
                        .orElseThrow(() -> new ValidationException("Faculty was not found."));
                Subject subject = subjectDao.findById(c, subjectId)
                        .orElseThrow(() -> new ValidationException("Subject was not found."));
                if (!faculty.isActive() || !subject.isActive()) {
                    throw new ValidationException("New qualifications require active faculty and subject.");
                }
                int inserted = facultySubjectDao.insert(c, facultyId, subjectId);
                if (inserted != 1) {
                    throw new ValidationException("Qualification could not be added.");
                }
                return null;
            });
        } catch (DataIntegrityException ex) {
            throw duplicate(ex, "This faculty is already qualified for the selected subject.");
        }
    }

    public void addAll(long facultyId, List<Long> subjectIds) {
        SessionGuard.requireAdministrator(sessionManager);
        List<Long> ids = subjectIds == null ? List.of() : List.copyOf(subjectIds);
        transactionManager.executeInTransaction(c -> {
            Faculty faculty = facultyDao.findById(c, facultyId)
                    .orElseThrow(() -> new ValidationException("Faculty was not found."));
            if (!faculty.isActive()) {
                throw new ValidationException("New qualifications require active faculty.");
            }
            for (Long subjectId : ids) {
                Subject subject = subjectDao.findById(c, subjectId)
                        .orElseThrow(() -> new ValidationException("Subject was not found."));
                if (!subject.isActive()) {
                    throw new ValidationException("Subject " + subject.getCode() + " is inactive.");
                }
                try {
                    facultySubjectDao.insert(c, facultyId, subjectId);
                } catch (DataIntegrityException ex) {
                    throw duplicate(ex, "Duplicate qualification for subject " + subject.getCode() + ".");
                }
            }
            return null;
        });
    }

    public void remove(long facultyId, long subjectId) {
        SessionGuard.requireAdministrator(sessionManager);
        transactionManager.executeInTransaction(c -> {
            int assigned = dependencyDao.countActiveRequirementsAssignedToQualification(c, facultyId, subjectId);
            if (assigned > 0) {
                throw new DependencyException(
                        "Cannot remove qualification while " + assigned
                                + " active teaching requirement(s) mandatorily assign this faculty to the subject.",
                        "teaching-requirements");
            }
            int deleted = facultySubjectDao.delete(c, facultyId, subjectId);
            if (deleted != 1) {
                throw new ValidationException("Qualification was not found.");
            }
            return null;
        });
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
