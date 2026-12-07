# Portability and Privacy Remediation Plan — Phase G2

**Date:** 2026-12-07
**Scope:** Machine-specific paths and local account references identified in Phase G1 / G2 review
**Constraint:** Do not rewrite Git history; do not alter protected SQL checksums without separate approval

---

## Classification legend

| Class | Meaning | G2 action |
|---|---|---|
| HISTORICAL | Phase reports / evidence narratives that record a past operator machine path | Leave unchanged (historical accuracy) |
| ACTIVE_DOCS | Installation, startup, packaging, backup, demo runbooks used for fresh setups | Relativize or use placeholders |
| EXECUTABLE | PowerShell/CMD scripts whose semantics depend on path resolution | Inspect before change; prefer `$PSScriptRoot` / parameters |
| SQL_ARTIFACT | Migration/seed/provisioning SQL or tightly coupled apply scripts | **No checksum-changing edits** without approval; propose only |
| METADATA | Git author email / local MySQL admin account names | Privacy guidance; no history rewrite |

---

## ACTIVE_DOCS remediated in G2 (this change set)

Absolute `<SmartSlot-repo-root>` references replaced with repository-relative guidance in:

- `README.md`
- `docs/INSTALLATION_AND_STARTUP_GUIDE.md`
- `docs/SMARTSLOT_STARTUP_AND_CONFIGURATION_GUIDE.md`
- `docs/FIRST_DEMONSTRATION_RUNBOOK.md`
- `docs/FIRST_DEMONSTRATION_READINESS_CHECKLIST.md`
- `docs/DATABASE_BACKUP_AND_RECOVERY_GUIDE.md` (commands relativized; historical backup filename retained as evidence)
- `docs/RELEASE_PACKAGING_GUIDE.md`
- `docs/REPORTS_TESTING_AND_ACCEPTANCE_CHECKLIST.md`
- `docs/SECURITY_GUIDELINES.md` (repo-root wording; admin account guidance generalized)

---

## EXECUTABLE review (no blind path rewrite)

| Artifact | Finding | Proposal |
|---|---|---|
| `Start-SmartSlot.ps1` | No hardcoded `<user-home>\…` | Keep; already relative / script-root aware |
| `scripts/Assemble-SmartSlotDistribution.ps1` | Defaults `ProjectRoot` from `$PSScriptRoot` parent; `-ProjectRoot` optional | Document relative invoke; avoid requiring absolute path in docs |
| `database/fixtures/feasibility/*.ps1` | Hardcoded project root | Future: derive from `$PSScriptRoot`; **separate approval** |
| `database/provisioning/stage2c_provision.ps1` | Hardcoded `$ProjectRoot` | Future: parameterize; **separate approval** (admin-only; do not run against accepted DB) |
| `database/provisioning/stage2c_apply_v001.cmd` | Hardcoded `MIGRATION=` absolute path | Future: `%~dp0`-relative; **separate approval** |

---

## SQL_ARTIFACT / provisioning (protected — proposal only)

Protected checksums (SHA-256, Phase G2 re-hash):

| File | SHA-256 |
|---|---|
| `database/migrations/V001__initial_schema.sql` | `D38967B686EAAECEDDAAC8F6F8C27A3307F4E5D985AB0EA51DD72429BA5236B8` |
| `database/seeds/00_stage2d_seed_bundle.sql` | `1A00C088DEE43E97D35814024FC9ECECFD5A3D14E2BEC7C05D50F49B38405735` |
| `database/seeds/01_academic_master_data.sql` | `43D78549C6D0C5DBD3E4733F999C529E7F3520C3D5B0449F148DC60751493E33` |
| `database/seeds/02_demo_scheduling_data.sql` | `A3EDF08EAC61FC9AC4A48A575D27B207D2177F62F30690C08435F1FF994C0B16` |

Provisioning markdown/scripts under `database/provisioning/` still contain absolute paths and historical admin login-path names. **Do not modify** these artifacts in G2 without:

1. Explicit approval
2. Checksum re-baseline procedure
3. Confirmation that accepted `smartslot_db` will not be re-provisioned

Recommended future approach: introduce portable wrappers that resolve paths from script location while leaving historical runbooks marked “operator machine archive.”

---

## Local MySQL administrative username

References such as a local administrative account name (historically mentioned as an example never to embed in runtime code) are **account identifiers**, not passwords. Public-facing docs now use generic wording (“local MySQL administrative account”). Do not publish real admin passwords. Runtime application continues to use `'smartslot_app'@'localhost'` only.

---

## Git author email privacy

| Observation | Recommendation |
|---|---|
| Historical commits use `Kashish Maurya <172098907+KashishMaurya04@users.noreply.github.com>` | Do **not** rewrite history |
| Private GitHub repo still exposes email to collaborators with repo access | Prefer GitHub **private email** / `noreply` for **future** commits only, if desired |
| Public portfolio later | Consider GitHub email privacy settings; keep private visibility until screenshots + license decisions clear (Gitleaks 8.30.1 gate completed in G2.1) |

---

## HISTORICAL evidence

Phase implementation reports that cite `<SmartSlot-repo-root>` as the operator Git root remain intentionally unchanged. Relativizing them would falsify historical engineering records.
