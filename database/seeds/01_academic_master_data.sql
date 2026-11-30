-- Stage 2D proposed seed: academic master data (fictional).
-- Execute only through the approved Stage 2D transactional runbook.
-- This file intentionally contains no START TRANSACTION / COMMIT.

USE smartslot_db;

-- 1. Academic terms
INSERT INTO academic_terms (academic_year, term_name, start_date, end_date, status)
SELECT src.academic_year, src.term_name, src.start_date, src.end_date, src.status
FROM (
    SELECT '2026-2027' AS academic_year, 'Semester I' AS term_name, '2026-07-15' AS start_date, '2026-12-05' AS end_date, 'ACTIVE' AS status
    UNION ALL
    SELECT '2026-2027', 'Semester II', '2027-01-05', '2027-05-14', 'PLANNED'
) AS src;

-- 2. Departments
INSERT INTO departments (code, name, active)
SELECT src.code, src.name, src.active
FROM (
    SELECT 'MCA' AS code, 'Computer Applications' AS name, 1 AS active
    UNION ALL
    SELECT 'CS', 'Computer Science', 1
    UNION ALL
    SELECT 'IT', 'Information Technology', 1
) AS src;

-- 3. Batches
INSERT INTO batches (department_id, code, name, programme, semester, student_strength, active)
SELECT d.id,
       src.code,
       src.name,
       src.programme,
       src.semester,
       src.student_strength,
       src.active
FROM (
    SELECT 'MCA' AS department_code, 'MCA-S1-A' AS code, 'MCA Semester I - Section A' AS name, 'MCA' AS programme, 1 AS semester, 60 AS student_strength, 1 AS active
    UNION ALL
    SELECT 'MCA', 'MCA-S3-A', 'MCA Semester III - Section A', 'MCA', 3, 55, 1
    UNION ALL
    SELECT 'CS', 'CS-S1-A', 'B.Sc. Computer Science Semester I - Section A', 'B.Sc. Computer Science', 1, 50, 1
    UNION ALL
    SELECT 'CS', 'CS-S3-A', 'B.Sc. Computer Science Semester III - Section A', 'B.Sc. Computer Science', 3, 45, 1
    UNION ALL
    SELECT 'IT', 'IT-S3-A', 'B.Sc. Information Technology Semester III - Section A', 'B.Sc. Information Technology', 3, 50, 1
) AS src
JOIN departments d
  ON d.code = src.department_code;

-- 4. Rooms
INSERT INTO rooms (code, name, room_type, capacity, active)
SELECT src.code, src.name, src.room_type, src.capacity, src.active
FROM (
    SELECT 'CR101' AS code, 'Classroom 101' AS name, 'CLASSROOM' AS room_type, 70 AS capacity, 1 AS active
    UNION ALL
    SELECT 'CR102', 'Classroom 102', 'CLASSROOM', 60, 1
    UNION ALL
    SELECT 'CR103', 'Classroom 103', 'CLASSROOM', 60, 1
    UNION ALL
    SELECT 'CR104', 'Classroom 104', 'CLASSROOM', 50, 1
    UNION ALL
    SELECT 'CR105', 'Classroom 105', 'CLASSROOM', 50, 1
    UNION ALL
    SELECT 'LAB201', 'Computer Laboratory 201', 'LABORATORY', 65, 1
    UNION ALL
    SELECT 'LAB202', 'Computer Laboratory 202', 'LABORATORY', 60, 1
    UNION ALL
    SELECT 'LAB203', 'Computer Laboratory 203', 'LABORATORY', 50, 1
) AS src;

-- 5. Time slots (35 teaching slots; lunch is the 13:00-14:00 gap, not a slot)
INSERT INTO time_slots (weekday, period_number, start_time, end_time, is_teaching_slot, active)
SELECT src.weekday, src.period_number, src.start_time, src.end_time, 1, 1
FROM (
    SELECT 1 AS weekday, 1 AS period_number, '09:00:00' AS start_time, '10:00:00' AS end_time
    UNION ALL SELECT 1, 2, '10:00:00', '11:00:00'
    UNION ALL SELECT 1, 3, '11:00:00', '12:00:00'
    UNION ALL SELECT 1, 4, '12:00:00', '13:00:00'
    UNION ALL SELECT 1, 5, '14:00:00', '15:00:00'
    UNION ALL SELECT 1, 6, '15:00:00', '16:00:00'
    UNION ALL SELECT 1, 7, '16:00:00', '17:00:00'
    UNION ALL SELECT 2, 1, '09:00:00', '10:00:00'
    UNION ALL SELECT 2, 2, '10:00:00', '11:00:00'
    UNION ALL SELECT 2, 3, '11:00:00', '12:00:00'
    UNION ALL SELECT 2, 4, '12:00:00', '13:00:00'
    UNION ALL SELECT 2, 5, '14:00:00', '15:00:00'
    UNION ALL SELECT 2, 6, '15:00:00', '16:00:00'
    UNION ALL SELECT 2, 7, '16:00:00', '17:00:00'
    UNION ALL SELECT 3, 1, '09:00:00', '10:00:00'
    UNION ALL SELECT 3, 2, '10:00:00', '11:00:00'
    UNION ALL SELECT 3, 3, '11:00:00', '12:00:00'
    UNION ALL SELECT 3, 4, '12:00:00', '13:00:00'
    UNION ALL SELECT 3, 5, '14:00:00', '15:00:00'
    UNION ALL SELECT 3, 6, '15:00:00', '16:00:00'
    UNION ALL SELECT 3, 7, '16:00:00', '17:00:00'
    UNION ALL SELECT 4, 1, '09:00:00', '10:00:00'
    UNION ALL SELECT 4, 2, '10:00:00', '11:00:00'
    UNION ALL SELECT 4, 3, '11:00:00', '12:00:00'
    UNION ALL SELECT 4, 4, '12:00:00', '13:00:00'
    UNION ALL SELECT 4, 5, '14:00:00', '15:00:00'
    UNION ALL SELECT 4, 6, '15:00:00', '16:00:00'
    UNION ALL SELECT 4, 7, '16:00:00', '17:00:00'
    UNION ALL SELECT 5, 1, '09:00:00', '10:00:00'
    UNION ALL SELECT 5, 2, '10:00:00', '11:00:00'
    UNION ALL SELECT 5, 3, '11:00:00', '12:00:00'
    UNION ALL SELECT 5, 4, '12:00:00', '13:00:00'
    UNION ALL SELECT 5, 5, '14:00:00', '15:00:00'
    UNION ALL SELECT 5, 6, '15:00:00', '16:00:00'
    UNION ALL SELECT 5, 7, '16:00:00', '17:00:00'
) AS src;
