# SmartSlot — User Manual

**Audience:** Administrator operator for demonstration and academic review
**Scope:** Implemented modules only. Screenshots: use only if captured separately — none are fabricated here.

---

## 1. Starting the application

**Packaged:** `dist\SmartSlot-0.1.0-SNAPSHOT\Start-SmartSlot.ps1`
**Development:** project-root `Start-SmartSlot.ps1`

On first use for a Windows user, open **Database settings…** if prompted, enter JDBC URL / `smartslot_app` credentials, **Test connection**, **Save**.

---

## 2. Login

1. Enter administrator username and password.
2. On success, the authenticated shell opens on the Dashboard.
3. On failure, a user-facing message appears (no raw stack traces).

Do not run `AdminBootstrap` during a demonstration.

---

## 3. Dashboard

Shows live KPIs and navigation into academic and scheduling modules. Confirm database connectivity indicators look healthy before generating timetables.

---

## 4. Academic master data

Modules typically include: Academic Terms, Departments, Faculty, Subjects, Batches, Rooms, Time Slots, Qualifications, Availability, Teaching Requirements.

**Inputs:** Validated forms (codes, capacities, types, term dates).
**Results:** Persisted rows with validation messages on illegal input.
**Demo tip:** Prefer read-mostly browsing; avoid destructive edits.

---

## 5. Timetable generation

1. Open Timetable / Scheduling module.
2. Select working term and algorithm (Greedy or Backtracking).
3. If the term calendar has ended, choose an allowed purpose such as **EXPIRED_TERM_DEMONSTRATION** / planning — do not change term end dates.
4. Start generation; watch progress; cancel if needed.
5. Review completion status, quality score (0–100), and grid previews (batch/faculty/room views as implemented).
6. Save as **DRAFT** when offered — preview alone does not silently write.

**Expected:** COMPLETE or honest PARTIAL/TIMEOUT/CANCELLED — never invent optimality.

---

## 6. Algorithm comparison

Use parallel/sequential comparison UI where available to show Greedy vs Backtracking metrics side by side. State clearly that comparison is empirical for the instance, not a universal ranking.

---

## 7. Saved timetable retrieval

Load drafts **184**, **185**, or **212** (demonstration dataset). Confirm entries render and version/quality labels are coherent.

---

## 8. Conflict analysis and repairs

1. Open Conflict Analysis on a timetable with a clash (or construct a demo clash scenario as trained).
2. Read diagnosed conflicts (e.g., room double-booking).
3. Inspect **ranked repairs** (readable types, destinations; quality may show N/A).
4. **Simulate** a repair (what-if).
5. **Discard** to restore the original — do not claim persistent activation.

---

## 9. Faculty leaves and substitutions

1. Open Leaves / Substitutions.
2. Select leave, date, and source: Operational, Draft simulation, or **Demonstration scenario**.
3. **Eligible demo:** expect ranked substitute with factors (e.g., DEMO-ELIG style fixture).
4. **No-eligible demo:** expect affected session plus rejection reasons.
5. Banner should state demonstration fixtures do not write to the database when in Demonstration mode.

Live leave×draft impact may be zero — that can be legitimate data, not a crash.

---

## 10. Reports & Analytics

1. Open **Reports** from the sidebar (not a placeholder).
2. Select report type, academic term, and saved timetable when required.
3. **Generate preview** (off-EDT). Export CSV / PDF / Print enable only after a valid preview.
4. DRAFT timetables are labeled as drafts — not approved operational schedules.
5. Leave/substitution report states when no operational substitutions exist.

Details: `REPORTS_MODULE_GUIDE.md`.

## 11. Logout and shutdown

Use application logout if provided, then close the main window for normal lifecycle shutdown.

---

## Validation messages (typical)

| Situation | User-facing expectation |
|---|---|
| Incomplete DB config | Guidance to Database settings |
| Wrong password | Authentication failure without hash disclosure |
| Hard constraint clash | Named conflict explanation |
| No substitute | Explicit rejection reasons |
| Expired term generate | Purpose / policy messaging |

---

## Demonstration instructions

Follow `FIRST_DEMONSTRATION_SCRIPT.md` and `FIRST_DEMONSTRATION_READINESS_CHECKLIST.md`. Prefer packaged JAR launch on demo day if operator-accepted.
