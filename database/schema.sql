-- uni-lms PostgreSQL schema.
-- DDL only: tables, keys and column-level constraints.
-- Role-only checks are deferred to the trigger checkpoint.

-- Academic structure

CREATE TABLE IF NOT EXISTS departments (
    department_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    department_code TEXT NOT NULL UNIQUE,
    department_name TEXT NOT NULL,
    CONSTRAINT department_code_not_blank CHECK (department_code ~ '\S'),
    CONSTRAINT department_name_not_blank CHECK (department_name ~ '\S')
);


CREATE TABLE IF NOT EXISTS user_account (
    user_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    department_id INTEGER REFERENCES departments (department_id), -- NULL allowed for admin
    username TEXT NOT NULL UNIQUE,
    email TEXT NOT NULL UNIQUE,
    full_name TEXT NOT NULL,
    global_role TEXT NOT NULL CHECK (global_role IN ('student', 'teacher', 'admin')),
    password_hash TEXT NOT NULL,
    disabled BOOLEAN NOT NULL, -- account is disabled or not
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT username_not_blank CHECK (username ~ '\S'),
    CONSTRAINT email_not_blank CHECK (email ~ '\S'),
    CONSTRAINT full_name_not_blank CHECK (full_name ~ '\S'),
    CONSTRAINT password_hash_not_blank CHECK (password_hash ~ '\S')
);

CREATE TABLE IF NOT EXISTS program (
    program_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    department_id INTEGER NOT NULL REFERENCES departments (department_id),
    program_code TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    program_type TEXT NOT NULL CHECK (program_type IN ('bs', 'ms', 'mphil', 'phd')),
    duration_years INTEGER NOT NULL CHECK (duration_years > 0),
    total_semesters INTEGER NOT NULL DEFAULT 8 CHECK (total_semesters = 2 * duration_years),
    CONSTRAINT program_code_not_blank CHECK (program_code ~ '\S'),
    CONSTRAINT program_name_not_blank CHECK (name ~ '\S')
);

CREATE TABLE IF NOT EXISTS subject (
    subject_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    department_id INTEGER NOT NULL REFERENCES departments (department_id),
    subject_code TEXT NOT NULL UNIQUE,
    title TEXT NOT NULL,
    credit_hours INTEGER NOT NULL CHECK (credit_hours > 0),
    CONSTRAINT subject_code_not_blank CHECK (subject_code ~ '\S'),
    CONSTRAINT subject_title_not_blank CHECK (title ~ '\S')
);

CREATE TABLE IF NOT EXISTS semester (
    semester_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    semester_no INTEGER NOT NULL CHECK (semester_no BETWEEN 1 AND 12),
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_active BOOLEAN NOT NULL,
    datesheet_published BOOLEAN NOT NULL DEFAULT false,
    term_year TEXT GENERATED ALWAYS AS (
        CASE
            WHEN EXTRACT(MONTH FROM start_date) BETWEEN 1 AND 3 THEN 'winter'
            WHEN EXTRACT(MONTH FROM start_date) BETWEEN 4 AND 6 THEN 'spring'
            WHEN EXTRACT(MONTH FROM start_date) BETWEEN 7 AND 9 THEN 'summer'
            ELSE 'fall'
        END || '-' || EXTRACT(YEAR FROM start_date)::TEXT
    ) STORED,
    CHECK (end_date >= start_date),
    UNIQUE (semester_no, term_year)
);

CREATE TABLE IF NOT EXISTS section (
    section_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    subject_id INTEGER NOT NULL REFERENCES subject (subject_id),
    semester_id INTEGER NOT NULL REFERENCES semester (semester_id),
    program_id INTEGER NOT NULL REFERENCES program (program_id),
    section_code TEXT NOT NULL,
    results_published_at TIMESTAMPTZ,
    published_by INTEGER REFERENCES user_account (user_id),
    UNIQUE (program_id, semester_id, subject_id, section_code), -- one row per course, term, program and class group
    CONSTRAINT section_code_not_blank CHECK (section_code ~ '\S'),
    CONSTRAINT result_must_have_valid_date_publisher CHECK (
        (results_published_at IS NULL AND published_by IS NULL)
        OR (results_published_at IS NOT NULL AND published_by IS NOT NULL)
    )
);

-- we can create a view to get BSIET-1K, {Program, SemesterNo, SectionCode}.

-- a section row is one course offered to one class group in one term.
-- The class group (for example BSIET-1K-J) is identified by (program_id, semester_id, section_code) and is not stored as a row of its own, which is why the same section_code repeats once per subject.
COMMENT ON TABLE section IS
    'One course offered to one class group in one term. A class group is identified by (program_id, semester_id, section_code) and has no row of its own.';
COMMENT ON COLUMN section.section_code IS
    'Class-group label (J, K, L, ...) this course is taught to. Unique per (program_id, semester_id, subject_id), so the same label repeats across subjects for one class group and may be reused by another program.';

CREATE TABLE IF NOT EXISTS program_curriculum (
    program_curriculum_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    program_id INTEGER NOT NULL REFERENCES program (program_id),
    subject_id INTEGER NOT NULL REFERENCES subject (subject_id),
    program_semester_no INTEGER NOT NULL CHECK (program_semester_no BETWEEN 1 AND 12),
    UNIQUE (program_id, subject_id)
);

CREATE TABLE IF NOT EXISTS enrollment (
    enrollment_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    student_id INTEGER NOT NULL REFERENCES user_account (user_id),
    enrolled_at TIMESTAMPTZ NOT NULL,
    UNIQUE (section_id, student_id)
);

COMMENT ON COLUMN enrollment.student_id IS
    'Student taking this course in this section. Enrolment is per section, not per class group.';

CREATE TABLE IF NOT EXISTS teacher_section (
    teacher_section_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    teacher_id INTEGER NOT NULL REFERENCES user_account (user_id),
    assigned_by INTEGER NOT NULL REFERENCES user_account (user_id),
    assigned_at TIMESTAMPTZ NOT NULL,
    UNIQUE (section_id, teacher_id)
);

COMMENT ON TABLE teacher_section IS
    'Teacher of one course in one section. This is instructional responsibility, not a class-adviser role.';
COMMENT ON COLUMN teacher_section.teacher_id IS
    'Teacher assigned to this section row. One row per teacher, so a section may have several teachers.';

-- Course content, timetable and the semester datesheet flag

CREATE TABLE IF NOT EXISTS announcement (
    announcement_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    created_by INTEGER NOT NULL REFERENCES user_account (user_id),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT announcement_title_not_blank CHECK (title ~ '\S'),
    CONSTRAINT announcement_body_not_blank CHECK (body ~ '\S')
);

CREATE TABLE IF NOT EXISTS course_material (
    material_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    name TEXT NOT NULL,
    material_type TEXT NOT NULL CHECK (material_type IN ('link', 'file')),
    external_url TEXT,
    file_id INTEGER, -- nullable; the stored_file FK lands in Module 4
    uploaded_by INTEGER NOT NULL REFERENCES user_account (user_id),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT material_name_not_blank CHECK (name ~ '\S'),
    -- A file material gets its CHECK when stored_file exists.
    CONSTRAINT material_link_requires_url CHECK (
        material_type <> 'link' OR external_url IS NOT NULL
    )
);

CREATE TABLE IF NOT EXISTS course_event (
    event_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    title TEXT NOT NULL,
    start_at TIMESTAMPTZ NOT NULL,
    end_at TIMESTAMPTZ NOT NULL,
    room TEXT,
    created_by INTEGER NOT NULL REFERENCES user_account (user_id),
    CONSTRAINT event_title_not_blank CHECK (title ~ '\S'),
    CONSTRAINT event_end_not_before_start CHECK (end_at >= start_at)
);

CREATE TABLE IF NOT EXISTS timetable_slot (
    slot_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    day_of_week TEXT NOT NULL CHECK (
        day_of_week IN (
            'monday', 'tuesday', 'wednesday', 'thursday',
            'friday', 'saturday', 'sunday'
        )
    ),
    time_slot TEXT NOT NULL,
    room TEXT,
    CONSTRAINT timetable_time_slot_not_blank CHECK (time_slot ~ '\S')
);;
