-- Stage 2D proposed seed: faculty, subjects, qualifications, availability,
-- teaching requirements, and sample faculty leaves.
-- Execute only through the approved Stage 2D transactional runbook.
-- This file intentionally contains no START TRANSACTION / COMMIT.

USE smartslot_db;

-- 1. Faculty
INSERT INTO faculty (department_id, faculty_code, full_name, email, max_weekly_periods, active)
SELECT d.id,
       src.faculty_code,
       src.full_name,
       src.email,
       src.max_weekly_periods,
       1 AS active
FROM (
    SELECT 'MCA' AS department_code, 'FAC001' AS faculty_code, 'Asha Kulkarni' AS full_name, 'asha.kulkarni@example.com' AS email, 18 AS max_weekly_periods
    UNION ALL SELECT 'MCA', 'FAC002', 'Ravi Sharma', 'ravi.sharma@example.com', 20
    UNION ALL SELECT 'MCA', 'FAC003', 'Neha Patil', 'neha.patil@example.com', 18
    UNION ALL SELECT 'MCA', 'FAC004', 'Vikram Iyer', 'vikram.iyer@example.com', 16
    UNION ALL SELECT 'MCA', 'FAC005', 'Meera Nair', 'meera.nair@example.com', 18
    UNION ALL SELECT 'MCA', 'FAC006', 'Sanjay Desai', 'sanjay.desai@example.com', 20
    UNION ALL SELECT 'CS', 'FAC007', 'Priya Verma', 'priya.verma@example.com', 18
    UNION ALL SELECT 'CS', 'FAC008', 'Arjun Menon', 'arjun.menon@example.com', 16
    UNION ALL SELECT 'CS', 'FAC009', 'Kavita Rao', 'kavita.rao@example.com', 20
    UNION ALL SELECT 'CS', 'FAC010', 'Rohit Gupta', 'rohit.gupta@example.com', 18
    UNION ALL SELECT 'CS', 'FAC011', 'Deepa Krishnan', 'deepa.krishnan@example.com', 16
    UNION ALL SELECT 'IT', 'FAC012', 'Anita Joshi', 'anita.joshi@example.com', 18
    UNION ALL SELECT 'IT', 'FAC013', 'Farhan Ali', 'farhan.ali@example.com', 20
    UNION ALL SELECT 'IT', 'FAC014', 'Sneha Menon', 'sneha.menon@example.com', 16
    UNION ALL SELECT 'IT', 'FAC015', 'Kiran Bhat', 'kiran.bhat@example.com', 18
) AS src
JOIN departments d
  ON d.code = src.department_code;

-- 2. Subjects
INSERT INTO subjects (department_id, code, name, classification, active)
SELECT d.id,
       src.code,
       src.name,
       src.classification,
       1 AS active
FROM (
    SELECT 'MCA' AS department_code, 'MCA-JAVA' AS code, 'Java Programming' AS name, 'THEORY' AS classification
    UNION ALL SELECT 'MCA', 'MCA-JAVA-LAB', 'Java Programming Laboratory', 'PRACTICAL'
    UNION ALL SELECT 'MCA', 'MCA-DBMS', 'Database Management Systems', 'THEORY'
    UNION ALL SELECT 'MCA', 'MCA-DBMS-LAB', 'Database Management Laboratory', 'PRACTICAL'
    UNION ALL SELECT 'CS', 'CS-WEB', 'Web Technology', 'THEORY'
    UNION ALL SELECT 'CS', 'CS-WEB-LAB', 'Web Technology Laboratory', 'PRACTICAL'
    UNION ALL SELECT 'MCA', 'MCA-PYTHON', 'Python Programming', 'THEORY'
    UNION ALL SELECT 'MCA', 'MCA-PYTHON-LAB', 'Python Programming Laboratory', 'PRACTICAL'
    UNION ALL SELECT 'CS', 'CS-DSA', 'Data Structures and Algorithms', 'THEORY'
    UNION ALL SELECT 'CS', 'CS-DSA-LAB', 'Data Structures Laboratory', 'PRACTICAL'
    UNION ALL SELECT 'CS', 'CS-OS', 'Operating Systems', 'THEORY'
    UNION ALL SELECT 'CS', 'CS-NET', 'Computer Networks', 'THEORY'
    UNION ALL SELECT 'MCA', 'MCA-SE', 'Software Engineering', 'THEORY'
    UNION ALL SELECT 'MCA', 'MCA-STAT', 'Business Statistics', 'THEORY'
    UNION ALL SELECT 'IT', 'IT-DA', 'Data Analytics', 'THEORY'
    UNION ALL SELECT 'IT', 'IT-AI', 'Artificial Intelligence', 'THEORY'
    UNION ALL SELECT 'IT', 'IT-CLOUD', 'Cloud Computing', 'THEORY'
) AS src
JOIN departments d
  ON d.code = src.department_code;

-- 3. Faculty-subject qualifications (47 mappings)
INSERT INTO faculty_subjects (faculty_id, subject_id)
SELECT f.id, s.id
FROM (
    SELECT 'FAC001' AS faculty_code, 'MCA-JAVA' AS subject_code
    UNION ALL SELECT 'FAC001', 'MCA-JAVA-LAB'
    UNION ALL SELECT 'FAC001', 'MCA-SE'
    UNION ALL SELECT 'FAC002', 'MCA-DBMS'
    UNION ALL SELECT 'FAC002', 'MCA-DBMS-LAB'
    UNION ALL SELECT 'FAC002', 'IT-DA'
    UNION ALL SELECT 'FAC003', 'CS-WEB'
    UNION ALL SELECT 'FAC003', 'CS-WEB-LAB'
    UNION ALL SELECT 'FAC003', 'MCA-JAVA'
    UNION ALL SELECT 'FAC004', 'MCA-DBMS'
    UNION ALL SELECT 'FAC004', 'CS-NET'
    UNION ALL SELECT 'FAC004', 'CS-OS'
    UNION ALL SELECT 'FAC005', 'MCA-PYTHON'
    UNION ALL SELECT 'FAC005', 'MCA-PYTHON-LAB'
    UNION ALL SELECT 'FAC005', 'MCA-STAT'
    UNION ALL SELECT 'FAC006', 'MCA-SE'
    UNION ALL SELECT 'FAC006', 'CS-WEB'
    UNION ALL SELECT 'FAC006', 'MCA-DBMS'
    UNION ALL SELECT 'FAC007', 'CS-DSA'
    UNION ALL SELECT 'FAC007', 'CS-DSA-LAB'
    UNION ALL SELECT 'FAC007', 'MCA-JAVA'
    UNION ALL SELECT 'FAC008', 'MCA-PYTHON'
    UNION ALL SELECT 'FAC008', 'MCA-PYTHON-LAB'
    UNION ALL SELECT 'FAC008', 'MCA-DBMS'
    UNION ALL SELECT 'FAC008', 'MCA-DBMS-LAB'
    UNION ALL SELECT 'FAC009', 'CS-OS'
    UNION ALL SELECT 'FAC009', 'CS-DSA'
    UNION ALL SELECT 'FAC009', 'CS-NET'
    UNION ALL SELECT 'FAC010', 'CS-NET'
    UNION ALL SELECT 'FAC010', 'IT-CLOUD'
    UNION ALL SELECT 'FAC010', 'IT-DA'
    UNION ALL SELECT 'FAC011', 'CS-WEB'
    UNION ALL SELECT 'FAC011', 'CS-WEB-LAB'
    UNION ALL SELECT 'FAC011', 'IT-AI'
    UNION ALL SELECT 'FAC012', 'MCA-STAT'
    UNION ALL SELECT 'FAC012', 'IT-DA'
    UNION ALL SELECT 'FAC013', 'MCA-JAVA'
    UNION ALL SELECT 'FAC013', 'MCA-JAVA-LAB'
    UNION ALL SELECT 'FAC013', 'CS-DSA'
    UNION ALL SELECT 'FAC013', 'CS-DSA-LAB'
    UNION ALL SELECT 'FAC014', 'IT-AI'
    UNION ALL SELECT 'FAC014', 'IT-CLOUD'
    UNION ALL SELECT 'FAC014', 'CS-OS'
    UNION ALL SELECT 'FAC015', 'IT-CLOUD'
    UNION ALL SELECT 'FAC015', 'IT-DA'
    UNION ALL SELECT 'FAC015', 'IT-AI'
    UNION ALL SELECT 'FAC015', 'CS-NET'
) AS src
JOIN faculty f
  ON f.faculty_code = src.faculty_code
JOIN subjects s
  ON s.code = src.subject_code;

-- 4. Faculty availability (15 faculty x 35 slots = 525 rows for ACTIVE term)
INSERT INTO faculty_availability (academic_term_id, faculty_id, time_slot_id, is_available)
SELECT t.id,
       f.id,
       ts.id,
       CASE WHEN ex.faculty_code IS NULL THEN 1 ELSE 0 END AS is_available
FROM academic_terms t
CROSS JOIN faculty f
CROSS JOIN time_slots ts
LEFT JOIN (
    SELECT 'FAC001' AS faculty_code, 2 AS weekday, 6 AS period_number
    UNION ALL SELECT 'FAC001', 4, 6
    UNION ALL SELECT 'FAC001', 5, 7
    UNION ALL SELECT 'FAC002', 1, 7
    UNION ALL SELECT 'FAC002', 3, 7
    UNION ALL SELECT 'FAC002', 5, 5
    UNION ALL SELECT 'FAC003', 2, 1
    UNION ALL SELECT 'FAC003', 4, 1
    UNION ALL SELECT 'FAC003', 5, 7
    UNION ALL SELECT 'FAC004', 2, 2
    UNION ALL SELECT 'FAC004', 3, 2
    UNION ALL SELECT 'FAC004', 5, 2
    UNION ALL SELECT 'FAC005', 1, 1
    UNION ALL SELECT 'FAC005', 3, 1
    UNION ALL SELECT 'FAC005', 4, 7
    UNION ALL SELECT 'FAC006', 2, 1
    UNION ALL SELECT 'FAC006', 3, 7
    UNION ALL SELECT 'FAC006', 5, 1
    UNION ALL SELECT 'FAC007', 1, 7
    UNION ALL SELECT 'FAC007', 4, 6
    UNION ALL SELECT 'FAC007', 5, 5
    UNION ALL SELECT 'FAC008', 3, 1
    UNION ALL SELECT 'FAC008', 4, 1
    UNION ALL SELECT 'FAC008', 5, 1
    UNION ALL SELECT 'FAC009', 2, 5
    UNION ALL SELECT 'FAC009', 4, 5
    UNION ALL SELECT 'FAC009', 5, 7
    UNION ALL SELECT 'FAC010', 1, 1
    UNION ALL SELECT 'FAC010', 3, 1
    UNION ALL SELECT 'FAC010', 5, 1
    UNION ALL SELECT 'FAC011', 2, 7
    UNION ALL SELECT 'FAC011', 4, 7
    UNION ALL SELECT 'FAC011', 5, 7
    UNION ALL SELECT 'FAC012', 1, 7
    UNION ALL SELECT 'FAC012', 2, 7
    UNION ALL SELECT 'FAC012', 3, 7
    UNION ALL SELECT 'FAC013', 2, 1
    UNION ALL SELECT 'FAC013', 4, 1
    UNION ALL SELECT 'FAC013', 5, 7
    UNION ALL SELECT 'FAC014', 1, 1
    UNION ALL SELECT 'FAC014', 1, 2
    UNION ALL SELECT 'FAC014', 3, 1
    UNION ALL SELECT 'FAC015', 2, 7
    UNION ALL SELECT 'FAC015', 4, 7
    UNION ALL SELECT 'FAC015', 5, 7
) AS ex
  ON ex.faculty_code = f.faculty_code
 AND ex.weekday = ts.weekday
 AND ex.period_number = ts.period_number
WHERE t.academic_year = '2026-2027'
  AND t.term_name = 'Semester I';

-- 5. Teaching requirements (25 rows; active term only)
INSERT INTO teaching_requirements (
    academic_term_id,
    batch_id,
    subject_id,
    assigned_faculty_id,
    sessions_per_week,
    periods_per_session,
    required_room_type,
    priority,
    active
)
SELECT t.id,
       b.id,
       s.id,
       af.id,
       src.sessions_per_week,
       src.periods_per_session,
       src.required_room_type,
       src.priority,
       1 AS active
FROM (
    SELECT 'MCA-S1-A' AS batch_code, 'MCA-JAVA' AS subject_code, 'FAC001' AS assigned_faculty_code, 3 AS sessions_per_week, 1 AS periods_per_session, 'CLASSROOM' AS required_room_type, 8 AS priority
    UNION ALL SELECT 'MCA-S1-A', 'MCA-JAVA-LAB', 'FAC001', 1, 2, 'LABORATORY', 9
    UNION ALL SELECT 'MCA-S1-A', 'MCA-STAT', 'FAC012', 3, 1, 'CLASSROOM', 6
    UNION ALL SELECT 'MCA-S1-A', 'MCA-PYTHON', 'FAC005', 3, 1, 'CLASSROOM', 7
    UNION ALL SELECT 'MCA-S1-A', 'CS-WEB', NULL, 2, 1, 'CLASSROOM', 5

    UNION ALL SELECT 'MCA-S3-A', 'MCA-DBMS', 'FAC002', 3, 1, 'CLASSROOM', 8
    UNION ALL SELECT 'MCA-S3-A', 'MCA-DBMS-LAB', 'FAC002', 1, 2, 'LABORATORY', 9
    UNION ALL SELECT 'MCA-S3-A', 'MCA-SE', 'FAC006', 3, 1, 'CLASSROOM', 7
    UNION ALL SELECT 'MCA-S3-A', 'IT-DA', NULL, 2, 1, 'CLASSROOM', 6
    UNION ALL SELECT 'MCA-S3-A', 'IT-AI', 'FAC014', 2, 1, 'CLASSROOM', 6

    UNION ALL SELECT 'CS-S1-A', 'CS-DSA', 'FAC007', 3, 1, 'CLASSROOM', 8
    UNION ALL SELECT 'CS-S1-A', 'CS-DSA-LAB', 'FAC007', 1, 2, 'LABORATORY', 9
    UNION ALL SELECT 'CS-S1-A', 'MCA-JAVA', 'FAC013', 3, 1, 'CLASSROOM', 7
    UNION ALL SELECT 'CS-S1-A', 'MCA-STAT', 'FAC012', 2, 1, 'CLASSROOM', 5
    UNION ALL SELECT 'CS-S1-A', 'MCA-PYTHON', 'FAC008', 2, 1, 'CLASSROOM', 6

    UNION ALL SELECT 'CS-S3-A', 'CS-OS', 'FAC009', 3, 1, 'CLASSROOM', 8
    UNION ALL SELECT 'CS-S3-A', 'CS-NET', 'FAC010', 3, 1, 'CLASSROOM', 7
    UNION ALL SELECT 'CS-S3-A', 'CS-WEB', 'FAC011', 3, 1, 'CLASSROOM', 7
    UNION ALL SELECT 'CS-S3-A', 'CS-WEB-LAB', 'FAC011', 1, 2, 'LABORATORY', 8
    UNION ALL SELECT 'CS-S3-A', 'MCA-DBMS', NULL, 2, 1, 'CLASSROOM', 6

    UNION ALL SELECT 'IT-S3-A', 'IT-CLOUD', 'FAC015', 3, 1, 'CLASSROOM', 8
    UNION ALL SELECT 'IT-S3-A', 'IT-AI', 'FAC014', 3, 1, 'CLASSROOM', 8
    UNION ALL SELECT 'IT-S3-A', 'IT-DA', NULL, 3, 1, 'CLASSROOM', 7
    UNION ALL SELECT 'IT-S3-A', 'MCA-PYTHON-LAB', 'FAC008', 1, 2, 'LABORATORY', 8
    UNION ALL SELECT 'IT-S3-A', 'CS-NET', 'FAC010', 2, 1, 'CLASSROOM', 6
) AS src
JOIN academic_terms t
  ON t.academic_year = '2026-2027'
 AND t.term_name = 'Semester I'
JOIN batches b
  ON b.code = src.batch_code
JOIN subjects s
  ON s.code = src.subject_code
LEFT JOIN faculty af
  ON af.faculty_code = src.assigned_faculty_code;

-- 6. Faculty leaves (5 synthetic records)
INSERT INTO faculty_leaves (
    faculty_id,
    start_date,
    end_date,
    leave_type,
    start_time_slot_id,
    end_time_slot_id,
    reason,
    status
)
SELECT f.id,
       src.start_date,
       src.end_date,
       src.leave_type,
       sts.id,
       ets.id,
       src.reason,
       src.status
FROM (
    SELECT 'FAC002' AS faculty_code, '2026-08-21' AS start_date, '2026-08-21' AS end_date, 'FULL_DAY' AS leave_type, NULL AS start_weekday, NULL AS start_period, NULL AS end_weekday, NULL AS end_period, 'Professional Development' AS reason, 'APPROVED' AS status
    UNION ALL
    SELECT 'FAC007', '2026-09-16', '2026-09-18', 'FULL_DAY', NULL, NULL, NULL, NULL, 'Personal Leave', 'APPROVED'
    UNION ALL
    SELECT 'FAC011', '2026-10-07', '2026-10-07', 'PARTIAL_DAY', 3, 2, 3, 3, 'Administrative Duty', 'APPROVED'
    UNION ALL
    SELECT 'FAC013', '2026-10-22', '2026-10-22', 'FULL_DAY', NULL, NULL, NULL, NULL, 'Professional Development', 'PENDING'
    UNION ALL
    SELECT 'FAC005', '2026-11-10', '2026-11-10', 'FULL_DAY', NULL, NULL, NULL, NULL, 'Personal Leave', 'CANCELLED'
) AS src
JOIN faculty f
  ON f.faculty_code = src.faculty_code
LEFT JOIN time_slots sts
  ON sts.weekday = src.start_weekday
 AND sts.period_number = src.start_period
LEFT JOIN time_slots ets
  ON ets.weekday = src.end_weekday
 AND ets.period_number = src.end_period;
