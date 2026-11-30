package com.smartslot.dao.support;

import com.smartslot.exception.DataIntegrityException;
import com.smartslot.model.Timetable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Application-side same-term parent safeguards for timetable versioning.
 * <p>
 * Complements the composite DB foreign key
 * {@code (academic_term_id, parent_timetable_id) → (academic_term_id, id)}.
 * Does <strong>not</strong> protect arbitrary direct SQL that bypasses DAOs.
 * <p>
 * Parent rows are locked with {@code FOR UPDATE} on the caller's transaction connection
 * so concurrent deletes/moves are visible before insert/update proceeds.
 * Callers must use the same connection with {@code autoCommit=false}; under auto-commit
 * the lock does not span validation and the subsequent write.
 * <p>
 * Limitations: ancestry-cycle detection beyond direct self-parent is not implemented here
 * (planned for TimetableService). This is an MCA demonstration mitigation, not a substitute
 * for reliable database composite FK enforcement.
 */
public final class TimetableParentConsistency {

    private TimetableParentConsistency() {
    }

    public static void validateForWrite(Connection connection, Timetable timetable) {
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(timetable, "timetable");
        validateParentReference(
                connection,
                timetable.getId(),
                timetable.getAcademicTermId(),
                timetable.getParentTimetableId());
    }

    /**
     * @param childId               existing child id for updates; {@code null} on insert
     * @param childAcademicTermId   required child term
     * @param parentTimetableId     optional parent; {@code null} means root version
     */
    public static void validateParentReference(
            Connection connection,
            Long childId,
            Long childAcademicTermId,
            Long parentTimetableId) {
        Objects.requireNonNull(connection, "connection");
        if (childAcademicTermId == null) {
            throw new DataIntegrityException("academic_term_id is required for timetable writes.", null, "23000");
        }
        if (parentTimetableId == null) {
            return;
        }
        if (childId != null && childId.equals(parentTimetableId)) {
            throw new DataIntegrityException(
                    "Timetable parent_timetable_id cannot reference itself.", null, "23000");
        }
        try {
            Long parentTermId = lockAndReadParentTermId(connection, parentTimetableId);
            if (parentTermId == null) {
                throw new DataIntegrityException(
                        "Timetable parent_timetable_id does not exist: " + parentTimetableId, null, "23000");
            }
            if (!parentTermId.equals(childAcademicTermId)) {
                throw new DataIntegrityException(
                        "Timetable parent_timetable_id must belong to the same academic_term_id "
                                + "(fk_timetables_parent_same_term application safeguard).",
                        null,
                        "23000");
            }
        } catch (DataIntegrityException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new DataIntegrityException(
                    "Unable to validate timetable parent_timetable_id consistency.", ex, ex.getSQLState());
        }
    }

    private static Long lockAndReadParentTermId(Connection connection, long parentId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT academic_term_id FROM timetables WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, parentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return rs.getLong(1);
            }
        }
    }
}
