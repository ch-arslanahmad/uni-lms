-- uni-lms PostgreSQL schema.
-- DDL only: tables, keys and column-level constraints.
-- Role-only checks are deferred to the trigger checkpoint.

-- Academic structure

CREATE TABLE IF EXISTS departments (
    department_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    department_code TEXT NOT NULL UNIQUE,
    department_name TEXT NOT NULL,
    name_code TEXT NOT NULL UNIQUE,
    CONSTRAINT department_code_not_blank CHECK (department_code ~ '\S'),
    CONSTRAINT department_name_not_blank CHECK (department_name ~ '\S'),
    CONSTRAINT name_code_not_blank CHECK (name_code ~ '\S')
);



CREATE TABLE IF NOT EXISTS user_account (
    user_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username TEXT NOT NULL UNIQUE,
    email TEXT NOT NULL UNIQUE,
    full_name TEXT NOT NULL,
    global_role TEXT NOT NULL CHECK (global_role IN ('student', 'teacher', 'admin')),
    password_hash TEXT NOT NULL,
    is_active BOOLEAN NOT NULL,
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
    name_code TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    duration_years INTEGER NOT NULL CHECK (duration_years > 0),
    total_semesters INTEGER NOT NULL DEFAULT 8 CHECK (total_semesters = 8),
    CONSTRAINT program_code_not_blank CHECK (program_code ~ '\S'),
    CONSTRAINT name_code_not_blank CHECK (name_code ~ '\S'),
    CONSTRAINT program_name_not_blank CHECK (name ~ '\S')
);

CREATE TABLE IF NOT EXISTS subject (
    subject_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    department_id INTEGER NOT NULL REFERENCES departments (department_id),
    code TEXT NOT NULL UNIQUE,
    name_code TEXT NOT NULL UNIQUE,
    title TEXT NOT NULL,
    credit_hours INTEGER NOT NULL CHECK (credit_hours > 0),
    CONSTRAINT subject_code_not_blank CHECK (code ~ '\S'),
    CONSTRAINT name_code_not_blank CHECK (name_code ~ '\S'),
    CONSTRAINT subject_title_not_blank CHECK (title ~ '\S')
);

CREATE TABLE IF NOT EXISTS semester (
    semester_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    semester_no INTEGER NOT NULL CHECK (semester_no BETWEEN 1 AND 8),
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_active BOOLEAN NOT NULL,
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
    code TEXT NOT NULL,
    name_code TEXT NOT NULL UNIQUE,
    results_published_at TIMESTAMPTZ,
    published_by INTEGER REFERENCES user_account (user_id),
    UNIQUE (semester_id, subject_id, code),
    CONSTRAINT section_code_not_blank CHECK (code ~ '\S'),
    CONSTRAINT name_code_not_blank CHECK (name_code ~ '\S'),
    CONSTRAINT result_must_have_valid_date_publisher CHECK (
        (results_published_at IS NULL AND published_by IS NULL)
        OR (results_published_at IS NOT NULL AND published_by IS NOT NULL)
    )
);

CREATE TABLE IF NOT EXISTS program_curriculum (
    program_curriculum_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    program_id INTEGER NOT NULL REFERENCES program (program_id),
    subject_id INTEGER NOT NULL REFERENCES subject (subject_id),
    program_semester_no INTEGER NOT NULL CHECK (program_semester_no BETWEEN 1 AND 8),
    UNIQUE (program_id, subject_id)
);

CREATE TABLE IF NOT EXISTS enrolment (
    enrolment_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    student_id INTEGER NOT NULL REFERENCES user_account (user_id),
    enrolled_at TIMESTAMPTZ NOT NULL,
    UNIQUE (section_id, student_id)
);

CREATE TABLE IF NOT EXISTS teacher_section (
    teacher_section_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    section_id INTEGER NOT NULL REFERENCES section (section_id),
    teacher_id INTEGER NOT NULL REFERENCES user_account (user_id),
    assigned_by INTEGER NOT NULL REFERENCES user_account (user_id),
    assigned_at TIMESTAMPTZ NOT NULL,
    UNIQUE (section_id, teacher_id)
);

