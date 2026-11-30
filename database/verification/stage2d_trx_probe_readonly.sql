-- Stage 2D read-only transaction-state compatibility probe.
-- No DML. No schema changes. smartslot_db only.
-- NOTE: information_schema.innodb_trx is intentionally omitted.
-- It requires PROCESS and fails for smartslot_app with ERROR 1227.

SELECT VERSION() AS server_version,
       DATABASE() AS db_name,
       CURRENT_USER() AS authenticated_account,
       USER() AS session_account,
       CONNECTION_ID() AS connection_id,
       @@autocommit AS session_autocommit,
       @@session.transaction_isolation AS trx_isolation;

SHOW GRANTS;

SELECT TABLE_NAME
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'smartslot_db'
  AND TABLE_TYPE = 'BASE TABLE'
ORDER BY TABLE_NAME;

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
ORDER BY table_name;

SELECT 'SESSION_LOCALS' AS probe_name,
       @@autocommit AS autocommit,
       CONNECTION_ID() AS connection_id,
       @@session.transaction_isolation AS trx_isolation;
