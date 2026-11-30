-- Stage 2C — post-recovery verification (read-only / metadata). SOURCE-safe.
-- Run as local_mysql_admin after successful recovery. No DDL. UNRELATED_COHOSTED_APP untouched.
-- Semicolon terminators only (no \G).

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

SELECT TABLE_NAME AS table_name,
       ENGINE AS storage_engine,
       TABLE_COLLATION AS table_collation
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_SCHEMA = 'smartslot_db'
  AND TABLE_TYPE = 'BASE TABLE'
ORDER BY TABLE_NAME;

SELECT TABLE_NAME AS approved_name_present
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_SCHEMA = 'smartslot_db'
  AND TABLE_TYPE = 'BASE TABLE'
  AND TABLE_NAME IN (
      'users','academic_terms','departments','batches','faculty','subjects',
      'faculty_subjects','rooms','time_slots','faculty_availability',
      'teaching_requirements','timetables','timetable_entries','faculty_leaves',
      'substitutions','solver_runs'
  )
ORDER BY TABLE_NAME;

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
    UNION ALL SELECT 'timetables', COUNT(*) FROM smartslot_db.timetables
    UNION ALL SELECT 'timetable_entries', COUNT(*) FROM smartslot_db.timetable_entries
    UNION ALL SELECT 'faculty_leaves', COUNT(*) FROM smartslot_db.faculty_leaves
    UNION ALL SELECT 'substitutions', COUNT(*) FROM smartslot_db.substitutions
    UNION ALL SELECT 'solver_runs', COUNT(*) FROM smartslot_db.solver_runs
) AS tbl
ORDER BY tbl.table_name;

SHOW CREATE TABLE smartslot_db.timetables;
SHOW CREATE TABLE smartslot_db.timetable_entries;
SHOW CREATE TABLE smartslot_db.faculty_leaves;
SHOW CREATE TABLE smartslot_db.substitutions;
SHOW CREATE TABLE smartslot_db.solver_runs;

SELECT TABLE_NAME AS table_name,
       CONSTRAINT_NAME AS constraint_name,
       CONSTRAINT_TYPE AS constraint_type
FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
WHERE TABLE_SCHEMA = 'smartslot_db'
ORDER BY TABLE_NAME, CONSTRAINT_TYPE, CONSTRAINT_NAME;

SELECT TABLE_NAME AS table_name,
       INDEX_NAME AS index_name,
       NON_UNIQUE AS non_unique,
       GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX SEPARATOR ',') AS index_columns
FROM INFORMATION_SCHEMA.STATISTICS
WHERE TABLE_SCHEMA = 'smartslot_db'
GROUP BY TABLE_NAME, INDEX_NAME, NON_UNIQUE
ORDER BY TABLE_NAME, INDEX_NAME;
