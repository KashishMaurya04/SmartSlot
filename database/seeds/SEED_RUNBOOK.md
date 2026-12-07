# Stage 2D Seed Runbook

## Status

**Stage 2D seed execution completed and committed (2026-11-30).**
Actual committed total: **687** records in `smartslot_db`.
This runbook remains the audit trail for how the controlled dual-session seed was executed. Do **not** re-run seed scripts against the committed database without separate authorization.

## Seed artifacts

- `database/seeds/00_stage2d_seed_bundle.sql` (optional nested-SOURCE wrapper; not preferred)
- `database/seeds/01_academic_master_data.sql`
- `database/seeds/02_demo_scheduling_data.sql`
- `database/verification/04_seed_data_integrity_checks.sql`

## Important limitations

- These SQL scripts are **not** an automatically enforced assertion framework.
- The mysql client does **not** automatically roll back an entire transaction after every statement error.
- A displayed `pass_flag` or `violation_count` result is informational until the operator reviews it and chooses `COMMIT` or `ROLLBACK`.
- Nested `SOURCE` can be fragile. The **approved** procedure uses sequential `SOURCE` in one interactive Session A.
- `information_schema.innodb_trx` requires `PROCESS` and is **not** usable by `smartslot_app` (`ERROR 1227`). Do not grant `PROCESS`.
- Client `status` / `\s` reports connection/server metadata only. It does **not** reliably report active transaction state.
- Optional client prompt marker `\T` may show `*` inside a transaction block, but this is a client hint only and is **not** sufficient alone.
- `@@autocommit = 0` alone does **not** prove an active transaction exists.

## Approved transaction verification mechanism

Use all of the following together:

1. Session A controls: `SET SESSION autocommit = 0`, `START TRANSACTION`, unchanged `CONNECTION_ID()`, no implicit-commit statements.
2. Session A assertions: `04_seed_data_integrity_checks.sql` A01–A08 all pass.
3. Independent Session B visibility: while Session A remains uncommitted, Session B (autocommit=1, fresh reads) must still see `COUNT(*) = 0` on all 16 tables.

Independent visibility is evidence of uncommitted changes. It is not a server transaction-state variable.

## Secure authentication

### Session A (seed writer)

```powershell
mysql --skip-reconnect -u smartslot_app -p --host=127.0.0.1 --port=3306 --database=smartslot_db
```

### Session B (independent observer; open only when needed)

```powershell
mysql --skip-reconnect -u smartslot_app -p --host=127.0.0.1 --port=3306 --database=smartslot_db
```

Enter passwords privately at the native prompt. Do not store or paste them in chat. Do not use `local_mysql_admin`.

## Empty-baseline rule

Seed execution is designed for the verified empty baseline only.
If any target table already contains rows: stop, report counts, and do not reseed.

## Approved sequential transactional procedure

### A. Session A private runtime authentication

```powershell
mysql --skip-reconnect -u smartslot_app -p --host=127.0.0.1 --port=3306 --database=smartslot_db
```

### B. Session A read-only identity and empty-baseline verification

```sql
SELECT DATABASE() AS db_name, CURRENT_USER() AS current_user, USER() AS session_user, CONNECTION_ID() AS connection_id;
SHOW GRANTS;
SHOW TABLES;

SELECT table_name, row_count
FROM (
  SELECT 'users' AS table_name, COUNT(*) AS row_count FROM users
  UNION ALL SELECT 'academic_terms', COUNT(*) FROM academic_terms
  UNION ALL SELECT 'departments', COUNT(*) FROM departments
  UNION ALL SELECT 'batches', COUNT(*) FROM batches
  UNION ALL SELECT 'faculty', COUNT(*) FROM faculty
  UNION ALL SELECT 'subjects', COUNT(*) FROM subjects
  UNION ALL SELECT 'faculty_subjects', COUNT(*) FROM faculty_subjects
  UNION ALL SELECT 'rooms', COUNT(*) FROM rooms
  UNION ALL SELECT 'time_slots', COUNT(*) FROM time_slots
  UNION ALL SELECT 'faculty_availability', COUNT(*) FROM faculty_availability
  UNION ALL SELECT 'teaching_requirements', COUNT(*) FROM teaching_requirements
  UNION ALL SELECT 'timetables', COUNT(*) FROM timetables
  UNION ALL SELECT 'timetable_entries', COUNT(*) FROM timetable_entries
  UNION ALL SELECT 'faculty_leaves', COUNT(*) FROM faculty_leaves
  UNION ALL SELECT 'substitutions', COUNT(*) FROM substitutions
  UNION ALL SELECT 'solver_runs', COUNT(*) FROM solver_runs
) AS counts
ORDER BY table_name;
```

Optional client status/prompt checks (informational only):

```sql
status
prompt SmartSlot-A [\d] \T>
```

Proceed only when:

- `DATABASE() = smartslot_db`
- `CURRENT_USER()` is `smartslot_app@localhost`
- grants are DML-only on `smartslot_db.*`
- exactly 16 expected tables exist
- every `COUNT(*) = 0`
- no concurrent SmartSlot writer is active

### C. Session A start and execute the approved seed transaction

**Working directory:** start the `mysql` client from the SmartSlot **repository root** so relative `SOURCE` paths resolve. Example (PowerShell):

```powershell
cd <path-to-SmartSlot-repo-root>
mysql --skip-reconnect -u smartslot_app -p --host=127.0.0.1 --port=3306 --database=smartslot_db
```

```sql
SET SESSION autocommit = 0;
START TRANSACTION;
SOURCE database/seeds/01_academic_master_data.sql;
SOURCE database/seeds/02_demo_scheduling_data.sql;
```

Do **not** issue `COMMIT` yet.
Do **not** set `autocommit = 1` while changes remain uncommitted.
Do **not** use the nested bundle wrapper for the approved path.

### D. Session A mandatory pre-commit verification

```sql
SOURCE database/verification/04_seed_data_integrity_checks.sql;
SELECT @@autocommit AS session_autocommit, CONNECTION_ID() AS connection_id;
```

Review every assertion result set. Especially confirm:

- every A01–A08 `pass_flag = 1`
- every `violation_count = 0`
- total inserted academic records = 687
- available/unavailable availability split = 480 / 45
- weekly demand = 63 occupied periods (53 classroom + 10 laboratory)
- operational tables remain empty
- `session_autocommit = 0`
- `CONNECTION_ID()` unchanged from the preflight value

### E. Session B independent visibility verification

In a **separate** `smartslot_app` session with `autocommit = 1` and no retained transaction:

```sql
SELECT DATABASE() AS db_name, CURRENT_USER() AS current_user, CONNECTION_ID() AS observer_connection_id, @@autocommit AS session_autocommit;

SELECT table_name, row_count
FROM (
  SELECT 'users' AS table_name, COUNT(*) AS row_count FROM users
  UNION ALL SELECT 'academic_terms', COUNT(*) FROM academic_terms
  UNION ALL SELECT 'departments', COUNT(*) FROM departments
  UNION ALL SELECT 'batches', COUNT(*) FROM batches
  UNION ALL SELECT 'faculty', COUNT(*) FROM faculty
  UNION ALL SELECT 'subjects', COUNT(*) FROM subjects
  UNION ALL SELECT 'faculty_subjects', COUNT(*) FROM faculty_subjects
  UNION ALL SELECT 'rooms', COUNT(*) FROM rooms
  UNION ALL SELECT 'time_slots', COUNT(*) FROM time_slots
  UNION ALL SELECT 'faculty_availability', COUNT(*) FROM faculty_availability
  UNION ALL SELECT 'teaching_requirements', COUNT(*) FROM teaching_requirements
  UNION ALL SELECT 'timetables', COUNT(*) FROM timetables
  UNION ALL SELECT 'timetable_entries', COUNT(*) FROM timetable_entries
  UNION ALL SELECT 'faculty_leaves', COUNT(*) FROM faculty_leaves
  UNION ALL SELECT 'substitutions', COUNT(*) FROM substitutions
  UNION ALL SELECT 'solver_runs', COUNT(*) FROM solver_runs
) AS counts
ORDER BY table_name;
```

Expected while Session A is still uncommitted:

- Session A: exactly 687 seeded academic rows and A01–A08 pass
- Session B: every table still `0`

If Session B sees any non-zero counts before COMMIT: stop, treat the change as already durable, do not assume `ROLLBACK` can undo it, and report the incident.

Keep Session A open for Gate 2D-A2 review. Share non-secret assertion and observer results.

### F. Explicit COMMIT or ROLLBACK (requires separate Gate 2D-A2 approval)

COMMIT is permitted only when all of the following are true:

1. No SQL execution errors or unresolved warnings occurred in Session A.
2. Every mandatory A01–A08 assertion `pass_flag = 1`.
3. Every mandatory `violation_count = 0`.
4. Operational tables remain empty in Session A.
5. Session A `@@autocommit = 0` and `CONNECTION_ID()` unchanged.
6. Session B still sees all 16 tables empty.
7. Explicit final human approval has been given for COMMIT.

If approved:

```sql
COMMIT;
```

Otherwise, in Session A:

```sql
ROLLBACK;
```

### G. Post-commit verification

Session A and Session B both re-run the 16-table counts and Session A re-sources `04_seed_data_integrity_checks.sql`.

After a successful COMMIT, expect both sessions to see the approved 687-record dataset.

## Failure and rollback procedure

If any SQL statement fails, any mandatory assertion fails, Session B sees premature visibility, connection identity changes, or transaction state cannot be established:

1. In Session A execute `ROLLBACK;` unless Session B already observed durable rows.
2. Stop.
3. Re-check identity and all 16 table counts from Session A and Session B.
4. Do not rerun automatically.
5. Report the exact failure before any further attempt.

If Session A connection is lost before COMMIT:

1. Reconnect privately as `smartslot_app`.
2. Inspect all 16 table counts.
3. Decide next action only after observing the recovered database state.
4. Do not assume the previous transaction was committed or rolled back without evidence.

## Forbidden actions

- No `INSERT IGNORE`
- No `REPLACE INTO`
- No `ON DUPLICATE KEY UPDATE`
- No `TRUNCATE`
- No `DROP`
- No schema changes
- No credential changes
- No UNRELATED_COHOSTED_APP access
- No automatic COMMIT
- No `local_mysql_admin` for routine seed insertion
- No `PROCESS` or other privilege grants
