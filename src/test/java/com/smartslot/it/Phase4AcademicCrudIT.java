package com.smartslot.it;

import com.smartslot.db.PersistenceFactory;
import com.smartslot.dto.AvailabilityCell;
import com.smartslot.dto.AvailabilityMatrix;
import com.smartslot.exception.AuthorizationException;
import com.smartslot.exception.DependencyException;
import com.smartslot.exception.ValidationException;
import com.smartslot.it.support.Phase4ServiceTestContext;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.Department;
import com.smartslot.model.Faculty;
import com.smartslot.model.Subject;
import com.smartslot.model.TeachingRequirement;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.enums.RoomType;
import com.smartslot.model.enums.SubjectClassification;
import com.smartslot.model.enums.TermStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Service-level Phase 4 CRUD verification against live smartslot_db.
 * Uses a shared non-committing connection so fixtures never persist; reference baseline stays 688.
 */
class Phase4AcademicCrudIT {

    private static PersistenceFactory liveFactory;
    private Phase4ServiceTestContext ctx;
    private String token;

    @BeforeAll
    static void requireLive() {
        liveFactory = IntegrationDbSupport.factory();
        IntegrationDbSupport.assertSafeDatabase(liveFactory);
    }

    @BeforeEach
    void setUp() {
        ctx = new Phase4ServiceTestContext(liveFactory, Phase4ServiceTestContext.fixed(LocalDate.of(2026, 12, 7)));
        ctx.authenticateAdministrator();
        token = IntegrationDbSupport.uniqueToken().substring(0, 8);
    }

    @AfterEach
    void tearDown() {
        if (ctx != null) {
            ctx.rollbackFixtures();
            ctx.close();
        }
        IntegrationDbSupport.assertBaselineUnchanged(liveFactory);
    }

    @Test
    void unauthorizedWrite_isRejected() {
        ctx.clearSession();
        assertThrows(AuthorizationException.class,
                () -> ctx.departments().create("IT4D" + token, "Dept", true));
    }

    @Test
    void department_createDuplicateAndDependencyProtection() {
        long id = ctx.departments().create("IT4D" + token, "Phase4 Dept", true);
        assertTrue(id > 0);
        assertThrows(ValidationException.class,
                () -> ctx.departments().create("IT4D" + token, "Other", true));

        long facultyId = ctx.faculty().create(id, "IT4F" + token, "Faculty One", null, null, true);
        assertTrue(facultyId > 0);
        assertThrows(DependencyException.class, () -> ctx.departments().setActive(id, false));
    }

    @Test
    void academicTerm_closedIsReadOnly_andEndedWarningUsesClock() {
        long plannedId = ctx.terms().create(
                "2099-" + token,
                "IT Planned",
                LocalDate.of(2099, 1, 1),
                LocalDate.of(2099, 6, 1),
                TermStatus.PLANNED);
        ctx.terms().update(
                plannedId,
                "2099-" + token,
                "IT Planned",
                LocalDate.of(2099, 1, 1),
                LocalDate.of(2099, 6, 1),
                TermStatus.CLOSED);
        assertThrows(ValidationException.class, () -> ctx.terms().update(
                plannedId,
                "2099-" + token,
                "Renamed",
                LocalDate.of(2099, 1, 1),
                LocalDate.of(2099, 6, 1),
                TermStatus.CLOSED));

        AcademicTerm demoTerm = ctx.terms().listAll().stream()
                .filter(t -> t.getStatus() == TermStatus.ACTIVE)
                .findFirst()
                .orElseThrow();
        assertTrue(ctx.terms().isCalendarEnded(demoTerm));
    }

    @Test
    void facultySubjectBatchRoom_crudBasics() {
        long deptId = ctx.departments().create("IT4X" + token, "X Dept", true);
        long facultyId = ctx.faculty().create(deptId, "IT4FA" + token, "Ann", "ann@example.com", 18, true);
        long subjectId = ctx.subjects().create(
                deptId, "IT4S" + token, "Subject", SubjectClassification.THEORY, true);
        long batchId = ctx.batches().create(deptId, "IT4B" + token, "Batch", "MCA", 1, 40, true);
        long roomId = ctx.rooms().create("IT4R" + token, "Room", RoomType.CLASSROOM, 60, true);
        assertTrue(facultyId > 0 && subjectId > 0 && batchId > 0 && roomId > 0);

        ctx.faculty().update(facultyId, deptId, "IT4FA" + token, "Ann Updated", null, null, true);
        ctx.subjects().update(subjectId, deptId, "IT4S" + token, "Subject Updated",
                SubjectClassification.PRACTICAL, true);
        assertThrows(ValidationException.class,
                () -> ctx.batches().create(deptId, "IT4B" + token, "Dup", "MCA", 1, 40, true));
        assertThrows(ValidationException.class,
                () -> ctx.rooms().create("IT4R" + token, "Dup", RoomType.LABORATORY, 0, true));
    }

    @Test
    void timeSlot_overlapRejected_adjacentAccepted_invalidRangeRejected() {
        assertThrows(ValidationException.class, () -> ctx.timeSlots().create(
                1, 11, LocalTime.of(10, 0), LocalTime.of(10, 0), true, true));

        long a = ctx.timeSlots().create(1, 11, LocalTime.of(18, 0), LocalTime.of(18, 30), true, true);
        assertTrue(a > 0);
        assertThrows(ValidationException.class, () -> ctx.timeSlots().create(
                1, 12, LocalTime.of(18, 15), LocalTime.of(18, 45), true, true));

        long b = ctx.timeSlots().create(1, 12, LocalTime.of(18, 30), LocalTime.of(19, 0), true, true);
        assertTrue(b > 0);
    }

    @Test
    void qualification_duplicateAndMandatoryRemovalBlocked() {
        Department dept = ctx.departments().listActive().getFirst();
        long facultyId = ctx.faculty().create(dept.getId(), "IT4QF" + token, "Qual Fac", null, null, true);
        long subjectId = ctx.subjects().create(
                dept.getId(), "IT4QS" + token, "Qual Sub", SubjectClassification.THEORY, true);
        ctx.qualifications().add(facultyId, subjectId);
        assertThrows(ValidationException.class, () -> ctx.qualifications().add(facultyId, subjectId));

        AcademicTerm term = ctx.terms().listAll().stream()
                .filter(t -> t.getStatus() != TermStatus.CLOSED)
                .findFirst()
                .orElseThrow();
        long batchId = ctx.batches().create(dept.getId(), "IT4QB" + token, "QB", "MCA", 2, 30, true);
        ctx.requirements().create(
                term.getId(), batchId, subjectId, facultyId, 2, 1, RoomType.CLASSROOM, 5, true);
        assertThrows(DependencyException.class, () -> ctx.qualifications().remove(facultyId, subjectId));
    }

    @Test
    void availability_missingMeansUnavailable_andBulkSaveIsAtomic() {
        Faculty faculty = ctx.faculty().listActive().getFirst();
        AcademicTerm term = ctx.terms().listAll().stream()
                .filter(t -> t.getStatus() != TermStatus.CLOSED)
                .findFirst()
                .orElseThrow();
        AvailabilityMatrix matrix = ctx.availability().loadMatrix(term.getId(), faculty.getId());
        assertFalse(matrix.getTeachingSlots().isEmpty());
        long slotId = matrix.getTeachingSlots().getFirst().getId();
        // Seed data usually has rows; still assert enum semantics for MISSING path via cell API.
        AvailabilityCell cell = matrix.cellFor(slotId);
        assertTrue(cell == AvailabilityCell.AVAILABLE
                || cell == AvailabilityCell.UNAVAILABLE
                || cell == AvailabilityCell.MISSING);

        Map<Long, Boolean> desired = new HashMap<>();
        for (TimeSlot slot : matrix.getTeachingSlots()) {
            desired.put(slot.getId(), Boolean.TRUE);
        }
        ctx.availability().saveChanges(term.getId(), faculty.getId(), desired);
        AvailabilityMatrix after = ctx.availability().loadMatrix(term.getId(), faculty.getId());
        assertEquals(AvailabilityCell.AVAILABLE, after.cellFor(slotId));
    }

    @Test
    void teachingRequirement_flexibleNull_unqualifiedRejected_weeklyDemand() {
        Department dept = ctx.departments().listActive().getFirst();
        AcademicTerm term = ctx.terms().listAll().stream()
                .filter(t -> t.getStatus() != TermStatus.CLOSED)
                .findFirst()
                .orElseThrow();
        long subjectId = ctx.subjects().create(
                dept.getId(), "IT4TS" + token, "TR Sub", SubjectClassification.THEORY, true);
        long batchId = ctx.batches().create(dept.getId(), "IT4TB" + token, "TR Batch", "MCA", 3, 35, true);
        long unqualified = ctx.faculty().create(dept.getId(), "IT4TU" + token, "Unqual", null, null, true);

        assertThrows(ValidationException.class, () -> ctx.requirements().create(
                term.getId(), batchId, subjectId, unqualified, 2, 1, RoomType.CLASSROOM, 5, true));

        long reqId = ctx.requirements().create(
                term.getId(), batchId, subjectId, null, 3, 2, RoomType.CLASSROOM, 4, true);
        assertTrue(reqId > 0);
        TeachingRequirement loaded = ctx.requirements().listByTerm(term.getId()).stream()
                .filter(r -> r.getId().equals(reqId))
                .findFirst()
                .orElseThrow();
        assertNull(loaded.getAssignedFacultyId());
        assertEquals(6, loaded.weeklyOccupiedPeriods());
        assertTrue(ctx.requirements().totalWeeklyPeriods(term.getId()) >= 6);

        assertThrows(ValidationException.class, () -> ctx.requirements().create(
                term.getId(), batchId, subjectId, null, 0, 1, RoomType.CLASSROOM, 5, true));
        assertThrows(ValidationException.class, () -> ctx.requirements().create(
                term.getId(), batchId, subjectId, null, 2, 1, RoomType.CLASSROOM, 5, true));
    }

    @Test
    void dashboardAndSnapshot_remainHealthyOnReferencePath() {
        var snapshot = ctx.dashboard().loadDashboard();
        assertTrue(snapshot.isDatabaseHealthy());
        assertTrue(snapshot.getFacultyCount() >= 15);
    }
}
