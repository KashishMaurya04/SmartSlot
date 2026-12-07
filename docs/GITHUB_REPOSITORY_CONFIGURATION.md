# GitHub Repository Configuration — Public Source Publication

**Status:** Configuration guide for the **public** SmartSlot GitHub repository
**Owner:** KashishMaurya04
**Repository:** SmartSlot
**Remote (when authorized):** `https://github.com/KashishMaurya04/SmartSlot.git`

---

## Repository settings

| Setting | Value |
|---|---|
| Name | `SmartSlot` |
| Short description | Explainable academic timetable scheduling engine in Java 21 (Swing, MySQL, constraint-based solvers) |
| Visibility | **Public** |
| Default branch | `main` |
| Topics | `java`, `java-21`, `swing`, `mysql`, `jdbc`, `maven`, `timetable`, `scheduling`, `constraint-satisfaction`, `desktop-application`, `academic-project`, `junit5` |
| README | Repository root `README.md` |
| License file | Deferred pending `COPYRIGHT_AND_LICENSE_PROPOSAL.md` owner approval (do **not** auto-select an OSS license template) |
| Publication content | **Source-only**: source, tests, docs, approved synthetic DB scripts — **not** shaded JARs, dist ZIPs, backups, `_evidence/`, DPAPI blobs, or local secrets |

---

## Suggested version tag (after push approval)

| Field | Proposed value |
|---|---|
| Tag | `v0.1.0-phase8-demo` |
| Release title | SmartSlot 0.1.0 — Phase 8 Academic Demonstration |

### Draft release notes

```markdown
## SmartSlot 0.1.0 — Phase 8 Academic Demonstration

Public academic source release of SmartSlot, an explainable Java 21
desktop scheduling engine (Swing + MySQL).

### Highlights
- Greedy and bounded Backtracking timetable generation
- Independent validation, conflict explanation, ranked what-if repairs
- Leave/substitute analysis and six analytical report types (CSV/PDF/print)
- DPAPI-protected local database credential store (Windows)
- Accepted verification: 313 offline + 44 managed live tests; 16-table schema

### Notes
- Demonstration results are historical evidence, not universal guarantees.
- Application source is proprietary pending author license approval.
- Review THIRD_PARTY_NOTICES.md before redistributing shaded binaries
  (MySQL Connector/J terms).
- Publication history is privacy-sanitized; original engineering archive is separate.
```

---

## Assets deferred

- Screenshot gallery under `docs/screenshots/` (after first public push)
- Owner-approved root `LICENSE` / `COPYRIGHT` file
- Future binary packaging (Connector/J redistribution remains open)
