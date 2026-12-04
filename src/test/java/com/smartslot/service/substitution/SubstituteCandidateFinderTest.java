package com.smartslot.service.substitution;

import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyAvailability;
import com.smartslot.model.FacultySubject;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.TimetableEntry;
import com.smartslot.service.leave.AffectedSession;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SubstituteCandidateFinderTest {

    private static final LocalDate DATE = LocalDate.of(2026, 1, 5);
    private static final List<TimetableEntry> SESSION_ENTRIES =
            List.of(entry(1L, 1L, 1L), entry(2L, 1L, 2L));

    @Test
    void rejectsUnqualifiedFaculty() {
        SubstituteSearchResult result = find(
                List.of(faculty(2L, "B", 10L, 20)),
                List.of(),
                avail(2L, List.of(1L, 2L)),
                List.of());

        assertTrue(result.eligible().isEmpty());
        assertTrue(result.rejected().getFirst().reason().contains("qualified"));
    }

    @Test
    void rejectsTimetableClash() {
        SubstituteSearchResult result = find(
                List.of(faculty(2L, "B", 10L, 20)),
                List.of(qual(2L, 1L)),
                avail(2L, List.of(1L, 2L)),
                List.of(entry(50L, 2L, 1L)));

        assertTrue(result.eligible().isEmpty());
        assertTrue(result.rejected().getFirst().reason().contains("clash"));
    }

    @Test
    void ranking_isDeterministicByFacultyCode() {
        Faculty lowCode = faculty(2L, "A01", 10L, 20);
        Faculty highCode = faculty(3L, "B02", 10L, 20);
        List<FacultyAvailability> availability = new java.util.ArrayList<>();
        availability.addAll(avail(2L, List.of(1L, 2L)));
        availability.addAll(avail(3L, List.of(1L, 2L)));

        SubstituteSearchResult result = find(
                List.of(lowCode, highCode),
                List.of(qual(2L, 1L), qual(3L, 1L)),
                availability,
                List.of());

        assertEquals(2, result.eligible().size());
        assertEquals("A01", result.eligible().get(0).facultyCode());
        assertEquals("B02", result.eligible().get(1).facultyCode());
    }

    @Test
    void noEligible_whenWorkloadExceeded() {
        SubstituteSearchResult result = findWithSlots(
                List.of(faculty(2L, "C", 10L, 2)),
                List.of(qual(2L, 1L)),
                avail(2L, List.of(1L, 2L)),
                List.of(entry(50L, 2L, 3L)),
                Map.of(1L, slot(1L, 1), 2L, slot(2L, 2), 3L, slot(3L, 3)));

        assertTrue(result.eligible().isEmpty());
        assertTrue(result.rejected().getFirst().reason().contains("workload"));
    }

    private static SubstituteSearchResult find(
            List<Faculty> candidates,
            List<FacultySubject> quals,
            List<FacultyAvailability> availability,
            List<TimetableEntry> extraBase) {
        return findWithSlots(
                candidates,
                quals,
                availability,
                extraBase,
                Map.of(1L, slot(1L, 1), 2L, slot(2L, 2)));
    }

    private static SubstituteSearchResult findWithSlots(
            List<Faculty> candidates,
            List<FacultySubject> quals,
            List<FacultyAvailability> availability,
            List<TimetableEntry> extraBase,
            Map<Long, TimeSlot> slots) {
        List<TimetableEntry> base = new java.util.ArrayList<>(SESSION_ENTRIES);
        base.addAll(extraBase);
        AffectedSession session = new AffectedSession(DATE, "lab", 1L, 1L, SESSION_ENTRIES);
        return SubstituteCandidateFinder.find(new SubstituteCandidateFinder.FinderInput(
                session,
                1L,
                10L,
                candidates,
                quals,
                availability,
                base,
                List.of(),
                List.of(),
                slots));
    }

    private static List<FacultyAvailability> avail(long facultyId, List<Long> slotIds) {
        return slotIds.stream()
                .map(slotId -> {
                    FacultyAvailability a = new FacultyAvailability();
                    a.setFacultyId(facultyId);
                    a.setTimeSlotId(slotId);
                    a.setAvailable(true);
                    return a;
                })
                .toList();
    }

    private static FacultySubject qual(long facultyId, long subjectId) {
        FacultySubject q = new FacultySubject();
        q.setFacultyId(facultyId);
        q.setSubjectId(subjectId);
        return q;
    }

    private static Faculty faculty(long id, String code, long deptId, Integer maxWeekly) {
        Faculty f = new Faculty();
        f.setId(id);
        f.setFacultyCode(code);
        f.setFullName(code);
        f.setDepartmentId(deptId);
        f.setMaxWeeklyPeriods(maxWeekly);
        f.setActive(true);
        return f;
    }

    private static TimetableEntry entry(long id, long facultyId, long slotId) {
        TimetableEntry e = new TimetableEntry();
        e.setId(id);
        e.setFacultyId(facultyId);
        e.setTimeSlotId(slotId);
        e.setSubjectId(1L);
        e.setPeriodOffset(0);
        return e;
    }

    private static TimeSlot slot(long id, int period) {
        TimeSlot s = new TimeSlot();
        s.setId(id);
        s.setWeekday(1);
        s.setPeriodNumber(period);
        s.setTeachingSlot(true);
        s.setActive(true);
        return s;
    }
}