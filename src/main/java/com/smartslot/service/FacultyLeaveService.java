package com.smartslot.service;

import com.smartslot.dao.FacultyDao;
import com.smartslot.dao.FacultyLeaveDao;
import com.smartslot.dao.TimeSlotDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyLeave;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.enums.LeaveStatus;
import com.smartslot.model.enums.LeaveType;
import com.smartslot.service.support.SessionGuard;
import com.smartslot.session.SessionManager;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Faculty leave CRUD and explicit status transitions (Package 6B). */
public final class FacultyLeaveService {

    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;
    private final FacultyLeaveDao leaveDao;
    private final FacultyDao facultyDao;
    private final TimeSlotDao timeSlotDao;

    public FacultyLeaveService(
            TransactionManager transactionManager,
            SessionManager sessionManager,
            FacultyLeaveDao leaveDao,
            FacultyDao facultyDao,
            TimeSlotDao timeSlotDao) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.sessionManager = Objects.requireNonNull(sessionManager);
        this.leaveDao = Objects.requireNonNull(leaveDao);
        this.facultyDao = Objects.requireNonNull(facultyDao);
        this.timeSlotDao = Objects.requireNonNull(timeSlotDao);
    }

    public List<FacultyLeave> listAll() {
        SessionGuard.requireAdministrator(sessionManager);
        return transactionManager.executeInTransaction(
                (com.smartslot.db.TransactionCallback<java.util.List<FacultyLeave>>) leaveDao::findAll);
    }

    public List<FacultyLeave> listByFaculty(long facultyId) {
        SessionGuard.requireAdministrator(sessionManager);
        return transactionManager.executeInTransaction(
                (com.smartslot.db.TransactionCallback<java.util.List<FacultyLeave>>)
                        c -> leaveDao.findByFacultyId(c, facultyId));
    }

    public Optional<FacultyLeave> findById(long id) {
        SessionGuard.requireAdministrator(sessionManager);
        return transactionManager.executeInTransaction(
                (com.smartslot.db.TransactionCallback<java.util.Optional<FacultyLeave>>)
                        c -> leaveDao.findById(c, id));
    }

    public long create(FacultyLeave leave) {
        SessionGuard.requireAdministrator(sessionManager);
        Objects.requireNonNull(leave, "leave");
        leave.setStatus(LeaveStatus.PENDING);
        validateShape(leave);
        return transactionManager.executeInTransaction(c -> {
            validateFaculty(c, leave.getFacultyId());
            validateSlots(c, leave);
            validateApprovedOverlap(c, leave, null);
            return leaveDao.insert(c, leave);
        });
    }

    public void updatePending(FacultyLeave leave) {
        SessionGuard.requireAdministrator(sessionManager);
        Objects.requireNonNull(leave, "leave");
        if (leave.getId() == null) {
            throw new ValidationException("Leave id is required.");
        }
        transactionManager.executeInTransaction(c -> {
            FacultyLeave existing = leaveDao.findById(c, leave.getId())
                    .orElseThrow(() -> new ValidationException("Leave not found."));
            if (existing.getStatus() != LeaveStatus.PENDING) {
                throw new ValidationException("Only PENDING leaves can be edited.");
            }
            leave.setStatus(LeaveStatus.PENDING);
            validateShape(leave);
            validateFaculty(c, leave.getFacultyId());
            validateSlots(c, leave);
            validateApprovedOverlap(c, leave, leave.getId());
            leaveDao.update(c, leave);
            return null;
        });
    }

    public void approve(long leaveId) {
        transition(leaveId, LeaveStatus.PENDING, LeaveStatus.APPROVED);
    }

    public void reject(long leaveId) {
        transition(leaveId, LeaveStatus.PENDING, LeaveStatus.REJECTED);
    }

    public void cancel(long leaveId) {
        SessionGuard.requireAdministrator(sessionManager);
        transactionManager.executeInTransaction(c -> {
            FacultyLeave existing = leaveDao.findById(c, leaveId)
                    .orElseThrow(() -> new ValidationException("Leave not found."));
            if (existing.getStatus() != LeaveStatus.PENDING && existing.getStatus() != LeaveStatus.APPROVED) {
                throw new ValidationException("Only PENDING or APPROVED leaves can be cancelled.");
            }
            existing.setStatus(LeaveStatus.CANCELLED);
            leaveDao.update(c, existing);
            return null;
        });
    }

    private void transition(long leaveId, LeaveStatus from, LeaveStatus to) {
        SessionGuard.requireAdministrator(sessionManager);
        transactionManager.executeInTransaction(c -> {
            FacultyLeave existing = leaveDao.findById(c, leaveId)
                    .orElseThrow(() -> new ValidationException("Leave not found."));
            if (existing.getStatus() != from) {
                throw new ValidationException("Leave must be " + from + " to become " + to + ".");
            }
            if (to == LeaveStatus.APPROVED) {
                validateApprovedOverlap(c, existing, existing.getId());
            }
            existing.setStatus(to);
            leaveDao.update(c, existing);
            return null;
        });
    }

    private void validateShape(FacultyLeave leave) {
        if (leave.getFacultyId() == null) {
            throw new ValidationException("Faculty is required.");
        }
        if (leave.getStartDate() == null || leave.getEndDate() == null) {
            throw new ValidationException("Start and end dates are required.");
        }
        if (leave.getStartDate().isAfter(leave.getEndDate())) {
            throw new ValidationException("Start date must be on or before end date.");
        }
        if (leave.getLeaveType() == null) {
            throw new ValidationException("Leave type is required.");
        }
        if (leave.getLeaveType() == LeaveType.FULL_DAY) {
            if (leave.getStartTimeSlotId() != null || leave.getEndTimeSlotId() != null) {
                throw new ValidationException("FULL_DAY leave must not specify slots.");
            }
        } else if (leave.getLeaveType() == LeaveType.PARTIAL_DAY) {
            if (!leave.getStartDate().equals(leave.getEndDate())) {
                throw new ValidationException("PARTIAL_DAY leave must be a single calendar day.");
            }
            if (leave.getStartTimeSlotId() == null || leave.getEndTimeSlotId() == null) {
                throw new ValidationException("PARTIAL_DAY leave requires start and end slots.");
            }
        }
    }

    private void validateFaculty(java.sql.Connection c, long facultyId) {
        Faculty faculty = facultyDao.findById(c, facultyId)
                .orElseThrow(() -> new ValidationException("Faculty not found."));
        if (!faculty.isActive()) {
            throw new ValidationException("Faculty must be active.");
        }
    }

    private void validateSlots(java.sql.Connection c, FacultyLeave leave) {
        if (leave.getLeaveType() != LeaveType.PARTIAL_DAY) {
            return;
        }
        TimeSlot start = timeSlotDao.findById(c, leave.getStartTimeSlotId())
                .orElseThrow(() -> new ValidationException("Start time slot not found."));
        TimeSlot end = timeSlotDao.findById(c, leave.getEndTimeSlotId())
                .orElseThrow(() -> new ValidationException("End time slot not found."));
        if (!start.isActive() || !end.isActive() || !start.isTeachingSlot() || !end.isTeachingSlot()) {
            throw new ValidationException("Partial-day slots must be active teaching slots.");
        }
        if (start.getWeekday() != end.getWeekday()) {
            throw new ValidationException("Partial-day slots must share the same weekday.");
        }
        if (start.getPeriodNumber() > end.getPeriodNumber()) {
            throw new ValidationException("Start slot period must be <= end slot period.");
        }
        int iso = leave.getStartDate().getDayOfWeek().getValue();
        if (start.getWeekday() != iso) {
            throw new ValidationException("Partial-day leave date weekday must match slot weekday.");
        }
    }

    private void validateApprovedOverlap(java.sql.Connection c, FacultyLeave leave, Long excludeId) {
        List<FacultyLeave> overlaps = leaveDao.findApprovedOverlapping(
                c, leave.getFacultyId(), leave.getStartDate(), leave.getEndDate());
        for (FacultyLeave other : overlaps) {
            if (excludeId != null && excludeId.equals(other.getId())) {
                continue;
            }
            throw new ValidationException("Overlaps an existing APPROVED leave (id=" + other.getId() + ").");
        }
    }
}
