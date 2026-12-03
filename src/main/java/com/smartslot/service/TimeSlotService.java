package com.smartslot.service;

import com.smartslot.dao.jdbc.JdbcDependencyDao;
import com.smartslot.dao.jdbc.JdbcTimeSlotDao;
import com.smartslot.db.MysqlAdvisoryLocks;
import com.smartslot.db.TransactionManager;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.exception.DependencyException;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.TimeSlot;
import com.smartslot.service.support.AcademicConstraints;
import com.smartslot.service.support.SessionGuard;
import com.smartslot.service.support.TimeSlotOverlap;
import com.smartslot.session.SessionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class TimeSlotService {

    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;
    private final JdbcTimeSlotDao timeSlotDao;
    private final JdbcDependencyDao dependencyDao;

    public TimeSlotService(
            TransactionManager transactionManager,
            SessionManager sessionManager,
            JdbcTimeSlotDao timeSlotDao,
            JdbcDependencyDao dependencyDao) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.sessionManager = Objects.requireNonNull(sessionManager);
        this.timeSlotDao = Objects.requireNonNull(timeSlotDao);
        this.dependencyDao = Objects.requireNonNull(dependencyDao);
    }

    public List<TimeSlot> listAllOrdered() {
        return transactionManager.executeInTransaction(timeSlotDao::findAllOrdered);
    }

    public List<TimeSlot> listActiveTeaching() {
        return transactionManager.executeInTransaction(timeSlotDao::findActiveTeachingSlots);
    }

    public long create(
            int weekday,
            int periodNumber,
            LocalTime start,
            LocalTime end,
            boolean teachingSlot,
            boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        TimeSlot slot = build(null, weekday, periodNumber, start, end, teachingSlot, active);
        try {
            return transactionManager.executeInTransaction(c -> {
                MysqlAdvisoryLocks.acquireForTransaction(c, MysqlAdvisoryLocks.timeSlotWeekday(weekday));
                lockWeekdayRows(c, weekday);
                assertNoOverlap(c, slot);
                return timeSlotDao.insert(c, slot);
            });
        } catch (DataIntegrityException ex) {
            throw duplicate(ex, "A time slot with this weekday and period number already exists.");
        }
    }

    public void update(
            long id,
            int weekday,
            int periodNumber,
            LocalTime start,
            LocalTime end,
            boolean teachingSlot,
            boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        try {
            transactionManager.executeInTransaction(c -> {
                TimeSlot existing = timeSlotDao.findById(c, id)
                        .orElseThrow(() -> new ValidationException("Time slot was not found."));
                if (existing.isActive() && !active) {
                    assertSafeDeactivation(c, id);
                }
                TimeSlot updated = build(id, weekday, periodNumber, start, end, teachingSlot, active);
                int firstDay = Math.min(weekday, existing.getWeekday());
                int secondDay = Math.max(weekday, existing.getWeekday());
                MysqlAdvisoryLocks.acquireForTransaction(c, MysqlAdvisoryLocks.timeSlotWeekday(firstDay));
                if (secondDay != firstDay) {
                    MysqlAdvisoryLocks.acquireForTransaction(c, MysqlAdvisoryLocks.timeSlotWeekday(secondDay));
                }
                lockWeekdayRows(c, weekday);
                if (existing.getWeekday() != weekday) {
                    lockWeekdayRows(c, existing.getWeekday());
                }
                assertNoOverlap(c, updated);
                if (timeSlotDao.update(c, updated) != 1) {
                    throw new ValidationException("Time slot could not be updated.");
                }
                return null;
            });
        } catch (DataIntegrityException ex) {
            throw duplicate(ex, "A time slot with this weekday and period number already exists.");
        }
    }

    public void setActive(long id, boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        transactionManager.executeInTransaction(c -> {
            TimeSlot existing = timeSlotDao.findById(c, id)
                    .orElseThrow(() -> new ValidationException("Time slot was not found."));
            if (existing.isActive() && !active) {
                assertSafeDeactivation(c, id);
            }
            existing.setActive(active);
            MysqlAdvisoryLocks.acquireForTransaction(c, MysqlAdvisoryLocks.timeSlotWeekday(existing.getWeekday()));
            lockWeekdayRows(c, existing.getWeekday());
            assertNoOverlap(c, existing);
            if (timeSlotDao.update(c, existing) != 1) {
                throw new ValidationException("Time slot could not be updated.");
            }
            return null;
        });
    }

    private TimeSlot build(
            Long id,
            int weekday,
            int periodNumber,
            LocalTime start,
            LocalTime end,
            boolean teachingSlot,
            boolean active) {
        AcademicConstraints.requireRange(weekday, 1, 5, "Weekday");
        AcademicConstraints.requireRange(periodNumber, 1, 12, "Period number");
        if (start == null || end == null) {
            throw new ValidationException("Start and end times are required.");
        }
        if (!start.isBefore(end)) {
            throw new ValidationException("Start time must be strictly before end time.");
        }
        TimeSlot slot = new TimeSlot();
        slot.setId(id);
        slot.setWeekday(weekday);
        slot.setPeriodNumber(periodNumber);
        slot.setStartTime(start);
        slot.setEndTime(end);
        slot.setTeachingSlot(teachingSlot);
        slot.setActive(active);
        return slot;
    }

    private void lockWeekdayRows(Connection c, int weekday) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id FROM time_slots WHERE weekday=? FOR UPDATE")) {
            ps.setInt(1, weekday);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    // lock existing rows; concurrent inserts also take the weekday advisory lock
                }
            }
        }
    }

    private void assertNoOverlap(Connection c, TimeSlot candidate) {
        List<TimeSlot> weekdaySlots = timeSlotDao.findByWeekday(c, candidate.getWeekday());
        if (candidate.isActive() && TimeSlotOverlap.overlapsActiveSameWeekday(candidate, weekdaySlots)) {
            throw new ValidationException(
                    "Active time slots on the same weekday must not overlap ([start, end) intervals).");
        }
    }

    private void assertSafeDeactivation(Connection c, long slotId) throws SQLException {
        int entries = dependencyDao.countTimetableEntriesForSlot(c, slotId);
        int availability = dependencyDao.countAvailabilityForSlot(c, slotId);
        if (entries > 0) {
            throw new DependencyException(
                    "Cannot deactivate time slot while " + entries + " timetable entr(y/ies) reference it.",
                    "timetable-entries");
        }
        if (availability > 0) {
            throw new DependencyException(
                    "Cannot deactivate time slot while " + availability
                            + " faculty availability row(s) reference it.",
                    "faculty-availability");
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
