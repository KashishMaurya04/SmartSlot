# Phase 3 — Acceptance Checklist

**Closure date:** 2026-12-02

## Automated

- [x] `mvn clean verify` offline green (95 unit tests; includes `AcceptedBaselineDefinitionTest`)
- [x] `mvn -Pdb-it verify` live green ×2 consecutive (95 + 26 = 121; `INTEGRATION_EXIT_CODE=0`)
- [x] Admin bootstrap completed (id=62, username=admin) — do not re-run
- [x] Smoke `phase3-admin`: 688 / users=1 (`SMOKE_EXIT_CODE=0`)

### Prior live Failsafe defect (resolved)

Operator evidence: earlier run 24/26 with hardcoded total **687** vs actual **688**. Corrected via centralized `EXPECTED_TOTAL_RECORDS`; subsequent dual green Failsafe runs recorded in `PHASE_3_FINAL_ACCEPTANCE_REPORT.md`.

## Manual UI (operator)

### Screenshot-confirmed 2026-12-02

- [x] Valid admin opens dashboard with live DB metrics (8 KPI cards)
- [x] Complete Refresh / Logout and quick-action labels
- [x] Weekly demand chart (values, gridlines) and total 63 periods
- [x] User-friendly database status
- [x] Sidebar navigation (Availability selected); Phase 4 placeholder truthful

### Operator-reported (2026-12-02) — subject to confirmation

- [x] Password masked; visibility toggle works *(operator-reported Pass)*
- [x] Keyboard navigation / Enter submit *(operator-reported Pass)*
- [x] Resize works at laptop resolutions *(operator-reported Pass)*

### Still pending explicit confirmation

Do **not** mark these passed from automation or screenshots alone:

- [ ] Empty/invalid credentials rejected
- [ ] Refresh works; DB failure messaging sane *(screenshot shows refreshed status; failure-path untested)*
- [ ] Academic term shown; ended-term warning if applicable
- [ ] Logout returns to login; protected UI inaccessible
- [ ] Clean shutdown without hang

## Formal acceptance

- Automated + live database gates: **Accepted**
- Dashboard/shell screenshot evidence: **Accepted**
- Remaining login/session checklist items: **Pending operator confirmation**
- See `PHASE_3_FINAL_ACCEPTANCE_REPORT.md`
