# Proposed GitHub Repository Configuration — Phase G2

**Status:** Proposal only — do **not** create the remote, configure GitHub, push, or tag without explicit approval
**Phase:** G2 / G3 gate

---

## Repository settings

| Setting | Proposed value |
|---|---|
| Name | `SmartSlot` |
| Short description | Explainable academic timetable scheduling engine in Java 21 (Swing, MySQL, constraint-based solvers) |
| Visibility | **Private** |
| Default branch | `main` |
| Topics | `java`, `java-21`, `swing`, `mysql`, `jdbc`, `maven`, `timetable`, `scheduling`, `constraint-satisfaction`, `desktop-application`, `academic-project`, `junit5` |
| README | Repository root `README.md` |
| License file | Deferred pending `COPYRIGHT_AND_LICENSE_PROPOSAL.md` approval (do not auto-select an OSS license template) |
| First publication content | **Source-only**: source, tests, docs, approved synthetic DB scripts — **not** shaded JARs, dist ZIPs, backups, `_evidence/`, DPAPI blobs, or local secrets |

---

## Suggested first version tag (after approval)

| Field | Proposed value |
|---|---|
| Tag | `v0.1.0-phase8-demo` |
| Target commit | Release lineage including `99c5ce6` / current `main` tip after approved G2 docs commit |
| Release title | SmartSlot 0.1.0 — Phase 8 Academic Demonstration |
| Release notes (draft) | See below |

### Draft release notes

```markdown
## SmartSlot 0.1.0 — Phase 8 Academic Demonstration

Private academic demonstration release of SmartSlot, an explainable Java 21
desktop scheduling engine (Swing + MySQL).

### Highlights
- Greedy and bounded Backtracking timetable generation
- Independent validation, conflict explanation, ranked what-if repairs
- Leave/substitute analysis and six analytical report types (CSV/PDF/print)
- DPAPI-protected local database credential store (Windows)
- Accepted verification: 313 offline + 44 managed live tests; 16-table schema

### Notes
- Demonstration results (e.g., 58 sessions / 63 periods / 0 hard conflicts on
  the accepted dataset) are historical evidence, not universal guarantees.
- Application source is proprietary pending author license approval.
- Review THIRD_PARTY_NOTICES.md before redistributing shaded binaries
  (MySQL Connector/J terms).
```

---

## Remote configuration (do not execute yet)

When Phase G3 is approved:

1. Create the private GitHub repository with the settings above.
2. Add remote: `git remote add origin <github-url>`
3. Push only `main` after G2 commit approval and final redacted security scan.
4. Create the annotated tag and GitHub Release only after author confirmation.

---

## Assets still pending / deferred

- Screenshot gallery under `docs/screenshots/` (deferred until after first private push)
- Author-approved copyright/LICENSE file (proposal retained for owner review)
- Gitleaks scan evidence under `_evidence/` (gitignored; completed for G2.1 locally)
- Future binary/release packaging remains separate; MySQL Connector/J redistribution stays open for shaded JARs only
