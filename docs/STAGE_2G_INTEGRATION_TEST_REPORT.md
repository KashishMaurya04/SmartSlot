# Stage 2G — Integration Test Report

**Date:** 2026-12-01
**Live status:** **PASSED** (operator evidence)

## Final operator execution

Command: `mvn -Pdb-it verify` — 2026-12-01 00:29:42 IST

| Suite | Tests | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| Surefire | 41 | 0 | 0 | 0 |
| Failsafe | 22 | 0 | 0 | 0 |
| Combined | 63 | 0 | 0 | 0 |

`BUILD SUCCESS`, `INTEGRATION_EXIT_CODE=0`.

Post-IT smoke: 16/16 PASS, total **687**, operational tables empty, `SMOKE_OK`.

## Historical evidence (preserved)

### First live failure

```text
Tests run: 14, Failures: 1, Errors: 5
AssertionError leak → 5 IT Timetable fixtures committed
```

### Recovery

Operator targeted DELETE COMMIT; smoke restored 687/`timetables=0`.

### FK diagnostic

```text
FK_DIAGNOSTIC_RESULT=ACCEPTED (exit 1)
foreign_key_checks=1; unique_checks=1
parent id=8 term=4; child term=5 → parent 8
post_rollback_baseline=PASS (687)
```

### Intermediate Failsafe failure (corrected)

Raw SQL `ck_solver_runs_status` incorrectly expected `DataIntegrityException`; fixed to assert `SQLException` 3819 + constraint name. DAO quality CHECK retained `DataIntegrityException`.

## Harness properties verified live

- Baseline guards block unexpected counts
- Session integrity checks enforced on mutation connections
- Rollback on Exception and AssertionError; rollback failure discards connection without `setAutoCommit(true)`
- Academic fingerprints where implemented
- Missing credentials fail closed under `-Pdb-it`
- No password values/lengths in logs
