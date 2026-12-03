package com.smartslot.dao.jdbc;

import com.smartslot.service.support.DependencyQueries;

import java.sql.Connection;
import java.sql.SQLException;

/** Thin JDBC facade over {@link DependencyQueries} for services. */
public final class JdbcDependencyDao {

    public int countActiveFacultyInDepartment(Connection c, long departmentId) throws SQLException {
        return DependencyQueries.countActiveFacultyInDepartment(c, departmentId);
    }

    public int countActiveSubjectsInDepartment(Connection c, long departmentId) throws SQLException {
        return DependencyQueries.countActiveSubjectsInDepartment(c, departmentId);
    }

    public int countActiveBatchesInDepartment(Connection c, long departmentId) throws SQLException {
        return DependencyQueries.countActiveBatchesInDepartment(c, departmentId);
    }

    public int countActiveRequirementsForFaculty(Connection c, long facultyId) throws SQLException {
        return DependencyQueries.countActiveRequirementsForFaculty(c, facultyId);
    }

    public int countActiveRequirementsForSubject(Connection c, long subjectId) throws SQLException {
        return DependencyQueries.countActiveRequirementsForSubject(c, subjectId);
    }

    public int countActiveRequirementsForBatch(Connection c, long batchId) throws SQLException {
        return DependencyQueries.countActiveRequirementsForBatch(c, batchId);
    }

    public int countTimetableEntriesForRoom(Connection c, long roomId) throws SQLException {
        return DependencyQueries.countTimetableEntriesForRoom(c, roomId);
    }

    public int countTimetableEntriesForSlot(Connection c, long timeSlotId) throws SQLException {
        return DependencyQueries.countTimetableEntriesForSlot(c, timeSlotId);
    }

    public int countAvailabilityForSlot(Connection c, long timeSlotId) throws SQLException {
        return DependencyQueries.countAvailabilityForSlot(c, timeSlotId);
    }

    public int countActiveRequirementsAssignedToQualification(
            Connection c, long facultyId, long subjectId) throws SQLException {
        return DependencyQueries.countActiveRequirementsAssignedToQualification(c, facultyId, subjectId);
    }

    public int countTimetableEntriesForRequirement(Connection c, long requirementId) throws SQLException {
        return DependencyQueries.countTimetableEntriesForRequirement(c, requirementId);
    }

    public int countActiveTermsWithStatus(Connection c, String status) throws SQLException {
        return DependencyQueries.countActiveTermsWithStatus(c, status);
    }
}
