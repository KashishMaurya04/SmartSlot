# Academic Data Management Guide

Administrator modules under **Academic** and **Scheduling configuration** manage the seed and configuration data consumed by future Phase 5 scheduling.

## Modules

| Module | Table | Primary operations |
|---|---|---|
| Academic Terms | `academic_terms` | List, add, edit, select working term |
| Departments | `departments` | List, add, edit, activate/deactivate |
| Faculty | `faculty` | List, add, edit, activate/deactivate |
| Subjects | `subjects` | List, add, edit, activate/deactivate |
| Batches | `batches` | List, add, edit, activate/deactivate |
| Rooms | `rooms` | List, add, edit, activate/deactivate |
| Time Slots | `time_slots` | List, add, edit, activate/deactivate |
| Qualifications | `faculty_subjects` | List, add, remove |
| Availability | `faculty_availability` | Matrix edit + Save |
| Teaching Requirements | `teaching_requirements` | List, add, edit, readiness |

## Policies

- Prefer **deactivate** over delete for master data.
- Do not permanently alter the accepted 688-record demonstration dataset without authorization.
- Working term selection is session-scoped and distinct from persisted `TermStatus`.
- Launch: `mvn exec:java`
