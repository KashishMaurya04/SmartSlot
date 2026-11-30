# SmartSlot — Database Normalization Analysis

## Scope

Analysis of the V001 16-table schema for SmartSlot (`smartslot_db`).

## 1NF — Atomic attributes, no repeating groups

- No multi-valued cells (e.g., no comma-separated faculty IDs).
- Faculty↔subject M:N uses junction table `faculty_subjects`.
- Multi-period labs stored as **multiple rows** in `timetable_entries`, not arrays.
- Weekly demand stored as scalars (`sessions_per_week`, `periods_per_session`), expanded later in Java.

**Example:** A 2-period Java lab becomes two `timetable_entries` sharing `session_group_id`, satisfying 1NF.

## 2NF — No partial dependency on composite keys

- Most tables use surrogate `BIGINT` PKs.
- Composite PK `faculty_subjects(faculty_id, subject_id)` has no non-key attributes → 2NF.
- Unique natural keys (e.g., `(department_id, code)` on batches/subjects) identify rows without partial non-key deps.

## 3NF — No transitive dependency of non-key attributes

- Faculty name depends on `faculty.id`, not on department attributes transitively stored on faculty beyond `department_id` FK.
- Subject attributes live on `subjects`, not copied onto requirements except where justified (see denormalization).
- Academic term attributes live on `academic_terms`; child tables store only `academic_term_id`.

### SmartSlot examples

| Area | Normalized design |
|---|---|
| Qualification | `faculty_subjects` separate from teaching assignment |
| Department ownership | FK on faculty/batch/subject |
| Term isolation | `academic_term_id` on availability, requirements, timetables, solver_runs |
| Teaching demand | One requirement row; occurrences expanded in scheduler (Phase 5) |

## Deliberate denormalization

### Timetable occupancy columns

`timetable_entries` stores `batch_id`, `subject_id`, `faculty_id` in addition to `teaching_requirement_id`.

| Reason | Enforcement |
|---|---|
| UNIQUE(timetable, faculty, slot) etc. need local columns | DB unique constraints |
| Fast timetable views by faculty/room/batch | Supporting indexes |
| Risk: diverge from requirement | Composite FK `(teaching_requirement_id, batch_id, subject_id)` + Java still copies values on insert |

Cross-term mismatch is enforced in MySQL via `timetable_entries.academic_term_id` with composite FKs to both `timetables` and `teaching_requirements`. Faculty/room occupancy columns remain denormalized for UNIQUE constraints; qualification/capacity rules stay in planned Java/scheduler layers.

## BCNF note

Not every table is claimed as BCNF. Surrogate keys and controlled denormalization are intentional for occupancy integrity and query performance.

## Conclusion

Core academic masters and mappings target **3NF**. Occupancy facts use **documented controlled denormalization** with dual-layer enforcement (DB uniqueness + Java consistency).
