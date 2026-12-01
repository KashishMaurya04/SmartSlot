package com.smartslot.dao.jdbc;

import com.smartslot.dto.DashboardSnapshot;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Aggregate read queries for the administrator dashboard. */
public final class JdbcDashboardRepository {

    public int count(Connection connection, String sql) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    public int countActiveFaculty(Connection c) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM faculty WHERE active=1");
    }

    public int countActiveSubjects(Connection c) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM subjects WHERE active=1");
    }

    public int countActiveBatches(Connection c) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM batches WHERE active=1");
    }

    public int countActiveRooms(Connection c) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM rooms WHERE active=1");
    }

    public int countDepartments(Connection c) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM departments WHERE active=1");
    }

    public int countTeachingSlots(Connection c) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM time_slots WHERE is_teaching_slot=1 AND active=1");
    }

    public int countFacultyQualifications(Connection c) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM faculty_subjects");
    }

    public int countFacultyAvailability(Connection c) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM faculty_availability");
    }

    public int countTimetables(Connection c) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM timetables");
    }

    public int countActiveTimetables(Connection c) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM timetables WHERE status='ACTIVE'");
    }

    public int countLeavesByStatus(Connection c, String status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM faculty_leaves WHERE status=?");
             ) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public int countActiveTeachingRequirements(Connection c, long termId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM teaching_requirements WHERE academic_term_id=? AND active=1")) {
            ps.setLong(1, termId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public List<DashboardSnapshot.BatchDemand> weeklyDemandByBatch(Connection c, long termId)
            throws SQLException {
        String sql = """
                SELECT b.code AS batch_code,
                       COALESCE(SUM(tr.sessions_per_week * tr.periods_per_session), 0) AS weekly_periods
                FROM batches b
                LEFT JOIN teaching_requirements tr
                  ON tr.batch_id = b.id
                 AND tr.academic_term_id = ?
                 AND tr.active = 1
                WHERE b.active = 1
                GROUP BY b.id, b.code
                ORDER BY b.code
                """;
        List<DashboardSnapshot.BatchDemand> rows = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, termId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new DashboardSnapshot.BatchDemand(
                            rs.getString("batch_code"),
                            rs.getInt("weekly_periods")));
                }
            }
        }
        return rows;
    }
}
