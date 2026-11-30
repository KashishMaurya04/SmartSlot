# SmartSlot — Conflict Test Scenarios

Development-only fixture catalogue for future integration and scheduling tests. These scenarios are **not** part of the live Stage 2D seed dataset.

| ID | Scenario | Expected conflict | Validation layer |
|---|---|---|---|
| CF-01 | Faculty double-booking | HC-FAC-BUSY | DB + service + scheduler |
| CF-02 | Batch double-booking | HC-BAT-BUSY | DB + service + scheduler |
| CF-03 | Room double-booking | HC-ROM-BUSY | DB + service + scheduler |
| CF-04 | Faculty unavailable | HC-FAC-AVAIL | Service + scheduler |
| CF-05 | Unqualified faculty assignment | HC-FAC-QUAL | Service + scheduler |
| CF-06 | Insufficient room capacity | HC-ROM-CAP | Service + scheduler |
| CF-07 | Incorrect room type | HC-ROM-TYPE | Service + scheduler |
| CF-08 | Practical crossing lunch | HC-NO-CROSS / HC-LAB-CONSEC | Service + scheduler |
| CF-09 | Faculty workload exceeded | HC-LOAD | Service + scheduler |
| CF-10 | No eligible faculty | Unscheduled requirement | Scheduler |
| CF-11 | Insufficient compatible laboratory windows | HC-LAB-CONSEC / occupancy | Scheduler |
| CF-12 | Approved faculty leave and substitution | Substitute recommendation needed | Service + scheduler |
| CF-13 | Missing availability record | Faculty unavailable by policy | Service + scheduler |
| CF-14 | Cross-term teaching requirement mismatch | Composite FK / term consistency | DB |
| CF-15 | Timetable version and active-status conflict | Active uniqueness / Java activation logic | DB + service |

## Notes

- Invalid live rows must not be inserted into `smartslot_db` to demonstrate these conflicts.
- Where the database cannot reject a scenario directly, the future service/scheduler must reject it.
- Self-parent and circular timetable ancestry remain Java-level checks by design.
