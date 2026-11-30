# SmartSlot — Constraint Enforcement Matrix

| Rule | Database | Java service | Scheduler |
|---|---|---|---|
| Faculty double-booking (same timetable + slot) | **Required** UNIQUE | Required | Required |
| Room double-booking | **Required** UNIQUE | Required | Required |
| Batch double-booking | **Required** UNIQUE | Required | Required |
| Faculty qualification | Not FK-enforced to assignment | **Required** | Required |
| Faculty availability (missing = unavailable) | Unique term/faculty/slot rows | **Required** interpret missing | Required |
| Room capacity ≥ batch strength | Field CHECKs only | **Required** | Required |
| Room type compatibility | ENUM/CHECK on types | **Required** | Required |
| Consecutive lab periods / no lunch cross | Partial (slot model) | **Required** | Required |
| Same weekday for multi-period session | Not DB | **Required** | Required |
| Weekly teaching demand scalars valid | CHECK ranges | Required | Required expand |
| Faculty workload limits | CHECK on max field | **Required** | Required |
| Leave date order | **Required** CHECK | Required | Applicable |
| Full-day leave has no slots | **Required** CHECK | Required | Applicable |
| Partial leave same day + both slots | **Required** CHECK | Required | Applicable |
| Partial leave slots match weekday / order | Not cross-table CHECK | **Required** | Applicable |
| One ACTIVE timetable per term | **Required** generated unique | Required transactional activate | N/A |
| Version unique per term | **Required** UNIQUE | Required | N/A |
| Parent same term / no cycles | Same-term composite FK only; **no** self≠parent CHECK (MySQL 3818 / AUTO_INCREMENT) | **Required** (direct self-parent + cycles; planned) | N/A |
| Cross-term TR ↔ timetable on entry | **Required** composite FKs via `academic_term_id` | Required (defense in depth) | Required |
| Entry batch/subject match TR | **Required** composite FK (TR,id,batch,subject) | Required | Required |
| Entry faculty matches optional assigned faculty | Not DB (assigned may be NULL) | **Required** when assigned set | Required |
| Parent timetable same term | **Required** composite self-FK | Required | N/A |
| Timetable ancestry cycles | Not DB | **Required** (planned) | N/A |
| Effective substitution duplicate (entry+date) | **Required** generated UNIQUE (SUGGESTED/ACCEPTED only) | Required | N/A |
| Effective substitute double-book (faculty+slot+date) | **Required** generated UNIQUE | Required | N/A |
| Substitution slot matches original entry | **Required** composite FK (entry,slot) | Required | N/A |
| Only APPROVED leave affects substitutes | Not DB | **Required** (planned) | N/A |
| Overlapping APPROVED leaves | Not DB | **Required** (planned) | Applicable |
| Multi-period clock-contiguous teaching slots | Not DB | **Required** (planned) | Required |
| Overlapping time_slot ranges same weekday | Not DB | **Required** (planned) | Applicable |
| Valid clock-time ranges (`end_time` > `start_time` already CHECK; broader calendar/clock rules) | Partial CHECK | **Required** (planned) | Applicable |
| Faculty qualification & assignment consistency | Not fully FK-enforced | **Required** (planned) | Required |
| Transactional timetable activation (one ACTIVE / term) | Generated UNIQUE assists | **Required** transactional service (planned) | N/A |

### Future index optimization notes (do not change during Stage 2C recovery)

- `teaching_requirements`: `uq_teaching_requirements_term_batch_subject (academic_term_id, batch_id, subject_id)` overlaps prefix with `ix_teaching_requirements_term_batch (academic_term_id, batch_id)`.
- `timetable_entries`: occupancy UNIQUEs already lead with `timetable_id`; secondary `ix_timetable_entries_timetable_*` indexes partially overlap those prefixes.
- Review for consolidation only in a later approved index-optimization pass.

Timeout ≠ proven infeasibility (solver_runs status vocabulary).
