# Phase 6 Acceptance Checklist

**Baseline:** demonstration dataset **883** · strict reference **688** · HEAD `63f2c187…`
**Commit:** not authorized in this handoff

## Database startup (pre-demo)

- [ ] Fresh PowerShell (no `SMARTSLOT_DB_*`) → `.\Start-SmartSlot.ps1` → Database settings → Test → Save → admin login
- [ ] Subsequent launch without env vars connects automatically
- [ ] Login **Database settings…** can update credentials
- [ ] See `docs/SMARTSLOT_STARTUP_AND_CONFIGURATION_GUIDE.md`

## Operator GUI acceptance (2026-12-05)

- [x] Fresh-terminal DPAPI startup + admin login + connected dashboard
- [x] Demonstration substitutes: eligible (DEMO-ELIG), no-eligible, zero-impact
- [x] Draft simulation read-only; Operational blocked without ACTIVE; demo writes disabled
- [x] Conflict room clash + ranked repairs + what-if 1→0 hard + discard
- [x] Managed Failsafe IT `COMPARE_OK` on **883** (2026-12-05)

## Build & offline tests

- [x] `mvn clean verify` — **290** (Phase 7 offline QA 2026-12-05)
- [x] `ManagedDatasetAudit verify` — **883** `VERIFY_OK` (2026-12-05)
- [ ] No UnknownStyleException regression (`ButtonStylesContrastTest`)
- [ ] Phase 6 unit classes green: repair, leave, substitute, local search, parallel

## Package 6A — Conflict intelligence

- [ ] Demo scenarios show banner; no persistence
- [ ] Diagnoses for violations, unscheduled, timeout labelled honestly
- [ ] Ranked repairs: lexicographic order matches `REPAIR_RANKING_MODEL.md`
- [ ] Simulate / discard does not alter DB
- [ ] Targeted remediation: `REPAIRABLE_ROOM_CLASH` finds ≥1 real repair offline
- [ ] Compact empty Conflict Analysis state for complete valid schedules
- [ ] Human-readable diagnosis titles/resources; no `=null` as evidence

## Package 6B — Leave & substitution

- [ ] Leave CRUD + approve/reject/cancel on test faculty (non-production term acceptable)
- [ ] Impact analysis on approved leave
- [ ] Substitute search shows eligible + rejected with reasons
- [ ] Operational vs simulation source toggle behaves per term ACTIVE presence
- [ ] No writes to UNRELATED_COHOSTED_APP / no schema migration
- [ ] Targeted remediation: Substitutions Analyze button fully visible (no clip)
- [ ] Empty affected-sessions / candidates tables stay compact
- [ ] Leave select initializes date inside leave range; out-of-range rejected
- [ ] Simulation banner + draft selector when no ACTIVE timetable
- [ ] Data-loading remediation: approved leave dropdown populated on module entry
- [ ] Data-loading remediation: draft dropdown lists saved DRAFT timetables without ACTIVE
- [ ] Analyze disabled until leave + date + draft (simulation) + working term ready
- [ ] Refresh data reloads catalog; Leaves workflow notifies Substitutions
- [ ] See `docs/PHASE_6_SUBSTITUTION_DATA_LOADING_REMEDIATION_REPORT.md`
- [ ] Final source selector: Timetable source + Draft timetable visible on dedicated row
- [ ] Narrow width / long leave labels do not clip source/draft controls
- [ ] See `docs/PHASE_6_FINAL_SOURCE_SELECTOR_REMEDIATION_REPORT.md`
- [ ] Demonstration scenario source: positive / no-eligible / zero-impact
- [ ] Demo banner and write actions disabled
- [ ] Conflict repair details show readable quality (no user-facing null)
- [ ] See `docs/PHASE_6_FINAL_DEMONSTRATION_READINESS_REPORT.md`

## Targeted remediation GUI re-check (2026-12-04+)

- [ ] See `docs/PHASE_6_TARGETED_REMEDIATION_REPORT.md`
- [ ] Manual checklist section in that report after operator GUI pass

## Package 6C — Optimization & parallel

- [ ] Quality-aware default **off** matches Phase 5 baseline metrics on reference fixture
- [ ] Quality-aware **on** produces deterministic candidate order (unit test)
- [ ] Parallel compare completes; comparator shutdown (no thread leak smoke)
- [ ] Optimize selected only on complete valid selection
- [ ] Simulated annealing **not** claimed / not present

## Managed IT (operator)

- [ ] Follow `PHASE_6_OPERATOR_MANAGED_IT_PROCEDURE.md` — `COMPARE_OK` on **883**
- [ ] Drafts **184 / 185 / 212** and solvers **109 / 110 / 155** still present

## Documentation

- [ ] Phase 6 reports + design docs present
- [ ] `PROJECT_STATUS.md` reflects implementation status
- [ ] `DECISION_LOG.md` ADR-035–038 recorded

## Explicit deferrals (must remain documented)

- [ ] Timetable activation / parent lineage
- [ ] Persistent ranked repair application
- [ ] PDF/print Reports module
- [ ] Simulated annealing