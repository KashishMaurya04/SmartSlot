package com.smartslot.service;

import com.smartslot.dao.jdbc.JdbcBatchDao;
import com.smartslot.dao.jdbc.JdbcDependencyDao;
import com.smartslot.dao.jdbc.JdbcDepartmentDao;
import com.smartslot.dao.jdbc.JdbcRoomDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.dto.ReadinessIssue;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.exception.DependencyException;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.Batch;
import com.smartslot.model.Department;
import com.smartslot.model.Room;
import com.smartslot.model.enums.RoomType;
import com.smartslot.service.support.AcademicConstraints;
import com.smartslot.service.support.SessionGuard;
import com.smartslot.session.SessionManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class BatchService {

    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;
    private final JdbcBatchDao batchDao;
    private final JdbcDepartmentDao departmentDao;
    private final JdbcRoomDao roomDao;
    private final JdbcDependencyDao dependencyDao;

    public BatchService(
            TransactionManager transactionManager,
            SessionManager sessionManager,
            JdbcBatchDao batchDao,
            JdbcDepartmentDao departmentDao,
            JdbcRoomDao roomDao,
            JdbcDependencyDao dependencyDao) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.sessionManager = Objects.requireNonNull(sessionManager);
        this.batchDao = Objects.requireNonNull(batchDao);
        this.departmentDao = Objects.requireNonNull(departmentDao);
        this.roomDao = Objects.requireNonNull(roomDao);
        this.dependencyDao = Objects.requireNonNull(dependencyDao);
    }

    public List<Batch> listAll() {
        return transactionManager.executeInTransaction(batchDao::findAll);
    }

    public List<Batch> listActive() {
        return transactionManager.executeInTransaction(batchDao::findActive);
    }

    public long create(
            long departmentId,
            String code,
            String name,
            String programme,
            int semester,
            int studentStrength,
            boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        Batch batch = build(null, departmentId, code, name, programme, semester, studentStrength, active);
        try {
            return transactionManager.executeInTransaction(c -> {
                validateDepartment(c, departmentId, active);
                return batchDao.insert(c, batch);
            });
        } catch (DataIntegrityException ex) {
            throw duplicate(ex, "A batch with this code already exists in the selected department.");
        }
    }

    public void update(
            long id,
            long departmentId,
            String code,
            String name,
            String programme,
            int semester,
            int studentStrength,
            boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        try {
            transactionManager.executeInTransaction(c -> {
                Batch existing = batchDao.findById(c, id)
                        .orElseThrow(() -> new ValidationException("Batch was not found."));
                if (existing.isActive() && !active) {
                    assertSafeDeactivation(c, id);
                }
                validateDepartment(c, departmentId, active);
                Batch updated = build(id, departmentId, code, name, programme, semester, studentStrength, active);
                if (batchDao.update(c, updated) != 1) {
                    throw new ValidationException("Batch could not be updated.");
                }
                return null;
            });
        } catch (DataIntegrityException ex) {
            throw duplicate(ex, "A batch with this code already exists in the selected department.");
        }
    }

    public void setActive(long id, boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        transactionManager.executeInTransaction(c -> {
            Batch existing = batchDao.findById(c, id)
                    .orElseThrow(() -> new ValidationException("Batch was not found."));
            if (existing.isActive() && !active) {
                assertSafeDeactivation(c, id);
            }
            if (active) {
                validateDepartment(c, existing.getDepartmentId(), true);
            }
            existing.setActive(active);
            if (batchDao.update(c, existing) != 1) {
                throw new ValidationException("Batch could not be updated.");
            }
            return null;
        });
    }

    public List<ReadinessIssue> roomCapacityWarnings(int studentStrength) {
        return transactionManager.executeInTransaction(c -> {
            List<ReadinessIssue> issues = new ArrayList<>();
            List<Room> classrooms = roomDao.findActiveWithMinCapacity(c, RoomType.CLASSROOM, studentStrength);
            List<Room> labs = roomDao.findActiveWithMinCapacity(c, RoomType.LABORATORY, studentStrength);
            if (classrooms.isEmpty() && labs.isEmpty()) {
                issues.add(new ReadinessIssue(
                        ReadinessIssue.Severity.WARNING,
                        "ROOM_CAPACITY",
                        "No active room currently has capacity for " + studentStrength
                                + " students. Scheduling readiness is incomplete."));
            }
            return issues;
        });
    }

    private Batch build(
            Long id,
            long departmentId,
            String code,
            String name,
            String programme,
            int semester,
            int studentStrength,
            boolean active) {
        AcademicConstraints.requireRange(semester, 1, 10, "Semester");
        AcademicConstraints.requirePositive(studentStrength, "Student strength");
        Batch batch = new Batch();
        batch.setId(id);
        batch.setDepartmentId(departmentId);
        batch.setCode(AcademicConstraints.normalizeCode(code, "Batch code"));
        batch.setName(AcademicConstraints.requireText(name, "Batch name", AcademicConstraints.NAME_MAX));
        batch.setProgramme(AcademicConstraints.requireText(programme, "Programme", AcademicConstraints.PROGRAMME_MAX));
        batch.setSemester(semester);
        batch.setStudentStrength(studentStrength);
        batch.setActive(active);
        return batch;
    }

    private void validateDepartment(java.sql.Connection c, long departmentId, boolean requireActive)
            throws java.sql.SQLException {
        Department department = departmentDao.findById(c, departmentId)
                .orElseThrow(() -> new ValidationException("Department was not found."));
        if (requireActive && !department.isActive()) {
            throw new ValidationException("Active batches require an active department.");
        }
    }

    private void assertSafeDeactivation(java.sql.Connection c, long batchId) throws java.sql.SQLException {
        int requirements = dependencyDao.countActiveRequirementsForBatch(c, batchId);
        if (requirements > 0) {
            throw new DependencyException(
                    "Cannot deactivate batch while " + requirements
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
