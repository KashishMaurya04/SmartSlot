# Stage 2G — Foreign-Key Enforcement Anomaly Investigation

**Date:** 2026-12-01
**Status:** Limitation **reproduced** and documented. ADR-025 **accepted** as temporary MCA mitigation. Precise MySQL internal bug **not** conclusively identified.

## Operator diagnostic (authoritative)

```text
FK_DIAGNOSTIC_RESULT=ACCEPTED
FK_DIAGNOSTIC_EXIT_CODE=1
SESSION foreign_key_checks=1
SESSION unique_checks=1
Parent ID 8, academic term 4
Child ID 9, academic term 5 (references parent 8)
post_rollback_total=687
post_rollback_timetables=0
post_rollback_baseline=PASS
```

Environment: MySQL 26.10.0, `smartslot_db`, `smartslot_app@localhost`, GLOBAL `innodb_native_foreign_keys=OFF`.

## Accepted temporary mitigation (ADR-025)

- Retain composite FK `fk_timetables_parent_same_term`
- Enforce same-term parent consistency at DAO (`TimetableParentConsistency`)
- Transactional validation + parent-row `FOR UPDATE`
- Reject missing, cross-term, and self-parent references
- Document direct-SQL enforcement limitation
- Do **not** claim production-grade database integrity
- Defer permanent database-level remediation

## Mandatory before user-facing timetable versioning

1. Multi-record ancestry-cycle validation
2. Academic-term immutability rules for versioned timetable graphs

## Non-claims

- No specific MySQL bug ID is asserted
- App safeguard does not protect arbitrary direct SQL
- Global MySQL settings and schema were not changed for this mitigation
