# uni-lms

A university learning management system, where students, instructors and administrators share one platform for the full course lifecycle.

## Features

- **Students** enroll in courses, view announcements, submit assignments and track grades and retake results.
- **Instructors** manage course offerings, create and grade assignments, and publish announcements.
- **Administrators** maintain users, courses and enrollment, with validated data-entry forms behind every write.

Schema in the works, the current database phase implements the 9 academic tables and their seed data.

A Spring Boot API will expose them under role-based authorization; a React single-page app is the only client. The frontend never talks to the database directly.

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

## Status (5 Dec 2026)

| Area | State |
| --- | --- |
| Frontend | Phase 1 complete. All role screens run on `src/mock/` with `localStorage`; Phase 2 HTTP wiring is pending. |
| Backend | 20 paths live against the seeded database: 18 academic CRUD paths plus login and profile. Cookie JWT authentication and per-method role and ownership checks are in place, and every path has been exercised for read and write. |
| Database | `database/schema.sql` has 9 academic tables; `database/seed/seed.sql` seeds 50+ rows per table. Role-only trigger checks are deferred. |
| Deliverables still open | Crow's Foot ERD, final forms/reports set, file storage backend, and the DB queries, reports and constraint tests. |

The next code milestone is course content, timetable and the datesheet flag: announcements, materials, events, weekly slots, and a per-semester publication switch.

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
