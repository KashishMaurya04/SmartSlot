-- =============================================================================
-- SmartSlot Stage 2C — Forward-only recovery DDL (tables 12-16 only)
-- =============================================================================
-- DO NOT EXECUTE until explicit recovery approval.
-- DO NOT re-run full V001 against the partial schema.
-- Target: smartslot_db ONLY. UNRELATED_COHOSTED_APP untouched.
-- No DROP / TRUNCATE / CREATE IF NOT EXISTS / SET FOREIGN_KEY_CHECKS=0.
-- No --force. Abort on first SQL error (batch mode without --force).
--
-- Preconditions (verified before apply):
--   - smartslot_db exists (utf8mb4 / utf8mb4_unicode_ci)
--   - Exactly 11 base tables present (users .. teaching_requirements)
--   - Tables timetables, timetable_entries, faculty_leaves, substitutions,
--     solver_runs do NOT exist
--   - All existing tables empty (COUNT(*) = 0)
--   - Canonical V001 SHA-256:
--     D38967B686EAAECEDDAAC8F6F8C27A3307F4E5D985AB0EA51DD72429BA5236B8
--   - Body below is an exact extract of corrected V001 statements for
--     tables 12-16 (including dependent CREATE INDEX statements)
-- =============================================================================

USE smartslot_db;
-- -----------------------------------------------------------------------------
-- 12. timetables (lightweight versioning; institution-wide scope per term)
-- At most one ACTIVE timetable per academic_term via generated unique key.
-- -----------------------------------------------------------------------------
CREATE TABLE timetables (
    id                      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    academic_term_id        BIGINT UNSIGNED NOT NULL,
    name                    VARCHAR(128) NOT NULL,
    version_number          INT UNSIGNED NOT NULL,
    parent_timetable_id     BIGINT UNSIGNED NULL,
    status                  VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    quality_score           DECIMAL(5,2) NULL,
    created_by_user_id      BIGINT UNSIGNED NULL,
    created_at              TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at              TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    active_term_key         BIGINT UNSIGNED
        GENERATED ALWAYS AS (
            CASE WHEN status = 'ACTIVE' THEN academic_term_id ELSE NULL END
        ) STORED,
    CONSTRAINT pk_timetables PRIMARY KEY (id),
    CONSTRAINT uq_timetables_term_version UNIQUE (academic_term_id, version_number),
    CONSTRAINT uq_timetables_one_active_per_term UNIQUE (active_term_key),
    -- Supports composite FKs (same-term parent + entry/solver term consistency)
    CONSTRAINT uq_timetables_term_id UNIQUE (academic_term_id, id),
    CONSTRAINT fk_timetables_term
        FOREIGN KEY (academic_term_id) REFERENCES academic_terms (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    -- Same-term parent: NULL parent allowed (MATCH SIMPLE); non-null parent must share academic_term_id
    CONSTRAINT fk_timetables_parent_same_term
        FOREIGN KEY (academic_term_id, parent_timetable_id)
        REFERENCES timetables (academic_term_id, id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_timetables_created_by
        FOREIGN KEY (created_by_user_id) REFERENCES users (id)
        ON UPDATE RESTRICT ON DELETE SET NULL,
    CONSTRAINT ck_timetables_status CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED')),
    CONSTRAINT ck_timetables_version CHECK (version_number >= 1),
    CONSTRAINT ck_timetables_quality
        CHECK (quality_score IS NULL OR (quality_score >= 0 AND quality_score <= 100))
    -- Self-parent / ancestry cycles: NOT enforced by CHECK.
    -- MySQL ERROR 3818: CHECK cannot refer to an AUTO_INCREMENT column (id).
    -- Enforcement: Java TimetableService (planned) — direct self-parent, indirect
    -- cycles, same-term parent consistency (defense in depth beyond composite FK),
    -- and valid version relationships. See ADR-016 / Stage 2C migration incident.
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_timetables_term_status ON timetables (academic_term_id, status);

-- -----------------------------------------------------------------------------
-- 13. timetable_entries
-- One row per occupied period; session_group_id links multi-period sessions.
-- academic_term_id + composite FKs enforce cross-term consistency with
-- timetables and teaching_requirements; (TR,batch,subject) composite FK
-- keeps denormalized batch/subject aligned with the requirement.
-- faculty_id/room_id remain denormalized for occupancy UNIQUEs (Java ensures
-- faculty qualification / room rules; optional assigned_faculty may be NULL).
-- -----------------------------------------------------------------------------
CREATE TABLE timetable_entries (
    id                          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    academic_term_id            BIGINT UNSIGNED NOT NULL,
    timetable_id                BIGINT UNSIGNED NOT NULL,
    teaching_requirement_id     BIGINT UNSIGNED NOT NULL,
    batch_id                    BIGINT UNSIGNED NOT NULL,
    subject_id                  BIGINT UNSIGNED NOT NULL,
    faculty_id                  BIGINT UNSIGNED NOT NULL,
    room_id                     BIGINT UNSIGNED NOT NULL,
    time_slot_id                BIGINT UNSIGNED NOT NULL,
    session_group_id            CHAR(36) NOT NULL COMMENT 'UUID linking multi-period session rows',
    period_offset               TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0..periods_per_session-1',
    created_at                  TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_timetable_entries PRIMARY KEY (id),
    CONSTRAINT uq_timetable_entries_faculty_slot UNIQUE (timetable_id, faculty_id, time_slot_id),
    CONSTRAINT uq_timetable_entries_batch_slot UNIQUE (timetable_id, batch_id, time_slot_id),
    CONSTRAINT uq_timetable_entries_room_slot UNIQUE (timetable_id, room_id, time_slot_id),
    CONSTRAINT uq_timetable_entries_id_slot UNIQUE (id, time_slot_id),
    CONSTRAINT fk_timetable_entries_timetable_term
        FOREIGN KEY (academic_term_id, timetable_id)
        REFERENCES timetables (academic_term_id, id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_timetable_entries_requirement_term
        FOREIGN KEY (academic_term_id, teaching_requirement_id)
        REFERENCES teaching_requirements (academic_term_id, id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_timetable_entries_requirement_batch_subject
        FOREIGN KEY (teaching_requirement_id, batch_id, subject_id)
        REFERENCES teaching_requirements (id, batch_id, subject_id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_timetable_entries_faculty
        FOREIGN KEY (faculty_id) REFERENCES faculty (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_timetable_entries_room
        FOREIGN KEY (room_id) REFERENCES rooms (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_timetable_entries_slot
        FOREIGN KEY (time_slot_id) REFERENCES time_slots (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_timetable_entries_offset CHECK (period_offset < 4)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_timetable_entries_timetable_faculty
    ON timetable_entries (timetable_id, faculty_id);
CREATE INDEX ix_timetable_entries_timetable_room
    ON timetable_entries (timetable_id, room_id);
CREATE INDEX ix_timetable_entries_timetable_batch
    ON timetable_entries (timetable_id, batch_id);
CREATE INDEX ix_timetable_entries_session_group
    ON timetable_entries (timetable_id, session_group_id);

-- -----------------------------------------------------------------------------
-- 14. faculty_leaves (full-day range + single-day partial)
-- -----------------------------------------------------------------------------
CREATE TABLE faculty_leaves (
    id                      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    faculty_id              BIGINT UNSIGNED NOT NULL,
    start_date              DATE NOT NULL,
    end_date                DATE NOT NULL,
    leave_type              VARCHAR(32) NOT NULL,
    start_time_slot_id      BIGINT UNSIGNED NULL,
    end_time_slot_id        BIGINT UNSIGNED NULL,
    reason                  VARCHAR(255) NULL,
    status                  VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    created_at              TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at              TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_faculty_leaves PRIMARY KEY (id),
    CONSTRAINT fk_faculty_leaves_faculty
        FOREIGN KEY (faculty_id) REFERENCES faculty (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_faculty_leaves_start_slot
        FOREIGN KEY (start_time_slot_id) REFERENCES time_slots (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_faculty_leaves_end_slot
        FOREIGN KEY (end_time_slot_id) REFERENCES time_slots (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_faculty_leaves_dates CHECK (start_date <= end_date),
    CONSTRAINT ck_faculty_leaves_type CHECK (leave_type IN ('FULL_DAY', 'PARTIAL_DAY')),
    CONSTRAINT ck_faculty_leaves_status
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')),
    -- FULL_DAY: both slot FKs must be NULL (AND of IS NULL avoids UNKNOWN bypass).
    CONSTRAINT ck_faculty_leaves_full_day_slots CHECK (
        leave_type <> 'FULL_DAY'
        OR (start_time_slot_id IS NULL AND end_time_slot_id IS NULL)
    ),
    -- PARTIAL_DAY: same calendar day and both slots present (IS NOT NULL rejects NULL).
    CONSTRAINT ck_faculty_leaves_partial_day CHECK (
        leave_type <> 'PARTIAL_DAY'
        OR (
            start_date = end_date
            AND start_time_slot_id IS NOT NULL
            AND end_time_slot_id IS NOT NULL
        )
    )
    -- Java (planned): same weekday for both slots; period/time order;
    -- overlap detection among APPROVED leaves; only APPROVED affects substitutes.
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_faculty_leaves_faculty_dates
    ON faculty_leaves (faculty_id, start_date, end_date);
CREATE INDEX ix_faculty_leaves_status
    ON faculty_leaves (status);

-- -----------------------------------------------------------------------------
-- 15. substitutions (date-specific exceptions; do not overwrite recurring entries)
-- time_slot_id denormalized but FK-tied to the original entry's slot.
-- Generated unique keys apply only to SUGGESTED/ACCEPTED so REJECTED/CANCELLED
-- history does not permanently block future assignments (NULLs in UNIQUE allowed).
-- -----------------------------------------------------------------------------
CREATE TABLE substitutions (
    id                          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    timetable_entry_id          BIGINT UNSIGNED NOT NULL,
    time_slot_id                BIGINT UNSIGNED NOT NULL,
    faculty_leave_id            BIGINT UNSIGNED NULL,
    substitute_faculty_id       BIGINT UNSIGNED NOT NULL,
    substitution_date           DATE NOT NULL,
    status                      VARCHAR(32) NOT NULL DEFAULT 'SUGGESTED',
    notes                       VARCHAR(255) NULL,
    created_at                  TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at                  TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    effective_entry_date_key VARCHAR(64)
        GENERATED ALWAYS AS (
            CASE
                WHEN status IN ('SUGGESTED', 'ACCEPTED')
                    THEN CONCAT(timetable_entry_id, ':', DATE_FORMAT(substitution_date, '%Y-%m-%d'))
                ELSE NULL
            END
        ) STORED,
    effective_faculty_slot_date_key VARCHAR(96)
        GENERATED ALWAYS AS (
            CASE
                WHEN status IN ('SUGGESTED', 'ACCEPTED')
                    THEN CONCAT(
                        substitute_faculty_id, ':',
                        time_slot_id, ':',
                        DATE_FORMAT(substitution_date, '%Y-%m-%d')
                    )
                ELSE NULL
            END
        ) STORED,
    CONSTRAINT pk_substitutions PRIMARY KEY (id),
    CONSTRAINT uq_substitutions_effective_entry_date UNIQUE (effective_entry_date_key),
    CONSTRAINT uq_substitutions_effective_faculty_slot_date
        UNIQUE (effective_faculty_slot_date_key),
    CONSTRAINT fk_substitutions_entry_slot
        FOREIGN KEY (timetable_entry_id, time_slot_id)
        REFERENCES timetable_entries (id, time_slot_id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_substitutions_leave
        FOREIGN KEY (faculty_leave_id) REFERENCES faculty_leaves (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT fk_substitutions_faculty
        FOREIGN KEY (substitute_faculty_id) REFERENCES faculty (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_substitutions_status
        CHECK (status IN ('SUGGESTED', 'ACCEPTED', 'REJECTED', 'CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_substitutions_date_faculty
    ON substitutions (substitution_date, substitute_faculty_id);

-- -----------------------------------------------------------------------------
-- 16. solver_runs
-- -----------------------------------------------------------------------------
CREATE TABLE solver_runs (
    id                      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    academic_term_id        BIGINT UNSIGNED NOT NULL,
    timetable_id            BIGINT UNSIGNED NULL,
    algorithm_name          VARCHAR(64) NOT NULL,
    status                  VARCHAR(32) NOT NULL,
    started_at              TIMESTAMP(3) NOT NULL,
    finished_at             TIMESTAMP(3) NULL,
    duration_ms             BIGINT UNSIGNED NULL,
    scheduled_session_count INT UNSIGNED NULL,
    required_session_count  INT UNSIGNED NULL,
    hard_conflict_count     INT UNSIGNED NULL,
    quality_score           DECIMAL(5,2) NULL COMMENT 'Soft score; interpret with status',
    random_seed             BIGINT NULL,
    config_snapshot_json    JSON NULL,
    diagnostic_summary      VARCHAR(512) NULL,
    created_at              TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_solver_runs PRIMARY KEY (id),
    CONSTRAINT fk_solver_runs_term
        FOREIGN KEY (academic_term_id) REFERENCES academic_terms (id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    -- When timetable_id is set, it must belong to the same academic_term_id
    CONSTRAINT fk_solver_runs_timetable_term
        FOREIGN KEY (academic_term_id, timetable_id)
        REFERENCES timetables (academic_term_id, id)
        ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT ck_solver_runs_status CHECK (status IN (
        'RUNNING', 'COMPLETE', 'PARTIAL', 'TIMEOUT',
        'CANCELLED', 'PROVEN_INFEASIBLE', 'FAILED'
    )),
    CONSTRAINT ck_solver_runs_quality
        CHECK (quality_score IS NULL OR (quality_score >= 0 AND quality_score <= 100))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX ix_solver_runs_term_algorithm
    ON solver_runs (academic_term_id, algorithm_name);
CREATE INDEX ix_solver_runs_status
    ON solver_runs (status);
