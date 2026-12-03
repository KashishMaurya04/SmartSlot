package com.smartslot.service;

import com.smartslot.dao.jdbc.JdbcDependencyDao;
import com.smartslot.dao.jdbc.JdbcRoomDao;
import com.smartslot.db.TransactionManager;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.exception.DependencyException;
import com.smartslot.exception.ValidationException;
import com.smartslot.model.Room;
import com.smartslot.model.enums.RoomType;
import com.smartslot.service.support.AcademicConstraints;
import com.smartslot.service.support.SessionGuard;
import com.smartslot.session.SessionManager;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class RoomService {

    private final TransactionManager transactionManager;
    private final SessionManager sessionManager;
    private final JdbcRoomDao roomDao;
    private final JdbcDependencyDao dependencyDao;

    public RoomService(
            TransactionManager transactionManager,
            SessionManager sessionManager,
            JdbcRoomDao roomDao,
            JdbcDependencyDao dependencyDao) {
        this.transactionManager = Objects.requireNonNull(transactionManager);
        this.sessionManager = Objects.requireNonNull(sessionManager);
        this.roomDao = Objects.requireNonNull(roomDao);
        this.dependencyDao = Objects.requireNonNull(dependencyDao);
    }

    public List<Room> listAll() {
        return transactionManager.executeInTransaction(roomDao::findAll);
    }

    public long create(String code, String name, RoomType roomType, int capacity, boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        Room room = build(null, code, name, roomType, capacity, active);
        try {
            return transactionManager.executeInTransaction(
                    (com.smartslot.db.TransactionCallback<Long>) c -> roomDao.insert(c, room));
        } catch (DataIntegrityException ex) {
            throw duplicate(ex, "A room with this code already exists.");
        }
    }

    public void update(long id, String code, String name, RoomType roomType, int capacity, boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        try {
            transactionManager.executeInTransaction(c -> {
                Room existing = roomDao.findById(c, id)
                        .orElseThrow(() -> new ValidationException("Room was not found."));
                if (existing.isActive() && !active) {
                    assertSafeDeactivation(c, id);
                }
                Room updated = build(id, code, name, roomType, capacity, active);
                if (roomDao.update(c, updated) != 1) {
                    throw new ValidationException("Room could not be updated.");
                }
                return null;
            });
        } catch (DataIntegrityException ex) {
            throw duplicate(ex, "A room with this code already exists.");
        }
    }

    public void setActive(long id, boolean active) {
        SessionGuard.requireAdministrator(sessionManager);
        transactionManager.executeInTransaction(c -> {
            Room existing = roomDao.findById(c, id)
                    .orElseThrow(() -> new ValidationException("Room was not found."));
            if (existing.isActive() && !active) {
                assertSafeDeactivation(c, id);
            }
            existing.setActive(active);
            if (roomDao.update(c, existing) != 1) {
                throw new ValidationException("Room could not be updated.");
            }
            return null;
        });
    }

    private Room build(Long id, String code, String name, RoomType roomType, int capacity, boolean active) {
        if (roomType == null) {
            throw new ValidationException("Room type is required.");
        }
        AcademicConstraints.requirePositive(capacity, "Capacity");
        Room room = new Room();
        room.setId(id);
        room.setCode(AcademicConstraints.normalizeCode(code, "Room code"));
        room.setName(AcademicConstraints.requireText(name, "Room name", AcademicConstraints.NAME_MAX));
        room.setRoomType(roomType);
        room.setCapacity(capacity);
        room.setActive(active);
        return room;
    }

    private void assertSafeDeactivation(java.sql.Connection c, long roomId) throws java.sql.SQLException {
        int entries = dependencyDao.countTimetableEntriesForRoom(c, roomId);
        if (entries > 0) {
            throw new DependencyException(
                    "Cannot deactivate room while " + entries + " timetable entr(y/ies) reference it.",
                    "timetable-entries");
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
