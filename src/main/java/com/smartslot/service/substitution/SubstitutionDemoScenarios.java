package com.smartslot.service.substitution;

import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyAvailability;
import com.smartslot.model.FacultyLeave;
import com.smartslot.model.FacultySubject;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.TimetableEntry;
import com.smartslot.model.enums.LeaveStatus;
import com.smartslot.model.enums.LeaveType;
import com.smartslot.service.leave.AffectedSession;
import com.smartslot.service.leave.LeaveImpactAnalyzer;
import com.smartslot.service.leave.LeaveImpactReport;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Deterministic in-memory substitution demonstration fixtures.
 * Never persisted. Engines are exercised for real; outcomes are not hardcoded in the UI.
 */
public final class SubstitutionDemoScenarios {

    public static final String BANNER =
            "Demonstration Mode — sample data only; no database writes";

    private SubstitutionDemoScenarios() {
    }

    public record DemoScenario(
            String id,
            String title,
            String description,
            FacultyLeave leave,
            LocalDate analysisDate,
            List<TimetableEntry> timetableEntries,
            Map<Long, TimeSlot> slotsById,
            List<Faculty> faculty,
            List<FacultySubject> qualifications,
            List<FacultyAvailability> availability,
            Map<Long, String> subjectNames,
            Map<Long, String> batchNames,
            long absentDepartmentId) {

        public LeaveImpactReport analyze() {
            return LeaveImpactAnalyzer.analyzeForDate(
                    leave, timetableEntries, slotsById, analysisDate);
        }

        public SubstituteSearchResult findSubstitutes(AffectedSession session) {
            return SubstituteCandidateFinder.find(new SubstituteCandidateFinder.FinderInput(
                    session,
                    leave.getFacultyId(),
                    absentDepartmentId,
                    faculty,
                    qualifications,
                    availability,
                    timetableEntries,
                    List.of(),
                    List.of(),
                    slotsById));
        }

        public Faculty absentFaculty() {
            for (Faculty f : faculty) {
                if (leave.getFacultyId().equals(f.getId())) {
                    return f;
                }
            }
            return null;
        }
    }

    public static List<DemoScenario> all() {
        List<DemoScenario> out = new ArrayList<>();
        out.add(positiveEligible());
        out.add(affectedNoEligible());
        out.add(zeroImpact());
        return List.copyOf(out);
    }

    public static DemoScenario byId(String id) {
        for (DemoScenario s : all()) {
            if (s.id().equals(id)) {
                return s;
            }
        }
        return null;
    }

    /** Leave intersects teaching; at least one eligible + meaningful rejections. */
    public static DemoScenario positiveEligible() {
        LocalDate day = LocalDate.of(2026, 8, 21); // Friday
        TimeSlot p1 = slot(101L, 5, 1, LocalTime.of(9, 0), LocalTime.of(10, 0));
        TimeSlot p2 = slot(102L, 5, 2, LocalTime.of(10, 0), LocalTime.of(11, 0));
        TimetableEntry taught = entry(1L, 20L, "demo-sg-1", 30L, 10L, 40L, 101L, 0);
        TimetableEntry lab2 = entry(2L, 20L, "demo-sg-1", 30L, 10L, 40L, 102L, 1);
        TimetableEntry clash = entry(3L, 23L, "demo-sg-other", 31L, 11L, 41L, 101L, 0);

        Faculty absent = faculty(20L, "DEMO-ABS", "Demo Absent Faculty", 10L, 20);
        Faculty eligible = faculty(21L, "DEMO-ELIG", "Demo Eligible Faculty", 10L, 20);
        Faculty unqualified = faculty(22L, "DEMO-UNQ", "Demo Unqualified Faculty", 10L, 20);
        Faculty clashing = faculty(23L, "DEMO-CLASH", "Demo Clash Faculty", 10L, 20);

        Map<Long, String> subjects = new LinkedHashMap<>();
        subjects.put(30L, "S1 — Demo Algorithms");
        subjects.put(31L, "S2 — Demo Databases");
        Map<Long, String> batches = new LinkedHashMap<>();
        batches.put(10L, "B1 — MCA Sem 1");
        batches.put(11L, "B2 — MCA Sem 2");

        return new DemoScenario(
                "POS_ELIGIBLE",
                "Leave with eligible substitutes",
                BANNER + " — multi-period Friday lab; qualification/availability/clash/workload checks run live.",
                leave(9001L, 20L, LeaveType.FULL_DAY, day, day, null, null),
                day,
                List.of(taught, lab2, clash),
                Map.of(101L, p1, 102L, p2),
                List.of(absent, eligible, unqualified, clashing),
                List.of(qual(21L, 30L), qual(23L, 30L)),
                List.of(avail(21L, 101L), avail(21L, 102L), avail(22L, 101L), avail(22L, 102L),
                        avail(23L, 101L), avail(23L, 102L)),
                subjects,
                batches,
                10L);
    }

    /** Leave intersects teaching; every candidate rejected. */
    public static DemoScenario affectedNoEligible() {
        LocalDate day = LocalDate.of(2026, 9, 16); // Wednesday
        TimeSlot p1 = slot(201L, 3, 1, LocalTime.of(9, 0), LocalTime.of(10, 0));
        TimetableEntry taught = entry(10L, 20L, "demo-sg-2", 30L, 10L, 40L, 201L, 0);

        Faculty absent = faculty(20L, "DEMO-ABS", "Demo Absent Faculty", 10L, 20);
        Faculty unqualified = faculty(22L, "DEMO-UNQ", "Demo Unqualified Faculty", 10L, 20);
        Faculty unavailable = faculty(24L, "DEMO-NAV", "Demo Unavailable Faculty", 10L, 20);

        Map<Long, String> subjects = Map.of(30L, "S1 — Demo Algorithms");
        Map<Long, String> batches = Map.of(10L, "B1 — MCA Sem 1");

        return new DemoScenario(
                "AFFECTED_NO_ELIGIBLE",
                "Affected session — no eligible substitute",
                BANNER + " — session exists; candidates fail qualification or availability (honest empty eligible set).",
                leave(9002L, 20L, LeaveType.FULL_DAY, day, day, null, null),
                day,
                List.of(taught),
                Map.of(201L, p1),
                List.of(absent, unqualified, unavailable),
                List.of(qual(24L, 30L)), // qualified but no availability row ⇒ unavailable
                List.of(),
                subjects,
                batches,
                10L);
    }

    /** Approved leave date does not intersect scheduled teaching weekday. */
    public static DemoScenario zeroImpact() {
        LocalDate day = LocalDate.of(2026, 8, 22); // Saturday — no teaching slot
        TimeSlot fri = slot(301L, 5, 1, LocalTime.of(9, 0), LocalTime.of(10, 0));
        TimetableEntry friOnly = entry(20L, 20L, "demo-sg-3", 30L, 10L, 40L, 301L, 0);

        Faculty absent = faculty(20L, "DEMO-ABS", "Demo Absent Faculty", 10L, 20);

        return new DemoScenario(
                "ZERO_IMPACT",
                "Zero affected sessions",
                BANNER + " — leave on a non-teaching weekday; legitimate empty affected-session set.",
                leave(9003L, 20L, LeaveType.FULL_DAY, day, day, null, null),
                day,
                List.of(friOnly),
                Map.of(301L, fri),
                List.of(absent),
                List.of(),
                List.of(),
                Map.of(30L, "S1 — Demo Algorithms"),
                Map.of(10L, "B1 — MCA Sem 1"),
                10L);
    }

    private static FacultyLeave leave(
            long id, long facultyId, LeaveType type, LocalDate start, LocalDate end,
            Long startSlot, Long endSlot) {
        FacultyLeave leave = new FacultyLeave();
        leave.setId(id);
        leave.setFacultyId(facultyId);
        leave.setLeaveType(type);
        leave.setStatus(LeaveStatus.APPROVED);
        leave.setStartDate(start);
        leave.setEndDate(end);
        leave.setStartTimeSlotId(startSlot);
        leave.setEndTimeSlotId(endSlot);
        leave.setReason("Demonstration fixture — not a database leave");
        return leave;
    }

    private static Faculty faculty(long id, String code, String name, long dept, int max) {
        Faculty f = new Faculty();
        f.setId(id);
        f.setFacultyCode(code);
        f.setFullName(name);
        f.setDepartmentId(dept);
        f.setMaxWeeklyPeriods(max);
        f.setActive(true);
        return f;
    }

    private static FacultySubject qual(long facultyId, long subjectId) {
        FacultySubject q = new FacultySubject();
        q.setFacultyId(facultyId);
        q.setSubjectId(subjectId);
        return q;
    }

    private static FacultyAvailability avail(long facultyId, long slotId) {
        FacultyAvailability a = new FacultyAvailability();
        a.setFacultyId(facultyId);
        a.setTimeSlotId(slotId);
        a.setAcademicTermId(1L);
        a.setAvailable(true);
        return a;
    }

    private static TimeSlot slot(long id, int weekday, int period, LocalTime start, LocalTime end) {
        TimeSlot s = new TimeSlot();
        s.setId(id);
        s.setWeekday(weekday);
        s.setPeriodNumber(period);
        s.setStartTime(start);
        s.setEndTime(end);
        s.setTeachingSlot(true);
        s.setActive(true);
        return s;
    }

    private static TimetableEntry entry(
            long id, long facultyId, String group, long subjectId, long batchId, long roomId,
            long slotId, int offset) {
        TimetableEntry e = new TimetableEntry();
        e.setId(id);
        e.setFacultyId(facultyId);
        e.setSessionGroupId(group);
        e.setSubjectId(subjectId);
        e.setBatchId(batchId);
        e.setRoomId(roomId);
        e.setTimeSlotId(slotId);
        e.setPeriodOffset(offset);
        e.setTimetableId(-1L);
        e.setAcademicTermId(1L);
        return e;
    }
}
