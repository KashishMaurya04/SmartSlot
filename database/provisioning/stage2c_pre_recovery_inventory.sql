-- Stage 2C — immediate pre-recovery inventory (read-only). SOURCE-safe.
-- Confirm 11 tables present, 5 targets absent, all counts zero. No DDL.

USE smartslot_db;

SELECT VERSION() AS server_version,
       USER() AS connection_identity,
       CURRENT_USER() AS authenticated_account,
       @@port AS server_port,
       DATABASE() AS current_database;

SELECT COUNT(*) AS base_table_count
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_SCHEMA = 'smartslot_db'
  AND TABLE_TYPE = 'BASE TABLE';

SELECT TABLE_NAME AS table_name
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_SCHEMA = 'smartslot_db'
  AND TABLE_TYPE = 'BASE TABLE'
ORDER BY TABLE_NAME;

SELECT CASE WHEN EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.TABLES
    WHERE TABLE_SCHEMA = 'smartslot_db' AND TABLE_NAME = 'timetables'
) THEN 'PRESENT' ELSE 'ABSENT' END AS timetables_status,
CASE WHEN EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.TABLES
    WHERE TABLE_SCHEMA = 'smartslot_db' AND TABLE_NAME = 'timetable_entries'
) THEN 'PRESENT' ELSE 'ABSENT' END AS timetable_entries_status,
CASE WHEN EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.TABLES
    WHERE TABLE_SCHEMA = 'smartslot_db' AND TABLE_NAME = 'faculty_leaves'
) THEN 'PRESENT' ELSE 'ABSENT' END AS faculty_leaves_status,
CASE WHEN EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.TABLES
    WHERE TABLE_SCHEMA = 'smartslot_db' AND TABLE_NAME = 'substitutions'
) THEN 'PRESENT' ELSE 'ABSENT' END AS substitutions_status,
CASE WHEN EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.TABLES
    WHERE TABLE_SCHEMA = 'smartslot_db' AND TABLE_NAME = 'solver_runs'
) THEN 'PRESENT' ELSE 'ABSENT' END AS solver_runs_status;

SELECT tbl.table_name, tbl.row_count
FROM (
    SELECT 'users' AS table_name, COUNT(*) AS row_count FROM smartslot_db.users
    UNION ALL SELECT 'academic_terms', COUNT(*) FROM smartslot_db.academic_terms
    UNION ALL SELECT 'departments', COUNT(*) FROM smartslot_db.departments
    UNION ALL SELECT 'batches', COUNT(*) FROM smartslot_db.batches
    UNION ALL SELECT 'faculty', COUNT(*) FROM smartslot_db.faculty
    UNION ALL SELECT 'subjects', COUNT(*) FROM smartslot_db.subjects
    UNION ALL SELECT 'faculty_subjects', COUNT(*) FROM smartslot_db.faculty_subjects
    UNION ALL SELECT 'rooms', COUNT(*) FROM smartslot_db.rooms
    UNION ALL SELECT 'time_slots', COUNT(*) FROM smartslot_db.time_slots
    UNION ALL SELECT 'faculty_availability', COUNT(*) FROM smartslot_db.faculty_availability
    UNION ALL SELECT 'teaching_requirements', COUNT(*) FROM smartslot_db.teaching_requirements
) AS tbl
ORDER BY tbl.table_name;
