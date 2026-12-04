package com.smartslot.it;

import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcBatchDao;
import com.smartslot.dao.jdbc.JdbcDepartmentDao;
import com.smartslot.dao.jdbc.JdbcFacultyAvailabilityDao;
import com.smartslot.dao.jdbc.JdbcFacultyDao;
import com.smartslot.dao.jdbc.JdbcFacultyLeaveDao;
import com.smartslot.dao.jdbc.JdbcFacultySubjectDao;
import com.smartslot.dao.jdbc.JdbcRoomDao;
import com.smartslot.dao.jdbc.JdbcSolverRunDao;
import com.smartslot.dao.jdbc.JdbcSubjectDao;
import com.smartslot.dao.jdbc.JdbcSubstitutionDao;
import com.smartslot.dao.jdbc.JdbcTeachingRequirementDao;
import com.smartslot.dao.jdbc.JdbcTimeSlotDao;
import com.smartslot.dao.jdbc.JdbcTimetableDao;
import com.smartslot.dao.jdbc.JdbcTimetableEntryDao;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.exception.DataIntegrityException;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.Batch;
import com.smartslot.model.Department;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyAvailability;
import com.smartslot.model.FacultyLeave;
import com.smartslot.model.Room;
import com.smartslot.model.SolverRun;
import com.smartslot.model.Subject;
import com.smartslot.model.Substitution;
import com.smartslot.model.TeachingRequirement;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.Timetable;
import com.smartslot.model.TimetableEntry;
import com.smartslot.model.enums.LeaveStatus;
import com.smartslot.model.enums.LeaveType;
import com.smartslot.model.enums.RoomType;
import com.smartslot.model.enums.SolverRunStatus;
import com.smartslot.model.enums.SubjectClassification;
import com.smartslot.model.enums.SubstitutionStatus;
import com.smartslot.model.enums.TermStatus;
import com.smartslot.model.enums.TimetableStatus;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConstraintIntegrationIT {

    private static PersistenceFactory factory;

    @BeforeAll
    static void setUp() {
        factory = IntegrationDbSupport.factory();
        IntegrationDbSupport.assertSafeDatabase(factory);
    }

    @Test
    void uniqueDepartmentCode_isRejected() {
        IntegrationDbSupport.expectIntegrityFailure(factory, connection -> {
            Department department = new Department();
            department.setCode("MCA");
            department.setName("Duplicate MCA");
            department.setActive(true);
            new JdbcDepartmentDao().insert(connection, department);
        });
    }

    @Test
    void invalidForeignKey_isRejected() {
        IntegrationDbSupport.expectIntegrityFailure(factory, connection -> {
            Faculty faculty = new Faculty();
            faculty.setDepartmentId(9_999_999L);
            faculty.setFacultyCode("IT_FK_" + IntegrationDbSupport.uniqueToken().substring(0, 6));
            faculty.setFullName("Missing Department Faculty");
            faculty.setActive(true);
            new JdbcFacultyDao().insert(connection, faculty);
        });
    }

    @Test
    void duplicateFacultySubject_isRejected() {
        IntegrationDbSupport.expectIntegrityFailure(factory, connection -> {
            var mapping = new JdbcFacultySubjectDao().findAll(connection).getFirst();
            new JdbcFacultySubjectDao().insert(connection, mapping.getFacultyId(), mapping.getSubjectId());
        });
    }

    @Test
    void duplicateAvailability_isRejected() {
        IntegrationDbSupport.expectIntegrityFailure(factory, connection -> {
            AcademicTerm term = activeTerm(connection);
            Faculty faculty = new JdbcFacultyDao().findByCode(connection, "FAC001").orElseThrow();
            TimeSlot slot = new JdbcTimeSlotDao().findActiveTeachingSlots(connection).getFirst();
            FacultyAvailability existing = new JdbcFacultyAvailabilityDao()
                    .findByTermAndFaculty(connection, term.getId(), faculty.getId()).stream()
                    .filter(a -> a.getTimeSlotId().equals(slot.getId()))
                    .findFirst()
                    .orElseThrow();
            FacultyAvailability duplicate = new FacultyAvailability();
            duplicate.setAcademicTermId(existing.getAcademicTermId());
            duplicate.setFacultyId(existing.getFacultyId());
            duplicate.setTimeSlotId(existing.getTimeSlotId());
            duplicate.setAvailable(true);
            new JdbcFacultyAvailabilityDao().insert(connection, duplicate);
        });
    }

    @Test
    void checkConstraints_rejectInvalidAcademicValues() {
        IntegrationDbSupport.expectIntegrityFailure(factory, connection -> {
            AcademicTerm term = new AcademicTerm();
            term.setAcademicYear("2099-2100");
            term.setTermName("IT-Bad-Dates");
            term.setStartDate(LocalDate.of(2100, 6, 1));
            term.setEndDate(LocalDate.of(2100, 1, 1));
            term.setStatus(TermStatus.PLANNED);
            new JdbcAcademicTermDao().insert(connection, term);
        });

        IntegrationDbSupport.expectIntegrityFailure(factory, connection -> {
            Department dept = new JdbcDepartmentDao().findByCode(connection, "MCA").orElseThrow();
            Batch batch = new Batch();
            batch.setDepartmentId(dept.getId());
            batch.setCode("IT_BAD_" + IntegrationDbSupport.uniqueToken().substring(0, 4));
            batch.setName("Bad Strength");
            batch.setProgramme("MCA");
            batch.setSemester(1);
            batch.setStudentStrength(0);
            batch.setActive(true);
            new JdbcBatchDao().insert(connection, batch);
        });

        IntegrationDbSupport.expectIntegrityFailure(factory, connection -> {
            Room room = new Room();
            room.setCode("ITR" + IntegrationDbSupport.uniqueToken().substring(0, 5));
            room.setName("Bad Capacity");
            room.setRoomType(RoomType.CLASSROOM);
            room.setCapacity(0);
            room.setActive(true);
            new JdbcRoomDao().insert(connection, room);
        });
    }

    @Test
    void timetableVersioning_andOccupancyConstraints() {
        IntegrationDbSupport.runInRollback(factory, connection -> {
            AcademicTerm term = activeTerm(connection);
            AcademicTerm otherTerm = new JdbcAcademicTermDao().findAll(connection).stream()
                    .filter(t -> !t.getId().equals(term.getId()))
                    .findFirst()
                    .orElseThrow();
            TeachingRequirement requirement = new JdbcTeachingRequirementDao()
                    .findActiveByTerm(connection, term.getId()).getFirst();
            Faculty faculty = new JdbcFacultyDao().findById(connection, requirement.getAssignedFacultyId() == null
                    ? new JdbcFacultyDao().findActive(connection).getFirst().getId()
                    : requirement.getAssignedFacultyId()).orElseThrow();
            Room room = new JdbcRoomDao().findByCode(connection, "CR101").orElseThrow();
            List<TimeSlot> slots = new JdbcTimeSlotDao().findActiveTeachingSlots(connection);
            TimeSlot slotA = slots.get(0);
            TimeSlot slotB = slots.get(1);

            Timetable draft = timetable(term.getId(), 9101, TimetableStatus.DRAFT, null);
            long draftId = new JdbcTimetableDao().insert(connection, draft);
            draft.setId(draftId);

            Timetable archived = timetable(term.getId(), 9102, TimetableStatus.ARCHIVED, draftId);
            long archivedId = new JdbcTimetableDao().insert(connection, archived);

            Timetable active = timetable(term.getId(), 9103, TimetableStatus.ACTIVE, draftId);
            long activeId = new JdbcTimetableDao().insert(connection, active);

            assertThrows(DataIntegrityException.class, () -> {
                Timetable secondActive = timetable(term.getId(), 9104, TimetableStatus.ACTIVE, draftId);
                new JdbcTimetableDao().insert(connection, secondActive);
            });

            assertThrows(DataIntegrityException.class, () -> {
                Timetable dupVersion = timetable(term.getId(), 9101, TimetableStatus.DRAFT, null);
                new JdbcTimetableDao().insert(connection, dupVersion);
            });

            // Exactly one invalid insert via DAO: child term = otherTerm, parent = draft in primary term.
            // App-side TimetableParentConsistency rejects this; DB-level raw-SQL behaviour is measured
            // separately by CompositeForeignKeyDiagnostic (does not redefine this negative case away).
            assertThrows(DataIntegrityException.class, () -> {
                Timetable crossTermChild = timetable(otherTerm.getId(), 9201, TimetableStatus.DRAFT, draftId);
                new JdbcTimetableDao().insert(connection, crossTermChild);
            }, "cross-term parent_timetable_id must be rejected");

            // Valid same-term parent remains accepted.
            Timetable sameTermChild = timetable(term.getId(), 9105, TimetableStatus.DRAFT, draftId);
            assertDoesNotThrow(() -> new JdbcTimetableDao().insert(connection, sameTermChild));

            TimetableEntry entry1 = entry(term.getId(), activeId, requirement, faculty.getId(), room.getId(),
                    slotA.getId());
            long entryId = new JdbcTimetableEntryDao().insert(connection, entry1);

            assertThrows(DataIntegrityException.class, () -> {
                TimetableEntry facultyClash = entry(term.getId(), activeId, requirement, faculty.getId(),
                        new JdbcRoomDao().findByCode(connection, "CR102").orElseThrow().getId(),
                        slotA.getId());
                new JdbcTimetableEntryDao().insert(connection, facultyClash);
            });

            assertThrows(DataIntegrityException.class, () -> {
                Faculty otherFaculty = new JdbcFacultyDao().findActive(connection).stream()
                        .filter(f -> !f.getId().equals(faculty.getId()))
                        .findFirst()
                        .orElseThrow();
                TimetableEntry batchClash = entry(term.getId(), activeId, requirement, otherFaculty.getId(),
                        new JdbcRoomDao().findByCode(connection, "CR102").orElseThrow().getId(),
                        slotA.getId());
                new JdbcTimetableEntryDao().insert(connection, batchClash);
            });

            assertThrows(DataIntegrityException.class, () -> {
                Faculty otherFaculty = new JdbcFacultyDao().findActive(connection).stream()
                        .filter(f -> !f.getId().equals(faculty.getId()))
                        .findFirst()
                        .orElseThrow();
                TeachingRequirement otherReq = new JdbcTeachingRequirementDao()
                        .findActiveByTerm(connection, term.getId()).stream()
                        .filter(r -> !r.getId().equals(requirement.getId()))
                        .findFirst()
                        .orElseThrow();
                TimetableEntry roomClash = entry(term.getId(), activeId, otherReq, otherFaculty.getId(),
                        room.getId(), slotA.getId());
                new JdbcTimetableEntryDao().insert(connection, roomClash);
            });

            // Cross-term entry rejected
            assertThrows(DataIntegrityException.class, () -> {
                TimetableEntry crossTerm = entry(otherTerm.getId(), activeId, requirement, faculty.getId(),
                        room.getId(), slotB.getId());
                new JdbcTimetableEntryDao().insert(connection, crossTerm);
            });

            // Same occupancy permitted in a separate timetable version
            Timetable versionB = timetable(term.getId(), 9106, TimetableStatus.DRAFT, draftId);
            long versionBId = new JdbcTimetableDao().insert(connection, versionB);
            TimetableEntry sameSlotOtherVersion = entry(term.getId(), versionBId, requirement, faculty.getId(),
                    room.getId(), slotA.getId());
            assertDoesNotThrow(() -> new JdbcTimetableEntryDao().insert(connection, sameSlotOtherVersion));

            // Leave constraints
            FacultyLeave fullDay = new FacultyLeave();
            fullDay.setFacultyId(faculty.getId());
            fullDay.setStartDate(LocalDate.of(2026, 11, 2));
            fullDay.setEndDate(LocalDate.of(2026, 11, 3));
            fullDay.setLeaveType(LeaveType.FULL_DAY);
            fullDay.setStatus(LeaveStatus.APPROVED);
            fullDay.setReason("IT full day");
            assertDoesNotThrow(() -> new JdbcFacultyLeaveDao().insert(connection, fullDay));

            assertThrows(DataIntegrityException.class, () -> {
                FacultyLeave badRange = new FacultyLeave();
                badRange.setFacultyId(faculty.getId());
                badRange.setStartDate(LocalDate.of(2026, 12, 5));
                badRange.setEndDate(LocalDate.of(2026, 12, 1));
                badRange.setLeaveType(LeaveType.FULL_DAY);
                badRange.setStatus(LeaveStatus.PENDING);
                new JdbcFacultyLeaveDao().insert(connection, badRange);
            });

            assertThrows(DataIntegrityException.class, () -> {
                FacultyLeave badPartial = new FacultyLeave();
                badPartial.setFacultyId(faculty.getId());
                badPartial.setStartDate(LocalDate.of(2026, 11, 10));
                badPartial.setEndDate(LocalDate.of(2026, 11, 10));
                badPartial.setLeaveType(LeaveType.PARTIAL_DAY);
                badPartial.setStatus(LeaveStatus.PENDING);
                // missing slots
                new JdbcFacultyLeaveDao().insert(connection, badPartial);
            });

            FacultyLeave partial = new FacultyLeave();
            partial.setFacultyId(faculty.getId());
            partial.setStartDate(LocalDate.of(2026, 11, 11));
            partial.setEndDate(LocalDate.of(2026, 11, 11));
            partial.setLeaveType(LeaveType.PARTIAL_DAY);
            partial.setStartTimeSlotId(slotA.getId());
            partial.setEndTimeSlotId(slotB.getId());
            partial.setStatus(LeaveStatus.APPROVED);
            long leaveId = new JdbcFacultyLeaveDao().insert(connection, partial);

            Faculty substitute = new JdbcFacultyDao().findActive(connection).stream()
                    .filter(f -> !f.getId().equals(faculty.getId()))
                    .findFirst()
                    .orElseThrow();

            Substitution suggested = new Substitution();
            suggested.setTimetableEntryId(entryId);
            suggested.setTimeSlotId(slotA.getId());
            suggested.setFacultyLeaveId(leaveId);
            suggested.setSubstituteFacultyId(substitute.getId());
            suggested.setSubstitutionDate(LocalDate.of(2026, 11, 11));
            suggested.setStatus(SubstitutionStatus.SUGGESTED);
            suggested.setNotes("IT sub");
            long subId = new JdbcSubstitutionDao().insert(connection, suggested);

            assertThrows(DataIntegrityException.class, () -> {
                Substitution duplicate = new Substitution();
                duplicate.setTimetableEntryId(entryId);
                duplicate.setTimeSlotId(slotA.getId());
                duplicate.setSubstituteFacultyId(substitute.getId());
                duplicate.setSubstitutionDate(LocalDate.of(2026, 11, 11));
                duplicate.setStatus(SubstitutionStatus.ACCEPTED);
                new JdbcSubstitutionDao().insert(connection, duplicate);
            });

            // Rejected does not occupy effective unique key
            Substitution rejected = new Substitution();
            rejected.setId(subId);
            rejected.setTimetableEntryId(entryId);
            rejected.setTimeSlotId(slotA.getId());
            rejected.setFacultyLeaveId(leaveId);
            rejected.setSubstituteFacultyId(substitute.getId());
            rejected.setSubstitutionDate(LocalDate.of(2026, 11, 11));
            rejected.setStatus(SubstitutionStatus.REJECTED);
            rejected.setNotes("rejected");
            new JdbcSubstitutionDao().update(connection, rejected);

            Substitution replacement = new Substitution();
            replacement.setTimetableEntryId(entryId);
            replacement.setTimeSlotId(slotA.getId());
            replacement.setSubstituteFacultyId(substitute.getId());
            replacement.setSubstitutionDate(LocalDate.of(2026, 11, 11));
            replacement.setStatus(SubstitutionStatus.SUGGESTED);
            assertDoesNotThrow(() -> new JdbcSubstitutionDao().insert(connection, replacement));

            // Wrong slot for entry FK
            assertThrows(DataIntegrityException.class, () -> {
                Substitution badSlot = new Substitution();
                badSlot.setTimetableEntryId(entryId);
                badSlot.setTimeSlotId(slotB.getId());
                badSlot.setSubstituteFacultyId(substitute.getId());
                badSlot.setSubstitutionDate(LocalDate.of(2026, 11, 12));
                badSlot.setStatus(SubstitutionStatus.SUGGESTED);
                new JdbcSubstitutionDao().insert(connection, badSlot);
            });

            SolverRun run = new SolverRun();
            run.setAcademicTermId(term.getId());
            run.setTimetableId(activeId);
            run.setAlgorithmName("IT_GREEDY");
            run.setStatus(SolverRunStatus.COMPLETE);
            run.setStartedAt(LocalDateTime.now().minusMinutes(1));
            run.setFinishedAt(LocalDateTime.now());
            run.setDurationMs(1000L);
            run.setScheduledSessionCount(1);
            run.setRequiredSessionCount(1);
            run.setHardConflictCount(0);
            run.setQualityScore(new BigDecimal("88.50"));
            assertDoesNotThrow(() -> new JdbcSolverRunDao().insert(connection, run));

            // Raw SQL CHECK enforcement (bypasses DAO translation): expect SQLException 3819.
            SQLException badStatusSql = assertThrows(SQLException.class, () -> {
                try (var ps = connection.prepareStatement(
                        "INSERT INTO solver_runs (academic_term_id, algorithm_name, status, started_at) VALUES (?,?,?,?)")) {
                    ps.setLong(1, term.getId());
                    ps.setString(2, "IT_BAD");
                    ps.setString(3, "NOT_A_STATUS");
                    ps.setTimestamp(4, java.sql.Timestamp.valueOf(LocalDateTime.now()));
                    ps.executeUpdate();
                }
            });
            assertEquals(3819, badStatusSql.getErrorCode(), "MySQL CHECK vendor code");
            assertNotNull(badStatusSql.getSQLState());
            assertTrue(badStatusSql.getSQLState().startsWith("23")
                            || "HY000".equals(badStatusSql.getSQLState()),
                    "integrity SQLState expected, got " + badStatusSql.getSQLState());
            assertTrue(badStatusSql.getMessage() != null
                            && badStatusSql.getMessage().contains("ck_solver_runs_status"),
                    "expected ck_solver_runs_status in message: " + badStatusSql.getMessage());

            // DAO path: CHECK quality maps through SqlExceptionTranslator → DataIntegrityException.
            DataIntegrityException badQuality = assertThrows(DataIntegrityException.class, () -> {
                SolverRun invalidQuality = new SolverRun();
                invalidQuality.setAcademicTermId(term.getId());
                invalidQuality.setTimetableId(activeId);
                invalidQuality.setAlgorithmName("IT_Q");
                invalidQuality.setStatus(SolverRunStatus.FAILED);
                invalidQuality.setStartedAt(LocalDateTime.now());
                invalidQuality.setQualityScore(new BigDecimal("150.00"));
                new JdbcSolverRunDao().insert(connection, invalidQuality);
            });
            assertTrue(badQuality.getCause() instanceof SQLException);
            SQLException badQualitySql = (SQLException) badQuality.getCause();
            assertEquals(3819, badQualitySql.getErrorCode());
            assertTrue(badQualitySql.getMessage() != null
                            && badQualitySql.getMessage().contains("ck_solver_runs_quality"),
                    "expected ck_solver_runs_quality in cause: " + badQualitySql.getMessage());

            assertThrows(DataIntegrityException.class, () -> {
                SolverRun crossTermTimetable = new SolverRun();
                crossTermTimetable.setAcademicTermId(otherTerm.getId());
                crossTermTimetable.setTimetableId(activeId);
                crossTermTimetable.setAlgorithmName("IT_CROSS");
                crossTermTimetable.setStatus(SolverRunStatus.RUNNING);
                crossTermTimetable.setStartedAt(LocalDateTime.now());
                new JdbcSolverRunDao().insert(connection, crossTermTimetable);
            });

            assertTrue(archivedId > 0);
        });
        IntegrationDbSupport.assertBaselineUnchanged(factory);
    }

    @Test
    void teachingRequirement_invalidSessionsRejected() {
        IntegrationDbSupport.expectIntegrityFailure(factory, connection -> {
            AcademicTerm term = activeTerm(connection);
            Batch batch = new JdbcBatchDao().findActive(connection).getFirst();
            Subject subject = new JdbcSubjectDao().findActive(connection).stream()
                    .filter(s -> new JdbcTeachingRequirementDao()
                            .findByTermAndBatch(connection, term.getId(), batch.getId()).stream()
                            .noneMatch(r -> r.getSubjectId().equals(s.getId())))
                    .findFirst()
                    .orElseGet(() -> {
                        // create ephemeral subject in-txn if all subjects already assigned to batch
                        Department dept = new JdbcDepartmentDao().findById(connection, batch.getDepartmentId())
                                .orElseThrow();
                        Subject created = new Subject();
                        created.setDepartmentId(dept.getId());
                        created.setCode("IT_S_" + IntegrationDbSupport.uniqueToken().substring(0, 5));
                        created.setName("IT Subject");
                        created.setClassification(SubjectClassification.THEORY);
                        created.setActive(true);
                        long id = new JdbcSubjectDao().insert(connection, created);
                        created.setId(id);
                        return created;
                    });
            TeachingRequirement requirement = new TeachingRequirement();
            requirement.setAcademicTermId(term.getId());
            requirement.setBatchId(batch.getId());
            requirement.setSubjectId(subject.getId());
            requirement.setSessionsPerWeek(0);
            requirement.setPeriodsPerSession(1);
            requirement.setRequiredRoomType(RoomType.CLASSROOM);
            requirement.setPriority(5);
            requirement.setActive(true);
            new JdbcTeachingRequirementDao().insert(connection, requirement);
        });
    }

    private static AcademicTerm activeTerm(java.sql.Connection connection) {
        return new JdbcAcademicTermDao().findActive(connection).stream()
                .filter(t -> "2026-2027".equals(t.getAcademicYear()) && "Semester I".equals(t.getTermName()))
                .findFirst()
                .orElseGet(() -> new JdbcAcademicTermDao().findActive(connection).getFirst());
    }

    private static Timetable timetable(long termId, int version, TimetableStatus status, Long parentId) {
        Timetable timetable = new Timetable();
        timetable.setAcademicTermId(termId);
        timetable.setName("IT Timetable " + version);
        timetable.setVersionNumber(version);
        timetable.setParentTimetableId(parentId);
        timetable.setStatus(status);
        timetable.setQualityScore(new BigDecimal("70.00"));
        return timetable;
    }

    private static TimetableEntry entry(
            long termId,
            long timetableId,
            TeachingRequirement requirement,
            long facultyId,
            long roomId,
            long slotId) {
        TimetableEntry entry = new TimetableEntry();
        entry.setAcademicTermId(termId);
        entry.setTimetableId(timetableId);
        entry.setTeachingRequirementId(requirement.getId());
        entry.setBatchId(requirement.getBatchId());
        entry.setSubjectId(requirement.getSubjectId());
        entry.setFacultyId(facultyId);
        entry.setRoomId(roomId);
        entry.setTimeSlotId(slotId);
        entry.setSessionGroupId(UUID.randomUUID().toString());
        entry.setPeriodOffset(0);
        return entry;
    }
}
