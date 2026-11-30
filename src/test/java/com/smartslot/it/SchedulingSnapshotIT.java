package com.smartslot.it;

import com.smartslot.dao.jdbc.JdbcAcademicTermDao;
import com.smartslot.dao.jdbc.JdbcSchedulingSnapshotRepository;
import com.smartslot.db.PersistenceFactory;
import com.smartslot.dto.SchedulingSnapshot;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.TimeSlot;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchedulingSnapshotIT {

    private static PersistenceFactory factory;

    @BeforeAll
    static void setUp() {
        factory = IntegrationDbSupport.factory();
        IntegrationDbSupport.assertSafeDatabase(factory);
    }

    @Test
    void loadForActiveTerm_returnsExpectedDatasetOnSingleConnection() {
        factory.getTransactionManager().executeInTransaction(connection -> {
            AcademicTerm term = new JdbcAcademicTermDao().findActive(connection).stream()
                    .filter(t -> "2026-2027".equals(t.getAcademicYear()) && "Semester I".equals(t.getTermName()))
                    .findFirst()
                    .orElseThrow();

            SchedulingSnapshot snapshot = new JdbcSchedulingSnapshotRepository()
                    .loadForTerm(connection, term.getId());

            assertEquals(term.getId(), snapshot.getAcademicTerm().getId());
            assertEquals(5, snapshot.getActiveBatches().size());
            assertEquals(17, snapshot.getActiveSubjects().size());
            assertEquals(15, snapshot.getActiveFaculty().size());
            assertEquals(47, snapshot.getQualifications().size());
            assertEquals(8, snapshot.getActiveRooms().size());
            assertEquals(35, snapshot.getOrderedTeachingSlots().size());
            assertEquals(525, snapshot.getAvailability().size());
            assertEquals(25, snapshot.getActiveRequirements().size());

            // Deterministic slot ordering: weekday then period.
            TimeSlot previous = null;
            for (TimeSlot slot : snapshot.getOrderedTeachingSlots()) {
                assertTrue(slot.isTeachingSlot());
                assertTrue(slot.isActive());
                if (previous != null) {
                    assertTrue(previous.getWeekday() < slot.getWeekday()
                            || (previous.getWeekday() == slot.getWeekday()
                            && previous.getPeriodNumber() <= slot.getPeriodNumber()));
                }
                previous = slot;
            }

            // Contract for future schedulers: absence of an availability row means unavailable.
            assertFalse(snapshot.getAvailability().isEmpty());
            return null;
        });
    }
}
