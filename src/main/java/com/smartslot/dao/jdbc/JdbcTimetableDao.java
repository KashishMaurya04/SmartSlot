package com.smartslot.dao.jdbc;

import com.smartslot.dao.TimetableDao;
import com.smartslot.dao.support.JdbcSupport;
import com.smartslot.dao.support.TimetableParentConsistency;
import com.smartslot.model.Timetable;
import com.smartslot.model.enums.TimetableStatus;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public final class JdbcTimetableDao implements TimetableDao {

    private static final String COLS =
            "id, academic_term_id, name, version_number, parent_timetable_id, status, quality_score, "
                    + "created_by_user_id, created_at, updated_at, active_term_key";

    @Override
    public Optional<Timetable> findById(Connection c, long id) {
        return JdbcSupport.queryOptional(
                c, "SELECT " + COLS + " FROM timetables WHERE id=?", ps -> ps.setLong(1, id), JdbcTimetableDao::map);
    }

    @Override
    public List<Timetable> findByTermId(Connection c, long academicTermId) {
        return JdbcSupport.queryList(
                c,
                "SELECT " + COLS + " FROM timetables WHERE academic_term_id=? ORDER BY version_number",
                ps -> ps.setLong(1, academicTermId),
                JdbcTimetableDao::map);
    }

    @Override
    public Optional<Timetable> findActiveByTermId(Connection c, long academicTermId) {
        return JdbcSupport.queryOptional(
                c,
                "SELECT " + COLS + " FROM timetables WHERE academic_term_id=? AND status='ACTIVE'",
                ps -> ps.setLong(1, academicTermId),
                JdbcTimetableDao::map);
    }

    @Override
    public long insert(Connection c, Timetable t) {
        TimetableParentConsistency.validateForWrite(c, t);
        return JdbcSupport.insertAndReturnKey(
                c,
                "INSERT INTO timetables (academic_term_id, name, version_number, parent_timetable_id, status, "
                        + "quality_score, created_by_user_id) VALUES (?,?,?,?,?,?,?)",
                ps -> {
                    ps.setLong(1, t.getAcademicTermId());
                    ps.setString(2, t.getName());
                    ps.setInt(3, t.getVersionNumber());
                    JdbcSupport.setNullableLong(ps, 4, t.getParentTimetableId());
                    ps.setString(5, t.getStatus().name());
                    if (t.getQualityScore() == null) {
                        ps.setNull(6, java.sql.Types.DECIMAL);
                    } else {
                        ps.setBigDecimal(6, t.getQualityScore());
                    }
                    JdbcSupport.setNullableLong(ps, 7, t.getCreatedByUserId());
                });
    }

    @Override
    public int update(Connection c, Timetable t) {
        TimetableParentConsistency.validateForWrite(c, t);
        return JdbcSupport.update(
                c,
                "UPDATE timetables SET academic_term_id=?, name=?, version_number=?, parent_timetable_id=?, "
                        + "status=?, quality_score=?, created_by_user_id=? WHERE id=?",
                ps -> {
                    ps.setLong(1, t.getAcademicTermId());
                    ps.setString(2, t.getName());
                    ps.setInt(3, t.getVersionNumber());
                    JdbcSupport.setNullableLong(ps, 4, t.getParentTimetableId());
                    ps.setString(5, t.getStatus().name());
                    if (t.getQualityScore() == null) {
                        ps.setNull(6, java.sql.Types.DECIMAL);
                    } else {
                        ps.setBigDecimal(6, t.getQualityScore());
                    }
                    JdbcSupport.setNullableLong(ps, 7, t.getCreatedByUserId());
                    ps.setLong(8, t.getId());
                });
    }

    private static Timetable map(ResultSet rs) throws SQLException {
        Timetable t = new Timetable();
        t.setId(rs.getLong("id"));
        t.setAcademicTermId(rs.getLong("academic_term_id"));
        t.setName(rs.getString("name"));
        t.setVersionNumber(rs.getInt("version_number"));
        t.setParentTimetableId(JdbcSupport.getNullableLong(rs, "parent_timetable_id"));
        t.setStatus(TimetableStatus.fromDatabase(rs.getString("status")));
        t.setQualityScore(rs.getBigDecimal("quality_score"));
        t.setCreatedByUserId(JdbcSupport.getNullableLong(rs, "created_by_user_id"));
        t.setCreatedAt(JdbcSupport.getLocalDateTime(rs, "created_at"));
        t.setUpdatedAt(JdbcSupport.getLocalDateTime(rs, "updated_at"));
        t.setActiveTermKey(JdbcSupport.getNullableLong(rs, "active_term_key"));
        return t;
    }
}
