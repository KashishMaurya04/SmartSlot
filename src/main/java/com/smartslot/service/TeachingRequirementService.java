package com.smartslot.service;

import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcBatchDao;
import com.smartslot.dao.jdbc.JdbcDependencyDao;
import com.smartslot.dao.jdbc.JdbcFacultyDao;
import com.smartslot.dao.jdbc.JdbcFacultySubjectDao;
import com.smartslot.dao.jdbc.JdbcSubjectDao;
import com.smartslot.dao.jdbc.JdbcTeachingRequirementDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.exception.DependencyException;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.Batch;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultySubject;
import com.smartslot.model.Subject;
import com.smartslot.model.TeachingRequirement;
import com.smartslot.model.enums.RoomType;
import com.smartslot.service.support.AcademicConstraints;
import com.smartslot.service.support.SessionGuard;
import com.smartslot.service.support.TermEditPolicy;
import com.smartslot.session.SessionManager;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

public final class TeachingRequirementService {

    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;
    private final JdbcTeachingRequirementDao requirementDao;
    private final JdbcAcademicTermDao academicTermDao;
    private final JdbcBatchDao batchDao;
    private final JdbcSubjectDao subjectDao;
    private final JdbcFacultyDao facultyDao;
    private final JdbcFacultySubjectDao facultySubjectDao;
    private final JdbcDependencyDao dependencyDao;

    public TeachingRequirementService(
            TransactionManager transactionManager,
            SessionManager sessionManager,
            JdbcTeachingRequirementDao requirementDao,
            JdbcAcademicTermDao academicTermDao,
            JdbcBatchDao batchDao,
            JdbcSubjectDao subjectDao,
            JdbcFacultyDao facultyDao,
            JdbcFacultySubjectDao facultySubjectDao,
            JdbcDependencyDao dependencyDao) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.sessionManager = Objects.requireNonNull(sessionManager);
        this.requirementDao = Objects.requireNonNull(requirementDao);
        this.academicTermDao = Objects.requireNonNull(academicTermDao);
        this.batchDao = Objects.requireNonNull(batchDao);
        this.subjectDao = Objects.requireNonNull(subjectDao);
        this.facultyDao = Objects.requireNonNull(facultyDao);
        this.facultySubjectDao = Objects.requireNonNull(facultySubjectDao);
        this.dependencyDao = Objects.requireNonNull(dependencyDao);
    }

    public List<TeachingRequirement> listByTerm(long termId) {
        return transactionManager.executeInTransaction(
                (com.smartslot.db.TransactionCallback<List<TeachingRequirement>>)
                        c -> requirementDao.findByTermId(c, termId));
    }

    public List<TeachingRequirement> listActiveByTerm(long termId) {
        return transactionManager.executeInTransaction(
                (com.smartslot.db.TransactionCallback<List<TeachingRequirement>>)
                        c -> requirementDao.findActiveByTerm(c, termId));
    }

    public List<Faculty> listQualifiedFacultyForSubject(long subjectId) {
        return transactionManager.executeInTransaction(c -> {
            List<FacultySubject> quals = facultySubjectDao.findBySubjectId(c, subjectId);
            return quals.stream()
                    .map(q -> facultyDao.findById(c, q.getFacultyId()).orElse(null))
                    .filter(Objects::nonNull)
                    .filter(Faculty::isActive)
                    .collect(Collectors.toList());
        });
    }

    public long create(
            long academicTermId,
            long batchId,
            long subjectId,
            Long assignedFacultyId,
            int sessionsPerWeek,
            int periodsPerSession,
            RoomType requiredRoomType,
            int priority,
            boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        TeachingRequirement requirement = build(
                null, academicTermId, batchId, subjectId, assignedFacultyId,
                sessionsPerWeek, periodsPerSession, requiredRoomType, priority, active);
        try {
            return transactionManager.executeInTransaction(c -> {
                validateGraph(c, requirement);
                return requirementDao.insert(c, requirement);
            });
        } catch (DataIntegrityException ex) {
            throw duplicate(ex, "A teaching requirement already exists for this term, batch and subject.");
        }
    }

    public void update(
            long id,
            long academicTermId,
            long batchId,
            long subjectId,
            Long assignedFacultyId,
            int sessionsPerWeek,
            int periodsPerSession,
            RoomType requiredRoomType,
            int priority,
            boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        try {
            transactionManager.executeInTransaction(c -> {
                TeachingRequirement existing = requirementDao.findById(c, id)
                        .orElseThrow(() -> new ValidationException("Teaching requirement was not found."));
                if (existing.isActive() && !active) {
                    int entries = dependencyDao.countTimetableEntriesForRequirement(c, id);
                    if (entries > 0) {
                        throw new DependencyException(
                                "Cannot deactivate requirement while timetable entries reference it.",
                                "timetable-entries");
                    }
                }
                TeachingRequirement updated = build(
                        id, academicTermId, batchId, subjectId, assignedFacultyId,
                        sessionsPerWeek, periodsPerSession, requiredRoomType, priority, active);
                validateGraph(c, updated);
                if (requirementDao.update(c, updated) != 1) {
                    throw new ValidationException("Teaching requirement could not be updated.");
                }
                return null;
            });
        } catch (DataIntegrityException ex) {
            throw duplicate(ex, "A teaching requirement already exists for this term, batch and subject.");
        }
    }

    public int totalWeeklyPeriods(long termId) {
        return listActiveByTerm(termId).stream().mapToInt(TeachingRequirement::weeklyOccupiedPeriods).sum();
    }

    private TeachingRequirement build(
            Long id,
            long academicTermId,
            long batchId,
            long subjectId,
            Long assignedFacultyId,
            int sessionsPerWeek,
            int periodsPerSession,
            RoomType requiredRoomType,
            int priority,
            boolean active) {
        AcademicConstraints.requireRange(sessionsPerWeek, 1, 10, "Sessions per week");
        AcademicConstraints.requireRange(periodsPerSession, 1, 4, "Periods per session");
        AcademicConstraints.requireRange(priority, 1, 10, "Priority");
        if (requiredRoomType == null) {
            throw new ValidationException("Required room type is required.");
        }
        TeachingRequirement requirement = new TeachingRequirement();
        requirement.setId(id);
        requirement.setAcademicTermId(academicTermId);
        requirement.setBatchId(batchId);
        requirement.setSubjectId(subjectId);
        requirement.setAssignedFacultyId(assignedFacultyId);
        requirement.setSessionsPerWeek(sessionsPerWeek);
        requirement.setPeriodsPerSession(periodsPerSession);
        requirement.setRequiredRoomType(requiredRoomType);
        requirement.setPriority(priority);
        requirement.setActive(active);
        return requirement;
    }

    private void validateGraph(java.sql.Connection c, TeachingRequirement requirement) {
        AcademicTerm term = academicTermDao.findById(c, requirement.getAcademicTermId())
                .orElseThrow(() -> new ValidationException("Academic term was not found."));
        TermEditPolicy.requireEditable(term);
        Batch batch = batchDao.findById(c, requirement.getBatchId())
                .orElseThrow(() -> new ValidationException("Batch was not found."));
        Subject subject = subjectDao.findById(c, requirement.getSubjectId())
                .orElseThrow(() -> new ValidationException("Subject was not found."));
        if (requirement.isActive()) {
            if (!batch.isActive()) {
                throw new ValidationException("Active requirements require an active batch.");
            }
            if (!subject.isActive()) {
                throw new ValidationException("Active requirements require an active subject.");
            }
        }
        Long assignedFacultyId = requirement.getAssignedFacultyId();
        if (assignedFacultyId != null) {
            Faculty faculty = facultyDao.findById(c, assignedFacultyId)
                    .orElseThrow(() -> new ValidationException("Assigned faculty was not found."));
            if (!faculty.isActive()) {
                throw new ValidationException("Assigned faculty must be active.");
            }
            boolean qualified = facultySubjectDao.findByFacultyId(c, assignedFacultyId).stream()
                    .anyMatch(q -> Objects.equals(q.getSubjectId(), requirement.getSubjectId()));
            if (!qualified) {
                throw new ValidationException(
                        "Assigned faculty must be qualified for the selected subject.");
            }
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
