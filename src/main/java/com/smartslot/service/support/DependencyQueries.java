package com.smartslot.service.support;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Read-only dependency counts used before safe deactivation. */
public final class DependencyQueries {

    private DependencyQueries() {
    }

    public static int countActiveFacultyInDepartment(Connection c, long departmentId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM faculty WHERE department_id=? AND active=1", departmentId);
    }

    public static int countActiveSubjectsInDepartment(Connection c, long departmentId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM subjects WHERE department_id=? AND active=1", departmentId);
    }

    public static int countActiveBatchesInDepartment(Connection c, long departmentId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM batches WHERE department_id=? AND active=1", departmentId);
    }

    public static int countActiveRequirementsForFaculty(Connection c, long facultyId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM teaching_requirements WHERE assigned_faculty_id=? AND active=1", facultyId);
    }

    public static int countActiveRequirementsForSubject(Connection c, long subjectId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM teaching_requirements WHERE subject_id=? AND active=1", subjectId);
    }

    public static int countActiveRequirementsForBatch(Connection c, long batchId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM teaching_requirements WHERE batch_id=? AND active=1", batchId);
    }

    public static int countTimetableEntriesForRoom(Connection c, long roomId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM timetable_entries WHERE room_id=?", roomId);
    }

    public static int countTimetableEntriesForSlot(Connection c, long timeSlotId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM timetable_entries WHERE time_slot_id=?", timeSlotId);
    }

    public static int countAvailabilityForSlot(Connection c, long timeSlotId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM faculty_availability WHERE time_slot_id=?", timeSlotId);
    }

    public static int countActiveRequirementsAssignedToQualification(
            Connection c, long facultyId, long subjectId) throws SQLException {
        return count(c,
                "SELECT COUNT(*) FROM teaching_requirements WHERE assigned_faculty_id=? AND subject_id=? AND active=1",
                facultyId, subjectId);
    }

    public static int countTimetableEntriesForRequirement(Connection c, long requirementId) throws SQLException {
        return count(c, "SELECT COUNT(*) FROM timetable_entries WHERE teaching_requirement_id=?", requirementId);
    }

    public static int countActiveTermsWithStatus(Connection c, String status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM academic_terms WHERE status=?")) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static int count(Connection c, String sql, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static int count(Connection c, String sql, long a, long b) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, a);
            ps.setLong(2, b);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}
