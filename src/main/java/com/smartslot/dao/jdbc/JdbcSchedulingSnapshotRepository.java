package com.smartslot.dao.jdbc;

import com.smartslot.dao.SchedulingSnapshotRepository;
import com.smartslot.dto.SchedulingSnapshot;
import com.smartslot.exception.DataAccessException;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.Batch;
import com.smartslot.model.Faculty;
import com.smartslot.model.Subject;

import java.sql.Connection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class JdbcSchedulingSnapshotRepository implements SchedulingSnapshotRepository {

    private final JdbcAcademicTermDao academicTermDao = new JdbcAcademicTermDao();
    private final JdbcBatchDao batchDao = new JdbcBatchDao();
    private final JdbcSubjectDao subjectDao = new JdbcSubjectDao();
    private final JdbcFacultyDao facultyDao = new JdbcFacultyDao();
    private final JdbcFacultySubjectDao facultySubjectDao = new JdbcFacultySubjectDao();
    private final JdbcRoomDao roomDao = new JdbcRoomDao();
    private final JdbcTimeSlotDao timeSlotDao = new JdbcTimeSlotDao();
    private final JdbcFacultyAvailabilityDao availabilityDao = new JdbcFacultyAvailabilityDao();
    private final JdbcTeachingRequirementDao teachingRequirementDao = new JdbcTeachingRequirementDao();

    @Override
    public SchedulingSnapshot loadForTerm(Connection connection, long academicTermId) {
        Objects.requireNonNull(connection, "connection");
        AcademicTerm term = academicTermDao.findById(connection, academicTermId)
                .orElseThrow(() -> new DataAccessException(
                        "Academic term not found: " + academicTermId, null, null));

        List<Batch> activeBatches = batchDao.findActive(connection);
        List<Subject> activeSubjects = subjectDao.findActive(connection);
        List<Faculty> activeFaculty = facultyDao.findActive(connection);
        Set<Long> activeFacultyIds = activeFaculty.stream().map(Faculty::getId).collect(Collectors.toSet());
        Set<Long> activeSubjectIds = activeSubjects.stream().map(Subject::getId).collect(Collectors.toSet());

        var qualifications = facultySubjectDao.findAll(connection).stream()
                .filter(fs -> activeFacultyIds.contains(fs.getFacultyId())
                        && activeSubjectIds.contains(fs.getSubjectId()))
                .toList();

        return new SchedulingSnapshot(
                term,
                activeBatches,
                activeSubjects,
                activeFaculty,
                qualifications,
                roomDao.findAll(connection).stream().filter(r -> r.isActive()).toList(),
                timeSlotDao.findActiveTeachingSlots(connection),
                availabilityDao.findByTermId(connection, academicTermId),
                teachingRequirementDao.findActiveByTerm(connection, academicTermId));
    }
}
