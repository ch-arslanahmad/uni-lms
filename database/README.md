# database

Schema, data and SQL for uni-lms. Runs on PostgreSQL without the frontend or backend.

## Layout

```
database/
├── schema.sql      30 tables, constraints and overlap checks
├── seed/
│   └── seed.sql    50+ rows per current table, including one admin account
├── queries/        WHERE, ORDER BY, GROUP BY, JOIN, CASE, subquery, aggregate (planned)
├── reports/        report SQL and expected output (planned)
├── tests/          constraint and trigger tests, including invalid-input cases (planned)
└── docs/           ERD, 3NF notes, data dictionary (planned)
```

This directory holds the nine academic tables, five proposal-aligned course-content and schedule tables (`announcement`, `learning_material`, `calendar_event`, `class_schedule`, `exam_datesheet`), and the two student-teacher Q&A tables (`question`, `question_reply`). The seed includes at least 50 rows for each current table. Queries, reports, constraint tests and the ERD/3NF notes still need to be added.

## Vocabulary

A `section` row is one course offered to one class group in one term. The class group (for example BSIET-1K-J) is identified by `(program_id, semester_id, section_code)` and has no row of its own, so `section_code` repeats once per subject. `enrollment` and `teacher_section` attach to a section row, which means the course and the class group it is taught to, not the class group alone.

The unique key on `section` therefore includes `program_id`, although the submitted proposal lists `(semester_id, subject_id, section_code)`. Without `program_id`, two programs offering the same subject with the same class-group label in one term would collide, and the second row could not be created. The ERD records this deviation from the proposal and its reason.

## Rules

- The schema must run on a fresh PostgreSQL database with `schema.sql` then `seed/seed.sql`, nothing else.
- During development, schema changes are made directly in `schema.sql` and `seed/seed.sql`. To test them, recreate the Docker database volume; initialization scripts run only against an empty data directory.
- Every data rule needs a test that proves it holds and a test that proves the invalid write is rejected.
- No application logic here. Authorization and business rules that need a session live in `backend/`.
- `user_account` permits at most one `admin`, enforced by a partial unique index. The backend checks first for a clear error; the index also rejects concurrent writes.
- Other role-dependent checks stay in the application because they need request or ownership context.
- Forms and reports are demonstrated through the frontend, but the SQL behind them belongs here.

## Grading shape

- `grading_weight` holds six category rows per section, totaling 100. The sum is checked in `GradingWeightService`, not by a cross-row constraint.
- `assessment_question` stores no marks. A question's marks are derived as `assessment.max_marks / COUNT(questions)`, with the remainder distributed so the questions sum to the total. Teachers enter only the total.
- Project assessments have no questions. Their attempt is graded through `viva_record` on the attempt; never seed questions for `kind = 'project'`.
- `grade` is the overall result for exactly one parent: an assignment submission or an assessment attempt. Raw marks live in `grade` for assignments, and in `assessment_answer` and `viva_record` for assessments.

### Viva

- A viva is required before publishing for physical assignment/lab submissions (`viva_record.submission_id`) and for project attempts (`viva_record.assessment_attempt_id`). Upload submissions and quiz, midterm and final attempts have no viva requirement.
- A missed viva is recorded as `status = 'absent'`, with `conducted_at IS NULL` and `marks_awarded = 0`. That row permits publication and contributes zero marks; no row at all leaves the grade unpublished.
- The requirement is enforced in the backend service layer, not by a database constraint: the schema permits an attempt or submission with no viva row.

## Report calculations

- A **grade point** comes from the course percentage alone: 85 and above is 4.00, 80–85 is 3.75, down to 0 below 50. Credit hours play no part in it.
- A **quality point**, called a *weighted grade point* in `ch-arslanahmad/OOP-StudentResultSystem`, is `grade point × credit hours` for one course. That project stores it in `endpoints` and the running total in `totalendpoints`. This is where credit hours first enter: a 4-credit A contributes 16.00, a 2-credit A contributes 8.00.
- SGPA is `SUM(quality points) / SUM(credit hours)` for one semester; CGPA is the same quotient across all semesters. Credit hours are the divisor, not an addend, because they were already multiplied into the numerator.
- A failed course keeps its credit hours in the denominator with 0.00 grade points, so an F lowers the average instead of disappearing from it.
- `report_course_result` carries `course_percent` and `grade_points` per course. `report_semester_gpa` and `report_student_cgpa` carry `total_credits` and `total_quality_points` (`SUM(grade_points * credit_hours)`), with `semester_gpa` and `cgpa` as the rounded quotients.
- The report views are `report_category_score`, `report_course_result`, `report_semester_gpa`, `report_student_cgpa` and `report_enrollment_summary`. Only `final` courses in published sections reach student-facing reports; the enrolment summary is the one report that ignores publication.

## Class schedule overlap rules

`class_schedule` is a recurring weekly slot with a teacher and an effective date
range. It rejects overlapping time ranges on the same weekday when the effective
dates overlap for the same section, teacher, or non-null room.

- A trigger serializes writes for the same section and checks the combined
  effective-date and time overlap.
- GiST exclusion constraints provide declarative checks for section, teacher,
  and room collisions. `btree_gist` supplies scalar equality support.

The section trigger and section exclusion constraint intentionally enforce the
same rule using two database techniques. Exclusion violations use SQLSTATE
`23P01`, which the backend maps to `409`.

Prove both section checks separately: one conflicting insert with the trigger
active, and one with the trigger disabled inside a transaction that is rolled
back. Also prove a teacher collision, a room collision, and that non-overlapping
effective date ranges are allowed.

## Exam datesheet

`exam_datesheet` is the centrally administered midterm and final schedule. It
belongs to a section, not to a semester row: one midterm and one final per
course offering, enforced by `UNIQUE (section_id, exam_type)`. Each entry needs
a date, a start and end time, and a room, because a datesheet row without a
venue cannot be used.

Publication lives on the entries (`published_at`, `published_by`), and a CHECK
keeps the pair both-set or both-null. A semester-level flag was rejected: it can
say that a datesheet exists but cannot carry the per-exam date, time and room,
so it would need a second source of truth that can disagree with it. Stamping
each row lets the public read expose exactly the published entries, and
retracting clears the pair so those rows disappear from the public read again.

The semester is read through `section.semester_id` instead of being copied onto
each row; the class code and weekday are likewise derived from the section and
the exam date. None of those can drift from the row they describe.
