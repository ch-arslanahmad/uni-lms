# backend

Spring Boot API between the React app and PostgreSQL.

## Responsibilities

- Authentication and role checks (student, teacher, super admin).
- Transactions for the two atomic operations: grading a submission and CSV import.
- Query filtering by section membership.

## Current state

- Spring Boot scaffold, nine academic models, nine MyBatis mappers and the `Role` type handler are present.
- 18 endpoints serve CRUD for the nine academic tables; controllers, services, delegates and DTO mapping are wired.
- Authentication and RBAC are not implemented yet; every endpoint is currently open.
- Next step: login, bearer token, profile endpoint, and role/section authorization rules.

## Rules

- No SQL in controllers. Controllers → services → repositories.
- Business rules that need session context live here; everything that must never be false lives in `../database/`.
- The frontend never connects to PostgreSQL directly.
