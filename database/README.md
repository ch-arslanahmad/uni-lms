# database

Schema, data and SQL for uni-lms. Runs on PostgreSQL without the frontend or backend.

## Layout

```
database/
├── schema.sql      current DDL: 9 academic tables, keys, NOT NULL, UNIQUE, CHECK
├── seed/
│   └── seed.sql    50+ rows per current table, including one admin account
├── queries/        WHERE, ORDER BY, GROUP BY, JOIN, CASE, subquery, aggregate (planned)
├── reports/        report SQL and expected output (planned)
├── tests/          constraint and trigger tests, including invalid-input cases (planned)
└── docs/           ERD, 3NF notes, data dictionary (planned)
```

This directory holds the nine academic tables and their seed data. Queries, reports, constraint tests and the ERD/3NF notes still need to be added.

## Vocabulary

A `section` row is one course offered to one class group in one term. The class group (for example BSIET-1K-J) is identified by `(program_id, semester_id, section_code)` and has no row of its own, so `section_code` repeats once per subject. `enrollment` and `teacher_section` attach to a section row, which means the course and the class group it is taught to, not the class group alone.

## Rules

- The schema must run on a fresh PostgreSQL database with `schema.sql` then `seed/seed.sql`, nothing else.
- There is no migration tool. A schema change is an edit to `schema.sql` and `seed/seed.sql`, applied by recreating the database volume; the init scripts only run against an empty data directory.
- Every data rule needs a test that proves it holds and a test that proves the invalid write is rejected.
- No application logic here. Authorization and business rules that need a session live in `backend/`.
- Role-dependent checks are deferred; `schema.sql` states this explicitly.
- Forms and reports are demonstrated through the frontend, but the SQL behind them belongs here.
