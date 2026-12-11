# uni-lms

A university learning management system, where students, instructors and administrators share one platform for the full course lifecycle.

## Features

- **Students** enroll in courses, view announcements, submit assignments and track grades and retake results.
- **Instructors** manage course offerings, create and grade assignments, and publish announcements.
- **Administrators** maintain users, courses and enrollment, with validated data-entry forms behind every write.

The database and Spring Boot API cover 30 tables across the core academic, course content, class schedule, exam datesheet, assignment, assessment, grading, and student-teacher Q&A domains. The React single-page app is the only client; it never talks to PostgreSQL directly.

## Stack

- **Frontend:** React + TypeScript
- **Backend:** Spring Boot + Spring Security
- **Database:** PostgreSQL
- **Containerization:** Docker Compose

## Structure

```
uni-lms/
├── frontend/   React + TypeScript app (Vite, Tailwind v4, shadcn/ui)
├── backend/    Spring Boot API (controllers → services → repositories)
├── database/   Schema, seeds, queries, reports, tests, docs
```

Each directory has its own README with the rules code there must follow — read it before writing code in that directory.

- [frontend/README.md](frontend/README.md), screens, phases, UI rules
- [backend/README.md](backend/README.md), layering, security, atomic ops
- [database/README.md](database/README.md), layout, schema/seed rules, tests

## Status (8 Dec 2026)

| Area | State |
| --- | --- |
| Frontend | Phase 1 complete. Role screens run on `src/mock/` with `localStorage`; Phase 2 HTTP wiring is pending. |
| Backend | Core auth/RBAC, course content, schedule, exam datesheet, assignment submissions, assessment attempts, grading operations, student-teacher Q&A, admin-only CSV import/export for users, enrolments and subjects, and report endpoints for section gradebooks, student transcripts, CGPA and enrolment summaries are implemented. |
| Database | `schema.sql` has 30 tables: 9 core, 5 course-content/schedule/datesheet, 2 student-teacher Q&A, and 14 assignment/assessment/grading tables. `seed.sql` provides at least 50 scenario-valid rows per current table. |
| Verification | Backend compile passes. Fresh schema/seed initialization and black-box proof for the coursework, assessment, Q&A and report table sets pass. |
| Deliverables still open | Crow's Foot ERD, frontend wiring for the report screens, printable report set, file storage backend, and the DB queries and constraint tests. |

The exam datesheet is administered centrally: one midterm and one final per section, each with a date, time and room, and publication recorded on the rows themselves. A single semester-level flag could only say that a datesheet existed, not what it contained, and it would have to agree with a second source of truth. The semester, class code and weekday are derived through the section and exam date instead of stored again.

Module 3 backend implementation and black-box proof are complete. Attempt grades are calculated from answers or project viva marks, and published grades prevent further answer-mark or viva changes.

## Setup

After cloning, activate the Git hooks once:

```bash
git config core.hooksPath scripts/hooks
```

This wires up pre-commit (lint + type-check), commit-msg (Conventional Commits), and pre-push (full build) for your local clone. Ahsan needs to run this too.

## Commands

Frontend, from `frontend/`:

```bash
npm install
npm run dev
npm run lint
npx tsc -b
npm run build
```

Backend, from `backend/`:

```bash
./mvnw spring-boot:run
./mvnw test
```

Full stack, from the repo root:

```bash
docker compose up --build
```

> [!note] It is to note that it is recommended to use Docker to run the application, as it will ensure that all dependencies are correctly installed and configured. However, if you prefer to run the application without Docker, you can follow the commands above for frontend and backend separately.

The database can also be checked on a fresh PostgreSQL without the app:

```bash
psql -v ON_ERROR_STOP=1 -f database/schema.sql
psql -v ON_ERROR_STOP=1 -f database/seed/seed.sql
```
