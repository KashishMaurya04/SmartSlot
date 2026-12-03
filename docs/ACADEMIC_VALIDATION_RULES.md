# Academic Validation Rules (Phase 4)

Enforced in services (not UI-only). Database UNIQUE/CHECK remain final authority.

| Entity | Key rules |
|---|---|
| Term | year+name unique; start≤end; statuses PLANNED/ACTIVE/CLOSED; app enforces at most one ACTIVE; CLOSED read-only |
| Department | unique code; block deactivate with active faculty/subjects/batches |
| Faculty | unique code; active dept for active faculty; email optional; `max_weekly_periods` NULL = unlimited; block deactivate with active assigned requirements |
| Subject | unique (dept, code); THEORY/PRACTICAL; block deactivate with active requirements |
| Batch | unique (dept, code); semester 1–10; strength >0; room capacity = readiness warning |
| Room | unique code; CLASSROOM/LABORATORY; capacity >0; block deactivate if timetable entries exist |
| Time slot | weekday 1–5; period 1–12; start&lt;end; unique (weekday,period); active overlap half-open `[start,end)` |
| Qualification | unique (faculty,subject); remove blocked if mandatory assignment exists |
| Availability | missing = unavailable; save = targeted insert/update |
| Teaching requirement | sessions 1–10; periods/session 1–4; priority 1–10; unique (term,batch,subject); assigned faculty must be qualified; NULL = flexible |
