# SmartSlot — Entity Relationship Diagram

**Schema version:** V001
**Tables:** 16
**Status:** Design + SQL authored; **not executed** pending Gate 1 / Stage 2C approval.

```mermaid
erDiagram
  USERS ||--o{ TIMETABLES : creates
  ACADEMIC_TERMS ||--o{ FACULTY_AVAILABILITY : scopes
  ACADEMIC_TERMS ||--o{ TEACHING_REQUIREMENTS : scopes
  ACADEMIC_TERMS ||--o{ TIMETABLES : scopes
  ACADEMIC_TERMS ||--o{ SOLVER_RUNS : scopes
  DEPARTMENTS ||--o{ BATCHES : owns
  DEPARTMENTS ||--o{ FACULTY : owns
  DEPARTMENTS ||--o{ SUBJECTS : owns
  FACULTY ||--o{ FACULTY_SUBJECTS : qualifies
  SUBJECTS ||--o{ FACULTY_SUBJECTS : qualified_for
  FACULTY ||--o{ FACULTY_AVAILABILITY : has
  TIME_SLOTS ||--o{ FACULTY_AVAILABILITY : at
  BATCHES ||--o{ TEACHING_REQUIREMENTS : needs
  SUBJECTS ||--o{ TEACHING_REQUIREMENTS : of
  FACULTY ||--o{ TEACHING_REQUIREMENTS : optionally_assigned
  TIMETABLES ||--o| TIMETABLES : parent_version
  ACADEMIC_TERMS ||--o{ TIMETABLE_ENTRIES : scopes
  TIMETABLES ||--o{ TIMETABLE_ENTRIES : contains
  TEACHING_REQUIREMENTS ||--o{ TIMETABLE_ENTRIES : realized_by
  BATCHES ||--o{ TIMETABLE_ENTRIES : attends
  SUBJECTS ||--o{ TIMETABLE_ENTRIES : taught_as
  FACULTY ||--o{ TIMETABLE_ENTRIES : teaches
  ROOMS ||--o{ TIMETABLE_ENTRIES : hosts
  TIME_SLOTS ||--o{ TIMETABLE_ENTRIES : occupies
  FACULTY ||--o{ FACULTY_LEAVES : takes
  TIME_SLOTS ||--o{ FACULTY_LEAVES : partial_start
  TIME_SLOTS ||--o{ FACULTY_LEAVES : partial_end
  TIMETABLE_ENTRIES ||--o{ SUBSTITUTIONS : excepted_by
  TIME_SLOTS ||--o{ SUBSTITUTIONS : at
  FACULTY_LEAVES ||--o{ SUBSTITUTIONS : motivates
  FACULTY ||--o{ SUBSTITUTIONS : substitutes
  TIMETABLES ||--o{ SOLVER_RUNS : may_produce
```

## Relationship notes

| Relationship | Cardinality | Notes |
|---|---|---|
| Department → Faculty/Batch/Subject | 1:N | Restrict delete |
| Faculty ↔ Subject | M:N | Via `faculty_subjects` |
| Academic term → Availability/Requirements/Timetables/Solver runs | 1:N | Term isolation |
| Timetable → Timetable | 1:N optional | `parent_timetable_id` same-term composite self-FK; self-parent/cycles in Java (no CHECK — ADR-016) |
| Timetable → Entries | 1:N | Historical retain (RESTRICT) |
| Entry → Substitutions | 1:N | Date-specific exceptions |

Canonical DDL: `database/migrations/V001__initial_schema.sql`.
