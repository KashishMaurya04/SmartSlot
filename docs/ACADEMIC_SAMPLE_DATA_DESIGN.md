# SmartSlot — Academic Sample Data Design

## Dataset identity

**Institution:** SmartSlot Institute of Technology — Demonstration Dataset
**Nature:** Fully fictional synthetic academic data for MCA project demonstrations
**Privacy:** No real students, no real faculty, no real contact details, no private institutional data. All email addresses use `example.com`.
**Execution status:** Stage 2D committed in `smartslot_db` on 2026-11-30 (**687** records). Operational tables remain intentionally empty.

## Academic terms

| Academic year | Term | Start | End | Status | Seeded scheduling data? |
|---|---|---|---|---|---|
| 2026-2027 | Semester I | 2026-07-15 | 2026-12-05 | ACTIVE | Yes |
| 2026-2027 | Semester II | 2027-01-05 | 2027-05-14 | PLANNED | No |

## Departments

| Code | Name |
|---|---|
| MCA | Computer Applications |
| CS | Computer Science |
| IT | Information Technology |

## Batches

| Batch code | Department | Programme | Semester | Strength |
|---|---|---|---:|---:|
| MCA-S1-A | MCA | MCA | 1 | 60 |
| MCA-S3-A | MCA | MCA | 3 | 55 |
| CS-S1-A | CS | B.Sc. Computer Science | 1 | 50 |
| CS-S3-A | CS | B.Sc. Computer Science | 3 | 45 |
| IT-S3-A | IT | B.Sc. Information Technology | 3 | 50 |

## Faculty catalogue

| Code | Department | Name | Max weekly periods |
|---|---|---|---:|
| FAC001 | MCA | Asha Kulkarni | 18 |
| FAC002 | MCA | Ravi Sharma | 20 |
| FAC003 | MCA | Neha Patil | 18 |
| FAC004 | MCA | Vikram Iyer | 16 |
| FAC005 | MCA | Meera Nair | 18 |
| FAC006 | MCA | Sanjay Desai | 20 |
| FAC007 | CS | Priya Verma | 18 |
| FAC008 | CS | Arjun Menon | 16 |
| FAC009 | CS | Kavita Rao | 20 |
| FAC010 | CS | Rohit Gupta | 18 |
| FAC011 | CS | Deepa Krishnan | 16 |
| FAC012 | IT | Anita Joshi | 18 |
| FAC013 | IT | Farhan Ali | 20 |
| FAC014 | IT | Sneha Menon | 16 |
| FAC015 | IT | Kiran Bhat | 18 |

## Subject catalogue

| Code | Department | Subject | Type |
|---|---|---|---|
| MCA-JAVA | MCA | Java Programming | THEORY |
| MCA-JAVA-LAB | MCA | Java Programming Laboratory | PRACTICAL |
| MCA-DBMS | MCA | Database Management Systems | THEORY |
| MCA-DBMS-LAB | MCA | Database Management Laboratory | PRACTICAL |
| CS-WEB | CS | Web Technology | THEORY |
| CS-WEB-LAB | CS | Web Technology Laboratory | PRACTICAL |
| MCA-PYTHON | MCA | Python Programming | THEORY |
| MCA-PYTHON-LAB | MCA | Python Programming Laboratory | PRACTICAL |
| CS-DSA | CS | Data Structures and Algorithms | THEORY |
| CS-DSA-LAB | CS | Data Structures Laboratory | PRACTICAL |
| CS-OS | CS | Operating Systems | THEORY |
| CS-NET | CS | Computer Networks | THEORY |
| MCA-SE | MCA | Software Engineering | THEORY |
| MCA-STAT | MCA | Business Statistics | THEORY |
| IT-DA | IT | Data Analytics | THEORY |
| IT-AI | IT | Artificial Intelligence | THEORY |
| IT-CLOUD | IT | Cloud Computing | THEORY |

## Faculty qualification matrix summary

- Total qualification mappings: **47**
- Every scheduled subject has at least two qualified faculty members.
- Cross-department teaching is allowed and used intentionally for realistic sharing of expertise.
- `assigned_faculty_id` is treated as **mandatory when present** and **flexible when NULL**.

### Qualified faculty by subject

| Subject | Qualified faculty |
|---|---|
| Java Programming | FAC001, FAC003, FAC007, FAC013 |
| Java Programming Laboratory | FAC001, FAC013 |
| Database Management Systems | FAC002, FAC004, FAC006, FAC008 |
| Database Management Laboratory | FAC002, FAC008 |
| Web Technology | FAC003, FAC006, FAC011 |
| Web Technology Laboratory | FAC003, FAC011 |
| Python Programming | FAC005, FAC008, FAC011 |
| Python Programming Laboratory | FAC005, FAC008 |
| Data Structures and Algorithms | FAC007, FAC009, FAC013 |
| Data Structures Laboratory | FAC007, FAC013 |
| Operating Systems | FAC004, FAC009, FAC014 |
| Computer Networks | FAC004, FAC009, FAC010, FAC015 |
| Software Engineering | FAC001, FAC006 |
| Business Statistics | FAC005, FAC012 |
| Data Analytics | FAC002, FAC010, FAC012, FAC015 |
| Artificial Intelligence | FAC011, FAC014, FAC015 |
| Cloud Computing | FAC010, FAC014, FAC015 |

## Rooms

| Code | Type | Capacity |
|---|---|---:|
| CR101 | CLASSROOM | 70 |
| CR102 | CLASSROOM | 60 |
| CR103 | CLASSROOM | 60 |
| CR104 | CLASSROOM | 50 |
| CR105 | CLASSROOM | 50 |
| LAB201 | LABORATORY | 65 |
| LAB202 | LABORATORY | 60 |
| LAB203 | LABORATORY | 50 |

All practical batches fit at least one laboratory without subgroup splitting.

## Weekly teaching slots

- Weekdays: Monday=1 through Friday=5
- Periods/day: 7
- Total slots: **35**
- Teaching times:
  - P1 09:00-10:00
  - P2 10:00-11:00
  - P3 11:00-12:00
  - P4 12:00-13:00
  - Lunch gap 13:00-14:00
  - P5 14:00-15:00
  - P6 15:00-16:00
  - P7 16:00-17:00

## Availability model

- Active term only: **525** rows = 15 faculty x 35 slots
- Missing availability is not used; every faculty-slot pair is explicit
- Available slots per faculty: **32**
- Unavailable slots per faculty: **3**
- Patterns model meetings, administrative duties, and selective morning/late-afternoon restrictions without making the primary dataset infeasible

## Teaching requirement catalogue

- Total requirements: **25**
- One active-term requirement set only
- Five requirements per batch
- Weekly occupied periods by batch:
  - MCA-S1-A: 13
  - MCA-S3-A: 12
  - CS-S1-A: 12
  - CS-S3-A: 13
  - IT-S3-A: 13

Primary dataset keeps `users`, `timetables`, `timetable_entries`, `substitutions`, and `solver_runs` empty.

## Faculty leave catalogue

| Faculty | Dates | Type | Status | Reason |
|---|---|---|---|---|
| FAC002 | 2026-08-21 | FULL_DAY | APPROVED | Professional Development |
| FAC007 | 2026-09-16 to 2026-09-18 | FULL_DAY | APPROVED | Personal Leave |
| FAC011 | 2026-10-07 | PARTIAL_DAY | APPROVED | Administrative Duty |
| FAC013 | 2026-10-22 | FULL_DAY | PENDING | Professional Development |
| FAC005 | 2026-11-10 | FULL_DAY | CANCELLED | Personal Leave |

## Operational tables intentionally left empty

- `users`
- `timetables`
- `timetable_entries`
- `substitutions`
- `solver_runs`
