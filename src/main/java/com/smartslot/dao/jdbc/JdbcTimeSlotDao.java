package com.smartslot.dao.jdbc;

import com.smartslot.dao.TimeSlotDao;
import com.smartslot.dao.support.JdbcSupport;
import com.smartslot.model.TimeSlot;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.util.List;
import java.util.Optional;

public final class JdbcTimeSlotDao implements TimeSlotDao {

    private static final String COLS =
            "id, weekday, period_number, start_time, end_time, is_teaching_slot, active, created_at, updated_at";

    @Override
    public Optional<TimeSlot> findById(Connection c, long id) {
        return JdbcSupport.queryOptional(
                c,
                "SELECT " + COLS + " FROM time_slots WHERE id=?",
                ps -> ps.setLong(1, id),
                JdbcTimeSlotDao::map);
    }

    @Override
    public List<TimeSlot> findAllOrdered(Connection c) {
        return JdbcSupport.queryList(
                c,
                "SELECT " + COLS + " FROM time_slots ORDER BY weekday, period_number",
                null,
                JdbcTimeSlotDao::map);
    }

    @Override
    public List<TimeSlot> findByWeekday(Connection c, int weekday) {
        return JdbcSupport.queryList(
                c,
                "SELECT " + COLS + " FROM time_slots WHERE weekday=? ORDER BY period_number",
                ps -> ps.setInt(1, weekday),
                JdbcTimeSlotDao::map);
    }

    @Override
    public List<TimeSlot> findActiveTeachingSlots(Connection c) {
        return JdbcSupport.queryList(
                c,
                "SELECT " + COLS
                        + " FROM time_slots WHERE active=1 AND is_teaching_slot=1 ORDER BY weekday, period_number",
                null,
                JdbcTimeSlotDao::map);
    }

    @Override
    public long insert(Connection c, TimeSlot slot) {
        return JdbcSupport.insertAndReturnKey(
                c,
                "INSERT INTO time_slots (weekday, period_number, start_time, end_time, is_teaching_slot, active)"
                        + " VALUES (?,?,?,?,?,?)",
                ps -> {
                    ps.setInt(1, slot.getWeekday());
                    ps.setInt(2, slot.getPeriodNumber());
                    ps.setTime(3, Time.valueOf(slot.getStartTime()));
                    ps.setTime(4, Time.valueOf(slot.getEndTime()));
                    ps.setInt(5, slot.isTeachingSlot() ? 1 : 0);
                    ps.setInt(6, slot.isActive() ? 1 : 0);
                });
    }

    @Override
    public int update(Connection c, TimeSlot slot) {
        return JdbcSupport.update(
                c,
                "UPDATE time_slots SET weekday=?, period_number=?, start_time=?, end_time=?,"
                        + " is_teaching_slot=?, active=? WHERE id=?",
                ps -> {
                    ps.setInt(1, slot.getWeekday());
                    ps.setInt(2, slot.getPeriodNumber());
                    ps.setTime(3, Time.valueOf(slot.getStartTime()));
                    ps.setTime(4, Time.valueOf(slot.getEndTime()));
                    ps.setInt(5, slot.isTeachingSlot() ? 1 : 0);
                    ps.setInt(6, slot.isActive() ? 1 : 0);
                    ps.setLong(7, slot.getId());
                });
    }

    private static TimeSlot map(ResultSet rs) throws SQLException {
        TimeSlot t = new TimeSlot();
        t.setId(rs.getLong("id"));
        t.setWeekday(rs.getInt("weekday"));
        t.setPeriodNumber(rs.getInt("period_number"));
        t.setStartTime(JdbcSupport.getLocalTime(rs, "start_time"));
        t.setEndTime(JdbcSupport.getLocalTime(rs, "end_time"));
        t.setTeachingSlot(JdbcSupport.getBooleanFlag(rs, "is_teaching_slot"));
        t.setActive(JdbcSupport.getBooleanFlag(rs, "active"));
        t.setCreatedAt(JdbcSupport.getLocalDateTime(rs, "created_at"));
        t.setUpdatedAt(JdbcSupport.getLocalDateTime(rs, "updated_at"));
        return t;
    }
}
