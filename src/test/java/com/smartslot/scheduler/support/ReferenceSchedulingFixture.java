package com.smartslot.scheduler.support;

import com.smartslot.dto.SchedulingSnapshot;
import com.smartslot.model.AcademicTerm;
import com.smartslot.model.Batch;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyAvailability;
import com.smartslot.model.FacultySubject;
import com.smartslot.model.Room;
import com.smartslot.model.Subject;
import com.smartslot.model.TeachingRequirement;
import com.smartslot.model.TimeSlot;
import com.smartslot.model.enums.RoomType;
import com.smartslot.model.enums.SubjectClassification;
import com.smartslot.model.enums.TermStatus;
import com.smartslot.scheduler.input.SchedulingInputPreparer;
import com.smartslot.scheduler.model.SchedulingProblem;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Offline reference-equivalent scheduling dataset mirroring Stage 2D seed definitions
 * (25 requirements → 63 occupied periods). Synthetic IDs are stable for tests only —
 * not production database IDs.
 */
public final class ReferenceSchedulingFixture {

    public static final long TERM_ID = 1L;

    private final Map<String, Long> batchIds = new HashMap<>();
    private final Map<String, Long> facultyIds = new HashMap<>();
    private final Map<String, Long> subjectIds = new HashMap<>();
    private final Map<String, Long> roomIds = new HashMap<>();
    private final Map<String, Long> slotIds = new HashMap<>(); // weekday|period
    private final Map<String, Long> requirementIds = new HashMap<>();
    private final SchedulingSnapshot snapshot;
    private final SchedulingProblem problem;

    private ReferenceSchedulingFixture() {
        List<Batch> batches = buildBatches();
        List<Faculty> faculty = buildFaculty();
        List<Subject> subjects = buildSubjects();
        List<Room> rooms = buildRooms();
        List<TimeSlot> slots = buildSlots();
        List<FacultySubject> quals = buildQualifications();
        List<FacultyAvailability> availability = buildAvailability(slots);
        List<TeachingRequirement> requirements = buildRequirements();
        AcademicTerm term = new AcademicTerm();
        term.setId(TERM_ID);
        term.setAcademicYear("2026-2027");
        term.setTermName("Semester I");
        term.setStartDate(LocalDate.of(2026, 7, 15));
        term.setEndDate(LocalDate.of(2026, 12, 5));
        term.setStatus(TermStatus.ACTIVE);
        this.snapshot = new SchedulingSnapshot(
                term, batches, subjects, faculty, quals, rooms, slots, availability, requirements);
        this.problem = SchedulingInputPreparer.fromSnapshot(snapshot);
    }

    public static ReferenceSchedulingFixture create() {
        return new ReferenceSchedulingFixture();
    }

    public SchedulingSnapshot snapshot() {
        return snapshot;
    }

    public SchedulingProblem problem() {
        return problem;
    }

    public Long batchId(String code) {
        return batchIds.get(code);
    }

    public Long facultyId(String code) {
        return facultyIds.get(code);
    }

    public Long subjectId(String code) {
        return subjectIds.get(code);
    }

    public Long roomId(String code) {
        return roomIds.get(code);
    }

    public Long slotId(int weekday, int period) {
        return slotIds.get(weekday + "|" + period);
    }

    public Long requirementId(String key) {
        return requirementIds.get(key);
    }

    public TimeSlot slot(int weekday, int period) {
        Long id = slotId(weekday, period);
        return id == null ? null : problem.slot(id);
    }

    private List<Batch> buildBatches() {
        List<Batch> list = new ArrayList<>();
        long id = 10;
        list.add(batch(id++, "MCA-S1-A", 60));
        list.add(batch(id++, "MCA-S3-A", 55));
        list.add(batch(id++, "CS-S1-A", 50));
        list.add(batch(id++, "CS-S3-A", 45));
        list.add(batch(id, "IT-S3-A", 50));
        return list;
    }

    private Batch batch(long id, String code, int strength) {
        Batch b = new Batch();
        b.setId(id);
        b.setCode(code);
        b.setName(code);
        b.setDepartmentId(1L);
        b.setProgramme("PROG");
        b.setSemester(1);
        b.setStudentStrength(strength);
        b.setActive(true);
        batchIds.put(code, id);
        return b;
    }

    private List<Faculty> buildFaculty() {
        record F(String code, int max) {
        }
        List<F> defs = List.of(
                new F("FAC001", 18), new F("FAC002", 20), new F("FAC003", 18), new F("FAC004", 16),
                new F("FAC005", 18), new F("FAC006", 20), new F("FAC007", 18), new F("FAC008", 16),
                new F("FAC009", 20), new F("FAC010", 18), new F("FAC011", 16), new F("FAC012", 18),
                new F("FAC013", 20), new F("FAC014", 16), new F("FAC015", 18));
        List<Faculty> list = new ArrayList<>();
        long id = 20;
        for (F f : defs) {
            Faculty fac = new Faculty();
            fac.setId(id);
            fac.setFacultyCode(f.code());
            fac.setFullName(f.code());
            fac.setDepartmentId(1L);
            fac.setEmail(f.code().toLowerCase() + "@example.test");
            fac.setMaxWeeklyPeriods(f.max());
            fac.setActive(true);
            facultyIds.put(f.code(), id);
            list.add(fac);
            id++;
        }
        return list;
    }

    private List<Subject> buildSubjects() {
        String[] codes = {
                "MCA-JAVA", "MCA-JAVA-LAB", "MCA-DBMS", "MCA-DBMS-LAB", "CS-WEB", "CS-WEB-LAB",
                "MCA-PYTHON", "MCA-PYTHON-LAB", "CS-DSA", "CS-DSA-LAB", "CS-OS", "CS-NET",
                "MCA-SE", "MCA-STAT", "IT-DA", "IT-AI", "IT-CLOUD"
        };
        List<Subject> list = new ArrayList<>();
        long id = 40;
        for (String code : codes) {
            Subject s = new Subject();
            s.setId(id);
            s.setCode(code);
            s.setName(code);
            s.setDepartmentId(1L);
            s.setClassification(code.endsWith("-LAB")
                    ? SubjectClassification.PRACTICAL
                    : SubjectClassification.THEORY);
            s.setActive(true);
            subjectIds.put(code, id);
            list.add(s);
            id++;
        }
        return list;
    }

    private List<Room> buildRooms() {
        record R(String code, RoomType type, int cap) {
        }
        List<R> defs = List.of(
                new R("CR101", RoomType.CLASSROOM, 70),
                new R("CR102", RoomType.CLASSROOM, 60),
                new R("CR103", RoomType.CLASSROOM, 60),
                new R("CR104", RoomType.CLASSROOM, 50),
                new R("CR105", RoomType.CLASSROOM, 50),
                new R("LAB201", RoomType.LABORATORY, 65),
                new R("LAB202", RoomType.LABORATORY, 60),
                new R("LAB203", RoomType.LABORATORY, 50));
        List<Room> list = new ArrayList<>();
        long id = 60;
        for (R r : defs) {
            Room room = new Room();
            room.setId(id);
            room.setCode(r.code());
            room.setName(r.code());
            room.setRoomType(r.type());
            room.setCapacity(r.cap());
            room.setActive(true);
            roomIds.put(r.code(), id);
            list.add(room);
            id++;
        }
        return list;
    }

    private List<TimeSlot> buildSlots() {
        LocalTime[][] times = {
                {LocalTime.of(9, 0), LocalTime.of(10, 0)},
                {LocalTime.of(10, 0), LocalTime.of(11, 0)},
                {LocalTime.of(11, 0), LocalTime.of(12, 0)},
                {LocalTime.of(12, 0), LocalTime.of(13, 0)},
                {LocalTime.of(14, 0), LocalTime.of(15, 0)},
                {LocalTime.of(15, 0), LocalTime.of(16, 0)},
                {LocalTime.of(16, 0), LocalTime.of(17, 0)}
        };
        List<TimeSlot> list = new ArrayList<>();
        long id = 100;
        for (int day = 1; day <= 5; day++) {
            for (int p = 1; p <= 7; p++) {
                TimeSlot s = new TimeSlot();
                s.setId(id);
                s.setWeekday(day);
                s.setPeriodNumber(p);
                s.setStartTime(times[p - 1][0]);
                s.setEndTime(times[p - 1][1]);
                s.setTeachingSlot(true);
                s.setActive(true);
                slotIds.put(day + "|" + p, id);
                list.add(s);
                id++;
            }
        }
        return list;
    }

    private List<FacultySubject> buildQualifications() {
        String[] pairs = {
                "FAC001|MCA-JAVA", "FAC001|MCA-JAVA-LAB", "FAC001|MCA-SE",
                "FAC002|MCA-DBMS", "FAC002|MCA-DBMS-LAB", "FAC002|IT-DA",
                "FAC003|CS-WEB", "FAC003|CS-WEB-LAB", "FAC003|MCA-JAVA",
                "FAC004|MCA-DBMS", "FAC004|CS-NET", "FAC004|CS-OS",
                "FAC005|MCA-PYTHON", "FAC005|MCA-PYTHON-LAB", "FAC005|MCA-STAT",
                "FAC006|MCA-SE", "FAC006|CS-WEB", "FAC006|MCA-DBMS",
                "FAC007|CS-DSA", "FAC007|CS-DSA-LAB", "FAC007|MCA-JAVA",
                "FAC008|MCA-PYTHON", "FAC008|MCA-PYTHON-LAB", "FAC008|MCA-DBMS", "FAC008|MCA-DBMS-LAB",
                "FAC009|CS-OS", "FAC009|CS-DSA", "FAC009|CS-NET",
                "FAC010|CS-NET", "FAC010|IT-CLOUD", "FAC010|IT-DA",
                "FAC011|CS-WEB", "FAC011|CS-WEB-LAB", "FAC011|IT-AI",
                "FAC012|MCA-STAT", "FAC012|IT-DA",
                "FAC013|MCA-JAVA", "FAC013|MCA-JAVA-LAB", "FAC013|CS-DSA", "FAC013|CS-DSA-LAB",
                "FAC014|IT-AI", "FAC014|IT-CLOUD", "FAC014|CS-OS",
                "FAC015|IT-CLOUD", "FAC015|IT-DA", "FAC015|IT-AI", "FAC015|CS-NET"
        };
        List<FacultySubject> list = new ArrayList<>();
        for (String pair : pairs) {
            String[] p = pair.split("\\|");
            FacultySubject q = new FacultySubject();
            q.setFacultyId(facultyIds.get(p[0]));
            q.setSubjectId(subjectIds.get(p[1]));
            list.add(q);
        }
        return list;
    }

    private List<FacultyAvailability> buildAvailability(List<TimeSlot> slots) {
        Set<String> blocked = new HashSet<>(List.of(
                "FAC001|2|6", "FAC001|4|6", "FAC001|5|7",
                "FAC002|1|7", "FAC002|3|7", "FAC002|5|5",
                "FAC003|2|1", "FAC003|4|1", "FAC003|5|7",
                "FAC004|2|2", "FAC004|3|2", "FAC004|5|2",
                "FAC005|1|1", "FAC005|3|1", "FAC005|4|7",
                "FAC006|2|1", "FAC006|3|7", "FAC006|5|1",
                "FAC007|1|7", "FAC007|4|6", "FAC007|5|5",
                "FAC008|3|1", "FAC008|4|1", "FAC008|5|1",
                "FAC009|2|5", "FAC009|4|5", "FAC009|5|7",
                "FAC010|1|1", "FAC010|3|1", "FAC010|5|1",
                "FAC011|2|7", "FAC011|4|7", "FAC011|5|7",
                "FAC012|1|7", "FAC012|2|7", "FAC012|3|7",
                "FAC013|2|1", "FAC013|4|1", "FAC013|5|7",
                "FAC014|1|1", "FAC014|1|2", "FAC014|3|1",
                "FAC015|2|7", "FAC015|4|7", "FAC015|5|7"));
        List<FacultyAvailability> list = new ArrayList<>();
        for (Long facultyId : facultyIds.values()) {
            String facCode = facultyIds.entrySet().stream()
                    .filter(e -> e.getValue().equals(facultyId))
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElseThrow();
            for (TimeSlot slot : slots) {
                FacultyAvailability a = new FacultyAvailability();
                a.setAcademicTermId(TERM_ID);
                a.setFacultyId(facultyId);
                a.setTimeSlotId(slot.getId());
                String key = facCode + "|" + slot.getWeekday() + "|" + slot.getPeriodNumber();
                a.setAvailable(!blocked.contains(key));
                list.add(a);
            }
        }
        return list;
    }

    private List<TeachingRequirement> buildRequirements() {
        record Req(String key, String batch, String subject, String faculty, int sessions, int periods, RoomType room, int priority) {
        }
        List<Req> defs = List.of(
                new Req("R01", "MCA-S1-A", "MCA-JAVA", "FAC001", 3, 1, RoomType.CLASSROOM, 8),
                new Req("R02", "MCA-S1-A", "MCA-JAVA-LAB", "FAC001", 1, 2, RoomType.LABORATORY, 9),
                new Req("R03", "MCA-S1-A", "MCA-STAT", "FAC012", 3, 1, RoomType.CLASSROOM, 6),
                new Req("R04", "MCA-S1-A", "MCA-PYTHON", "FAC005", 3, 1, RoomType.CLASSROOM, 7),
                new Req("R05", "MCA-S1-A", "CS-WEB", null, 2, 1, RoomType.CLASSROOM, 5),
                new Req("R06", "MCA-S3-A", "MCA-DBMS", "FAC002", 3, 1, RoomType.CLASSROOM, 8),
                new Req("R07", "MCA-S3-A", "MCA-DBMS-LAB", "FAC002", 1, 2, RoomType.LABORATORY, 9),
                new Req("R08", "MCA-S3-A", "MCA-SE", "FAC006", 3, 1, RoomType.CLASSROOM, 7),
                new Req("R09", "MCA-S3-A", "IT-DA", null, 2, 1, RoomType.CLASSROOM, 6),
                new Req("R10", "MCA-S3-A", "IT-AI", "FAC014", 2, 1, RoomType.CLASSROOM, 6),
                new Req("R11", "CS-S1-A", "CS-DSA", "FAC007", 3, 1, RoomType.CLASSROOM, 8),
                new Req("R12", "CS-S1-A", "CS-DSA-LAB", "FAC007", 1, 2, RoomType.LABORATORY, 9),
                new Req("R13", "CS-S1-A", "MCA-JAVA", "FAC013", 3, 1, RoomType.CLASSROOM, 7),
                new Req("R14", "CS-S1-A", "MCA-STAT", "FAC012", 2, 1, RoomType.CLASSROOM, 5),
                new Req("R15", "CS-S1-A", "MCA-PYTHON", "FAC008", 2, 1, RoomType.CLASSROOM, 6),
                new Req("R16", "CS-S3-A", "CS-OS", "FAC009", 3, 1, RoomType.CLASSROOM, 8),
                new Req("R17", "CS-S3-A", "CS-NET", "FAC010", 3, 1, RoomType.CLASSROOM, 7),
                new Req("R18", "CS-S3-A", "CS-WEB", "FAC011", 3, 1, RoomType.CLASSROOM, 7),
                new Req("R19", "CS-S3-A", "CS-WEB-LAB", "FAC011", 1, 2, RoomType.LABORATORY, 8),
                new Req("R20", "CS-S3-A", "MCA-DBMS", null, 2, 1, RoomType.CLASSROOM, 6),
                new Req("R21", "IT-S3-A", "IT-CLOUD", "FAC015", 3, 1, RoomType.CLASSROOM, 8),
                new Req("R22", "IT-S3-A", "IT-AI", "FAC014", 3, 1, RoomType.CLASSROOM, 8),
                new Req("R23", "IT-S3-A", "IT-DA", null, 3, 1, RoomType.CLASSROOM, 7),
                new Req("R24", "IT-S3-A", "MCA-PYTHON-LAB", "FAC008", 1, 2, RoomType.LABORATORY, 8),
                new Req("R25", "IT-S3-A", "CS-NET", "FAC010", 2, 1, RoomType.CLASSROOM, 6)
        );
        List<TeachingRequirement> list = new ArrayList<>();
        long id = 200;
        for (Req r : defs) {
            TeachingRequirement tr = new TeachingRequirement();
            tr.setId(id);
            tr.setAcademicTermId(TERM_ID);
            tr.setBatchId(batchIds.get(r.batch()));
            tr.setSubjectId(subjectIds.get(r.subject()));
            tr.setAssignedFacultyId(r.faculty() == null ? null : facultyIds.get(r.faculty()));
            tr.setSessionsPerWeek(r.sessions());
            tr.setPeriodsPerSession(r.periods());
            tr.setRequiredRoomType(r.room());
            tr.setPriority(r.priority());
            tr.setActive(true);
            requirementIds.put(r.key(), id);
            list.add(tr);
            id++;
        }
        return list;
    }
}
