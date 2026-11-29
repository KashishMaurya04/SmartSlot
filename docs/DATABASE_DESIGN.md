# SmartSlot — Database Design Blueprint

> Phase 1 / 1.2 status: **design only** (16-table blueprint approved). No database, user, or table creation executed.

## Objectives

- Persist academic master data and generated timetables for `smartslot_db`
- Enforce occupancy uniqueness where relational constraints can
- Support multiple timetable generations / solver runs
- Isolate SmartSlot from other schemas (including UNRELATED_COHOSTED_APP)

## Connection Profile (planned)

| Setting | Value |
|---|---|
| Host | 127.0.0.1 |
| Port | 3306 |
| Database | smartslot_db |
| Charset | utf8mb4 / utf8mb4_unicode_ci |
| Runtime user | smartslot_app |
| Runtime privileges | SELECT, INSERT, UPDATE, DELETE |
| Admin DDL | local_mysql_admin (manual/ops only; never in app) |

## Proposed Entities (16)

### 1. users

Admin accounts for login.

| Column | Type | Null | Notes |
|---|---|---|---|
| id | BIGINT PK AI | N | |
| username | VARCHAR(64) | N | UNIQUE |
| password_hash | VARCHAR(255) | N | PBKDF2/Argon2 encoded |
| role | VARCHAR(32) | N | e.g. ADMIN |
| active | BOOLEAN | N | default true |
| created_at / updated_at | TIMESTAMP | N | |

### 2. departments

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK | |
| code | VARCHAR(32) UNIQUE | |
| name | VARCHAR(128) | |
| active | BOOLEAN | |

### 3. academic_terms

Academic term / semester grouping for timetables (DB-DEC-001).

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK | |
| code | VARCHAR(32) UNIQUE | e.g. 2026-ODD |
| name | VARCHAR(128) | |
| start_date | DATE NULL | optional planning bounds |
| end_date | DATE NULL | |
| active | BOOLEAN | |
| created_at / updated_at | TIMESTAMP | |

### 4. batches

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK | |
| department_id | FK → departments | |
| code | VARCHAR(32) | UNIQUE(department_id, code) |
| name | VARCHAR(128) | |
| student_count | INT | > 0 |
| active | BOOLEAN | |

### 5. faculty

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK | |
| department_id | FK → departments | |
| employee_code | VARCHAR(32) UNIQUE | |
| full_name | VARCHAR(128) | |
| max_weekly_load | INT NULL | hard if configured |
| active | BOOLEAN | |

### 6. subjects

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK | |
| department_id | FK → departments | |
| code | VARCHAR(32) | UNIQUE(department_id, code) |
| name | VARCHAR(128) | |
| subject_type | ENUM/VARCHAR | LECTURE, LAB, TUTORIAL |
| default_duration_periods | INT | ≥ 1 |
| active | BOOLEAN | |

### 7. faculty_subjects

| Column | Type | Notes |
|---|---|---|
| faculty_id | FK | composite PK |
| subject_id | FK | composite PK |

### 8. rooms

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK | |
| code | VARCHAR(32) UNIQUE | |
| name | VARCHAR(128) | |
| room_type | VARCHAR(32) | CLASSROOM, LAB, ... |
| capacity | INT | > 0 |
| active | BOOLEAN | |

### 9. time_slots

Represents a unique day+period cell.

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK | |
| day_of_week | TINYINT | 1–7 or 0–5 institutional |
| period_index | INT | order within day |
| start_time | TIME | |
| end_time | TIME | |
| is_break_adjacent | BOOLEAN | helper for soft rules |
| UNIQUE(day_of_week, period_index) | | |

### 10. faculty_availability

| Column | Type | Notes |
|---|---|---|
| faculty_id | FK | composite PK |
| time_slot_id | FK | composite PK |
| available | BOOLEAN | true = available |

**Semantics (DB-DEC-004):** a missing `(faculty, time_slot)` row means **unavailable**. Explicit `available=true` rows are required for assignable slots. `available=false` may be stored to record an explicit block.

### 11. teaching_requirements

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK | |
| batch_id | FK | |
| subject_id | FK | |
| periods_per_week | INT | |
| duration_periods | INT | consecutive length |
| required_room_type | VARCHAR(32) | |
| preferred_faculty_id | FK NULL | soft preference |
| active | BOOLEAN | |

**Semantics (DB-DEC-005):** the scheduler expands `periods_per_week` into session instances in memory. No child “requirement instance” table in MVP.

### 12. timetables

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK | |
| academic_term_id | FK → academic_terms | required |
| name | VARCHAR(128) | |
| status | VARCHAR(32) | DRAFT, ACTIVE, ARCHIVED (DB-DEC-002) |
| algorithm | VARCHAR(64) | GREEDY, BACKTRACKING, ... |
| quality_score | DECIMAL(5,2) NULL | soft score |
| feasible | BOOLEAN | hard feasibility flag |
| completeness_pct | DECIMAL(5,2) | |
| created_at | TIMESTAMP | |

**Versioning (DB-DEC-002):** multiple timetable rows per term with DRAFT/ACTIVE/ARCHIVED status are sufficient for MVP. No separate parent/child version-link table.

### 13. timetable_entries

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK | |
| timetable_id | FK | |
| teaching_requirement_id | FK | |
| faculty_id | FK | |
| batch_id | FK | |
| subject_id | FK | |
| room_id | FK | |
| time_slot_id | FK | |
| session_group_id | VARCHAR(64) | links multi-period session |
| period_offset | INT | 0..duration-1 within group |

**Unique occupancy (per timetable):**

- UNIQUE(timetable_id, faculty_id, time_slot_id)
- UNIQUE(timetable_id, batch_id, time_slot_id)
- UNIQUE(timetable_id, room_id, time_slot_id)

**Multi-period labs (DB-DEC-006):** insert one row per occupied time slot sharing `session_group_id`.

### 14. faculty_leaves

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK | |
| faculty_id | FK | |
| leave_date | DATE | day-level for MVP (DB-DEC-003) |
| reason | VARCHAR(255) NULL | |
| status | VARCHAR(32) | |

Slot-range leave modeling remains a possible later refinement; not required for Phase 2 DDL.

### 15. substitutions

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK | |
| timetable_entry_id | FK | |
| original_faculty_id | FK | |
| substitute_faculty_id | FK | |
| rank_score | DECIMAL(5,2) | |
| status | VARCHAR(32) | SUGGESTED, ACCEPTED, REJECTED |

### 16. solver_runs

| Column | Type | Notes |
|---|---|---|
| id | BIGINT PK | |
| timetable_id | FK NULL | |
| algorithm | VARCHAR(64) | |
| started_at / finished_at | TIMESTAMP | |
| duration_ms | BIGINT | |
| status | VARCHAR(32) | SUCCESS, TIMEOUT, CANCELLED, PARTIAL, INFEASIBLE |
| quality_score | DECIMAL(5,2) NULL | |
| completeness_pct | DECIMAL(5,2) | |
| message | VARCHAR(512) | safe summary |

## ER Diagram

```mermaid
erDiagram
  DEPARTMENTS ||--o{ BATCHES : has
  DEPARTMENTS ||--o{ FACULTY : has
  DEPARTMENTS ||--o{ SUBJECTS : has
  ACADEMIC_TERMS ||--o{ TIMETABLES : groups
  FACULTY ||--o{ FACULTY_SUBJECTS : qualifies
  SUBJECTS ||--o{ FACULTY_SUBJECTS : qualified_by
  FACULTY ||--o{ FACULTY_AVAILABILITY : available
  TIME_SLOTS ||--o{ FACULTY_AVAILABILITY : slot
  BATCHES ||--o{ TEACHING_REQUIREMENTS : needs
  SUBJECTS ||--o{ TEACHING_REQUIREMENTS : of
  TIMETABLES ||--o{ TIMETABLE_ENTRIES : contains
  TEACHING_REQUIREMENTS ||--o{ TIMETABLE_ENTRIES : scheduled_as
  FACULTY ||--o{ TIMETABLE_ENTRIES : teaches
  ROOMS ||--o{ TIMETABLE_ENTRIES : hosts
  TIME_SLOTS ||--o{ TIMETABLE_ENTRIES : at
  FACULTY ||--o{ FACULTY_LEAVES : takes
  TIMETABLE_ENTRIES ||--o{ SUBSTITUTIONS : may_have
  TIMETABLES ||--o{ SOLVER_RUNS : evaluated_by
  USERS ||--|| USERS : authenticates
```

## Cardinalities (summary)

- Department 1—N Faculty/Batch/Subject
- Academic term 1—N Timetables
- Faculty N—N Subject via faculty_subjects
- Timetable 1—N Entries
- Entry N—1 each of Faculty, Batch, Room, Subject, TimeSlot

## Normalization

Design targets **3NF**: attributes depend on keys; junction tables for M:N; timetable occupancy facts stored once per slot cell. Derived quality metrics stored on timetable/solver_runs as historical snapshots (acceptable controlled redundancy).

## DB vs Application Constraints

| Rule | Enforced by |
|---|---|
| Faculty/batch/room single occupancy per slot | DB UNIQUE on timetable_entries |
| Time slot day+period uniqueness | DB UNIQUE on time_slots |
| Faculty qualified for subject | Application (+ optional composite checks) |
| Availability / leaves | Application (availability rows + leave service) |
| Consecutive lab periods / no break crossing | Application |
| Capacity and room type | Application |
| Soft preferences / gaps / balance | Application scoring |

## Indexing Strategy

- FK indexes on all foreign keys
- UNIQUE indexes listed above
- Lookup indexes: `subjects(department_id, code)`, `faculty(employee_code)`, `timetable_entries(timetable_id, session_group_id)`

## Data Lifecycle

- Soft deactivate preferred for master data (`active=false`)
- Timetables archived rather than hard-deleted by default
- Avoid ON DELETE CASCADE for academic masters; restrict or set null deliberately

## Security

- Runtime grants DML only on `smartslot_db.*`
- No cross-schema privileges
- Credentials via environment variables
- Password hashes only in `users.password_hash`

## Transaction Boundaries (examples)

- Create timetable + insert all entries → one transaction
- Accept substitution update entry + insert substitution row → one transaction

## Approved architectural decisions (Phase 1.2)

| ID | Decision | Status |
|---|---|---|
| DB-DEC-001 | Add dedicated `academic_terms` table; `timetables.academic_term_id` is required FK | **Approved** |
| DB-DEC-002 | MVP versioning = multiple `timetables` rows with DRAFT/ACTIVE/ARCHIVED; no parent/child version table | **Approved** |
| DB-DEC-003 | Faculty leaves remain day-level (`leave_date`); slot-range deferred | **Approved** |
| DB-DEC-004 | Missing availability row means **unavailable**; explicit `available=true` required to assign | **Approved** |
| DB-DEC-005 | Scheduler expands weekly occurrences in memory; no requirement-instance child table in MVP | **Approved** |
| DB-DEC-006 | Multi-period sessions = one `timetable_entries` row per occupied slot + shared `session_group_id` | **Approved** |
| DB-DEC-007 | `preferences` and `audit_log` remain deferred (not in the 16-table MVP set) | **Approved** |

**MVP table count:** 16 (includes `academic_terms`). Optional later tables still require explicit approval before implementation.
