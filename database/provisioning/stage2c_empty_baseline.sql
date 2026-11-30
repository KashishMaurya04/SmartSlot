-- Stage 2C — exact empty baseline counts (admin or runtime). No DML.
USE smartslot_db;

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
UNION ALL SELECT 'solver_runs', COUNT(*) FROM solver_runs;
