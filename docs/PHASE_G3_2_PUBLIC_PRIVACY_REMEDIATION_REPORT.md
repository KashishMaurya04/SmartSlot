# Phase G3.2 — Public GitHub Privacy Remediation Report

**Date:** 2026-12-07
**Scope:** Isolated publication repository prepared for public, source-only GitHub release
**Sanitized publication tip (pre-G3.3 docs commit):** `1918124b4d57f6e1f65fb2c439ff7cc30ddd136e`
**Milestone commits preserved:** 13 development milestones (plus the subsequent public-preparation commit)
**Publication author identity:** `Kashish Maurya` with GitHub `users.noreply.github.com` noreply address (repository-local configuration only)

---

## Purpose

Create a privacy-sanitized publication history suitable for a **public** GitHub repository while preserving:

- Original development milestone order and meaningful commit messages
- Application source functionality
- Accepted demonstration evidence (313 offline tests; historical 44 live IT; 883-row baseline)
- Third-party notices and licenses

The original engineering archive was **not** rewritten in place. Private backup bundles, filter rules, and commit maps remain outside this repository and are not published.

---

## Sanitization method

- Tool: `git-filter-repo` (via Python module)
- Author/committer metadata rewritten to the approved GitHub noreply identity
- Machine-specific project roots replaced with portable placeholders / script-relative resolution
- Local MySQL administrative account name replaced with a generic placeholder in docs/scripts
- Unrelated co-hosted application names generalized where appropriate
- No Java scheduling/business-logic feature changes
- No live database execution as part of sanitization

---

## Follow-on portability correction (working tree → G3.3 commit)

Seed orchestration and operator scripts were updated so invalid angle-bracket path placeholders are not left in executable commands:

- `database/seeds/00_stage2d_seed_bundle.sql` uses repository-relative `SOURCE` paths
- `database/seeds/SEED_RUNBOOK.md` requires starting `mysql` from the repository root
- Feasibility witness scripts and Stage 2C helpers resolve the repo root from `$PSScriptRoot` / `%~dp0`

Seed 00 SHA-256 after portability correction:

`E505C76B40AB3A15009FC22736D4BB1590D2D0D9A3EF324F05079F95F34FC2E7`

V001 and seeds 01/02 content remain unchanged relative to the accepted originals.

---

## Security scanning (Gitleaks 8.30.1)

Reachable sanitized history and working-tree scans reported **16** findings, all classified as **synthetic test-password fixtures** under `src/test` (`generic-api-key`). Scanner exit code **1** (findings present). No genuine credentials identified. No broad allowlist used.

Do not interpret exit code 1 as a failure to classify findings.

---

## Build verification

After storage recovery on the operator machine, `mvn clean verify` in the publication repository completed with:

- Tests run: **313**
- Failures: **0**
- Errors: **0**
- Skipped: **0**
- BUILD SUCCESS
- Exit code **0**

Live database integration tests were not re-run; the previously accepted 44 live IT results remain historical evidence.

---

## Copyright and licensing

- No open-source license was automatically assigned to SmartSlot application source
- Proprietary copyright proposal remains for owner approval (`COPYRIGHT_AND_LICENSE_PROPOSAL.md`)
- Third-party notices preserved (`THIRD_PARTY_NOTICES.md`, embedded DejaVu license)
- Shaded JAR / distribution ZIP redistribution remains deferred (MySQL Connector/J binary terms unresolved)

---

## Publication posture

| Item | Status |
|---|---|
| Visibility target | Public |
| Content | Source-only (no `dist/`, backups, evidence, DPAPI, `.env`) |
| Screenshots | Deferred; no nonexistent image embeds |
| Remotes / tags at remediation time | None |
| History rewrite of original archive | Not performed |

---

## Future development sync

1. Treat the original archive as historical until the owner transitions.
2. After the first successful public push, develop from the publication/GitHub history.
3. Do not re-merge unsanitized original history into the public line.
4. Keep noreply author email for future commits.
