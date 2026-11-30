# SmartSlot — Data Dictionary (V001)

Physical source of truth: `database/migrations/V001__initial_schema.sql`.

Timestamps use `TIMESTAMP(3)` stored in the MySQL connection/session timezone policy. Application JDBC URL documents `serverTimezone=Asia/Kolkata` for India academic use. Prefer `LocalDate` / `LocalTime` / `Instant` or `OffsetDateTime` mapping in Java.

Boolean-like flags use `TINYINT(1)` with values 0/1.

---

## 1. users

| Column | Type | Null | Default | Key | Constraints | Description | Example |
|---|---|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | | Surrogate key | 1 |
| username | VARCHAR(64) | N | | UQ | | Login name | admin |
| password_hash | VARCHAR(255) | N | | | KDF hash only | $pbkdf2... |
| display_name | VARCHAR(128) | N | | | | UI display | SmartSlot Admin |
| role | VARCHAR(32) | N | ADMIN | | CHECK ADMIN | Role | ADMIN |
| status | VARCHAR(32) | N | ACTIVE | | ACTIVE/DISABLED | Account state | ACTIVE |
| created_at | TIMESTAMP(3) | N | CURRENT | | | Created | |
| updated_at | TIMESTAMP(3) | N | CURRENT | | auto-update | Updated | |

**Business:** No plaintext passwords. Phase 3 uses PBKDF2-HMAC-SHA256 or Argon2id. Do not seed a public default password. Table may remain empty until Phase 3.

## 2. academic_terms

| Column | Type | Null | Default | Key | Constraints | Description | Example |
|---|---|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | | | 2 |
| academic_year | VARCHAR(16) | N | | UQ(year,term) | | Year label | 2026-27 |
| term_name | VARCHAR(64) | N | | UQ(year,term) | | Term/semester | Odd Semester |
| start_date | DATE | N | | | start≤end | Inclusive start | 2026-07-01 |
| end_date | DATE | N | | | | Inclusive end | 2026-12-15 |
| status | VARCHAR(32) | N | PLANNED | | PLANNED/ACTIVE/CLOSED | Lifecycle | ACTIVE |

## 3. departments

| Column | Type | Null | Default | Key | Description | Example |
|---|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | | 1 |
| code | VARCHAR(32) | N | | UQ | Dept code | MCA |
| name | VARCHAR(128) | N | | | Name | Computer Applications |
| active | TINYINT(1) | N | 1 | | Soft active | 1 |

## 4. batches

| Column | Type | Null | Default | Key | Description | Example |
|---|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | | 1 |
| department_id | BIGINT UNSIGNED | N | | FK | Owning dept | 1 |
| code | VARCHAR(32) | N | | UQ(dept,code) | Batch code | MCA-1A |
| name | VARCHAR(128) | N | | | Display name | MCA Year 1 A |
| programme | VARCHAR(128) | N | | | Programme | MCA |
| semester | TINYINT UNSIGNED | N | | 1..10 | Semester no. | 1 |
| student_strength | INT UNSIGNED | N | | >0 | Headcount | 60 |
| active | TINYINT(1) | N | 1 | | Soft active | 1 |

**Business:** Batch master is not term-versioned; teaching demand is term-scoped via `teaching_requirements`.

## 5. faculty

| Column | Type | Null | Default | Key | Description | Example |
|---|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | | 1 |
| department_id | BIGINT UNSIGNED | N | | FK | Home dept | 1 |
| faculty_code | VARCHAR(32) | N | | UQ | Code | FAC-MCA-01 |
| full_name | VARCHAR(128) | N | | | Name | Anita Deshmukh |
| email | VARCHAR(255) | Y | NULL | | Fictional OK | a@example.edu |
| max_weekly_periods | INT UNSIGNED | Y | NULL | >0 if set | Occupied periods/week cap | 18 |
| active | TINYINT(1) | N | 1 | | Soft active | 1 |

**Workload unit:** occupied teaching **periods** per week (not minutes).

## 6. subjects

| Column | Type | Null | Default | Key | Description | Example |
|---|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | | 1 |
| department_id | BIGINT UNSIGNED | N | | FK | | 1 |
| code | VARCHAR(32) | N | | UQ(dept,code) | | MCA-JAVA |
| name | VARCHAR(128) | N | | | | Java Programming |
| classification | VARCHAR(32) | N | | THEORY/PRACTICAL | | THEORY |
| active | TINYINT(1) | N | 1 | | | 1 |

## 7. faculty_subjects

| Column | Type | Null | Key | Description |
|---|---|---|---|---|
| faculty_id | BIGINT UNSIGNED | N | PK/FK | Faculty |
| subject_id | BIGINT UNSIGNED | N | PK/FK | Subject qualified to teach |
| created_at | TIMESTAMP(3) | N | | Audit |

Qualification ≠ timetable assignment.

## 8. rooms

| Column | Type | Null | Default | Key | Description | Example |
|---|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | | 6 |
| code | VARCHAR(32) | N | | UQ | | LAB-J1 |
| name | VARCHAR(128) | N | | | | Java Lab 1 |
| room_type | VARCHAR(32) | N | | CLASSROOM/LABORATORY | | LABORATORY |
| capacity | INT UNSIGNED | N | | >0 | Seats | 40 |
| active | TINYINT(1) | N | 1 | | | 1 |

## 9. time_slots

| Column | Type | Null | Default | Key | Description | Example |
|---|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | | 1 |
| weekday | TINYINT UNSIGNED | N | | UQ(w,p) 1..5 | Mon=1 | 1 |
| period_number | TINYINT UNSIGNED | N | | UQ(w,p) | Period index | 1 |
| start_time | TIME | N | | end>start | | 09:00:00 |
| end_time | TIME | N | | | | 10:00:00 |
| is_teaching_slot | TINYINT(1) | N | 1 | | Teaching usable | 1 |
| active | TINYINT(1) | N | 1 | | | 1 |

**Break handling:** MVP seed uses teaching periods only; lunch is the clock gap 13:00–14:00 between P4 and P5. Multi-period sessions must not span that gap (Java/scheduler: require contiguous `end_time`→`start_time` and teaching slots).

## 10. faculty_availability

| Column | Type | Null | Default | Key | Description |
|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | |
| academic_term_id | BIGINT UNSIGNED | N | | FK, UQ trio | Term scope |
| faculty_id | BIGINT UNSIGNED | N | | FK, UQ trio | Faculty |
| time_slot_id | BIGINT UNSIGNED | N | | FK, UQ trio | Weekly slot |
| is_available | TINYINT(1) | N | 1 | | Explicit flag |

**Semantics:** missing row ⇒ unavailable; `is_available=1` ⇒ available; `0` ⇒ explicitly blocked.

## 11. teaching_requirements

| Column | Type | Null | Default | Key | Description |
|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | |
| academic_term_id | BIGINT UNSIGNED | N | | FK UQ(term,batch,subject) | Term |
| batch_id | BIGINT UNSIGNED | N | | FK | Batch |
| subject_id | BIGINT UNSIGNED | N | | FK | Subject |
| assigned_faculty_id | BIGINT UNSIGNED | Y | NULL | FK | Optional assigned faculty |
| sessions_per_week | TINYINT UNSIGNED | N | | 1..10 | Weekly sessions |
| periods_per_session | TINYINT UNSIGNED | N | | 1..4 | Periods/session |
| required_room_type | VARCHAR(32) | N | | CLASSROOM/LABORATORY | Room need |
| priority | TINYINT UNSIGNED | N | 5 | 1..10 | Scheduling priority |
| active | TINYINT(1) | N | 1 | | |

Weekly occupied periods = `sessions_per_week * periods_per_session`. Occurrences expanded in Phase 5 engine.

## 12. timetables

| Column | Type | Null | Default | Key | Description |
|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | |
| academic_term_id | BIGINT UNSIGNED | N | | FK UQ(term,version) | Scope |
| name | VARCHAR(128) | N | | | Label |
| version_number | INT UNSIGNED | N | | ≥1 | Version |
| parent_timetable_id | BIGINT UNSIGNED | Y | NULL | FK self (same-term composite) | Parent version; direct self-parent / cycles enforced in Java (no DB CHECK — MySQL 3818) |
| status | VARCHAR(32) | N | DRAFT | DRAFT/ACTIVE/ARCHIVED | Lifecycle |
| quality_score | DECIMAL(5,2) | Y | NULL | 0..100 | Soft score |
| created_by_user_id | BIGINT UNSIGNED | Y | NULL | FK users | Author |
| active_term_key | BIGINT UNSIGNED | Y | GEN | UQ | ACTIVE⇒term_id else NULL |

**Scope MVP:** one institution-wide timetable family per academic term. Department views = filters.

## 13. timetable_entries

| Column | Type | Null | Default | Key | Description |
|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | |
| academic_term_id | BIGINT UNSIGNED | N | | composite FKs | Same term as TT + TR |
| timetable_id | BIGINT UNSIGNED | N | | occupancy UQs | Timetable |
| teaching_requirement_id | BIGINT UNSIGNED | N | | composite FKs | Requirement |
| batch_id | BIGINT UNSIGNED | N | | UQ w/ slot; FK w/ TR | Must match TR.batch |
| subject_id | BIGINT UNSIGNED | N | | FK w/ TR | Must match TR.subject |
| faculty_id | BIGINT UNSIGNED | N | | FK UQ w/ slot | Occupancy faculty |
| room_id | BIGINT UNSIGNED | N | | FK UQ w/ slot | Room |
| time_slot_id | BIGINT UNSIGNED | N | | FK; UQ(id,slot) | Occupied slot |
| session_group_id | CHAR(36) | N | | | UUID group |
| period_offset | TINYINT UNSIGNED | N | 0 | <4 | Offset in session |

## 14. faculty_leaves

| Column | Type | Null | Default | Key | Description |
|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | |
| faculty_id | BIGINT UNSIGNED | N | | FK | Faculty |
| start_date | DATE | N | | start≤end | Start |
| end_date | DATE | N | | | End |
| leave_type | VARCHAR(32) | N | | FULL_DAY/PARTIAL_DAY | Type |
| start_time_slot_id | BIGINT UNSIGNED | Y | NULL | FK | Partial start |
| end_time_slot_id | BIGINT UNSIGNED | Y | NULL | FK | Partial end |
| reason | VARCHAR(255) | Y | NULL | | Reason |
| status | VARCHAR(32) | N | PENDING | PENDING/APPROVED/REJECTED/CANCELLED | |

Only **APPROVED** leave should affect substitute selection (Java).

## 15. substitutions

| Column | Type | Null | Default | Key | Description |
|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | |
| timetable_entry_id | BIGINT UNSIGNED | N | | composite FK w/ slot | Original entry |
| time_slot_id | BIGINT UNSIGNED | N | | composite FK | Must match entry slot |
| faculty_leave_id | BIGINT UNSIGNED | Y | NULL | FK | Related leave |
| substitute_faculty_id | BIGINT UNSIGNED | N | | FK | Substitute |
| substitution_date | DATE | N | | | Actual date |
| status | VARCHAR(32) | N | SUGGESTED | SUGGESTED/ACCEPTED/REJECTED/CANCELLED | |
| notes | VARCHAR(255) | Y | NULL | | Notes |
| effective_entry_date_key | VARCHAR(64) | Y | GEN | UQ | Non-null only when SUGGESTED/ACCEPTED |
| effective_faculty_slot_date_key | VARCHAR(96) | Y | GEN | UQ | Blocks effective substitute double-booking |

Does not overwrite recurring `timetable_entries`. REJECTED/CANCELLED rows do not populate effective unique keys.

## 16. solver_runs

| Column | Type | Null | Default | Key | Description |
|---|---|---|---|---|---|
| id | BIGINT UNSIGNED | N | AI | PK | |
| academic_term_id | BIGINT UNSIGNED | N | | FK | Term |
| timetable_id | BIGINT UNSIGNED | Y | NULL | FK | Result TT |
| algorithm_name | VARCHAR(64) | N | | | GREEDY/... |
| status | VARCHAR(32) | N | | enum set | Execution state |
| started_at / finished_at | TIMESTAMP(3) | N/Y | | | Timing |
| duration_ms | BIGINT UNSIGNED | Y | | | Runtime |
| scheduled_session_count | INT UNSIGNED | Y | | | Scheduled |
| required_session_count | INT UNSIGNED | Y | | | Required |
| hard_conflict_count | INT UNSIGNED | Y | | | Hard conflicts |
| quality_score | DECIMAL(5,2) | Y | | 0..100 | Soft; interpret w/ status |
| random_seed | BIGINT | Y | | | Seed |
| config_snapshot_json | JSON | Y | | | Config snapshot |
| diagnostic_summary | VARCHAR(512) | Y | | | Safe summary |

Statuses: RUNNING, COMPLETE, PARTIAL, TIMEOUT, CANCELLED, PROVEN_INFEASIBLE, FAILED.
**TIMEOUT is not proven infeasibility.**
