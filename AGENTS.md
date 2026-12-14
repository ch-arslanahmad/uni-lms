# AGENTS.md - AI Agent Guidelines for uni-lms Project

## Project Overview
DBMS + React course project. Submission deadline: 2026-12-07.

## Development Best Practices

### CRUD Operations Standard
All CRUD operations (Create, Read, Update, Delete) MUST follow these standards:

#### 1. Backend Requirements
- **Dependency Checks**: Before deletion, check all related tables for dependencies
- **Clear Error Messages**: Return specific, actionable error messages (not generic "server error")
- **Validation**: Validate all input fields with meaningful error messages
- **Consistency**: All similar operations should have the same level of validation

#### 2. Frontend Requirements
- **Form Validation**: Client-side validation before API calls
- **Error Display**: Show backend errors clearly to users
- **Loading States**: Disable buttons during async operations
- **Type Safety**: TypeScript types must match backend DTOs

#### 3. Role Handling
- **Always use lowercase**: `"student"`, `"teacher"`, `"admin"`
- **Never convert to uppercase** when sending to backend
- Backend OpenAPI enum: `STUDENT("student")`, `TEACHER("teacher")`, `ADMIN("admin")`

#### 4. Table Name Consistency
- **Schema uses**: `enrollment` (American spelling), `class_schedule`
- **Do NOT use**: `enrolment` (British), `timetable_slot`
- Always verify table names against `database/schema.sql`

---

## Test Scenarios Checklist

### User CRUD Operations

#### ✅ Update User
| Test | Input | Expected Result |
|------|-------|-----------------|
| Valid update | Change name, email, role, department | Success - user updated |
| Empty name | name = "" | "Name is required." |
| Empty email | email = "" | "Email is required." |
| Invalid email | email = "test" | "Please enter a valid email address." |
| Invalid role | role = "invalid" | "Role must be student, teacher, or admin." |
| Missing department (non-admin) | department = null, role = "student" | "Department is required for non-admin users." |

#### ✅ Disable/Enable User
| Test | Steps | Expected Result |
|------|-------|-----------------|
| Disable student | Check "Disabled account", Save | User marked as disabled |
| Re-enable student | Uncheck "Disabled account", Save | User no longer disabled |
| Disable admin | Check "Disabled account", Save | Works - admin can be disabled |
| Disable user with dependencies | Any user | Works - disabling doesn't require deleting dependencies |

#### ❌ Delete User
| Test | Steps | Expected Result |
|------|-------|-----------------|
| User with enrollments | Delete student001 | "Cannot delete user: has enrollments. Disable the account instead." |
| User with assessments | Delete user with submissions | "Cannot delete user: has assessments/submissions. Disable the account instead." |
| User with questions | Delete user with questions | "Cannot delete user: has questions. Disable the account instead." |
| User with teaching data | Delete teacher with classes | "Cannot delete user: has teaching data. Disable the account instead." |
| Only admin account | Delete the only admin | "The only admin account cannot be deleted." |
| Clean user | Delete newly created user | Success - user deleted |
| Non-existent user | Delete user 99999 | "User not found." |

### Department CRUD Operations

#### ✅ Update Department
| Test | Input | Expected Result |
|------|-------|-----------------|
| Valid update | Change department name/code | Success - department updated |
| Empty code | code = "" | "Code and name are required." |
| Empty name | name = "" | "Code and name are required." |
| Duplicate code | code = "CS" (exists) | 'Department code "CS" already exists.' |

#### ❌ Delete Department
| Test | Steps | Expected Result |
|------|-------|-----------------|
| Has subjects | Delete department with subjects | "Cannot delete department: has subjects." |
| Has programs | Delete department with programs | "Cannot delete department: has programs." |
| Has users | Delete department with users | "Cannot delete department: has users." |
| Multiple dependencies | Delete department with all three | "Cannot delete department: has subjects, programs, users." |
| Empty department | Delete unused department | Success - department deleted |
| Non-existent | Delete non-existent department | "Department not found" |

### Subject CRUD Operations

#### ✅ Update Subject
| Test | Input | Expected Result |
|------|-------|-----------------|
| Valid update | Change title, creditHours | Success - subject updated |
| Empty code | code = "" | "Code and title are required." |
| Empty title | title = "" | "Code and title are required." |
| Invalid department | departmentCode = "INVALID" | "Select a valid department." |
| Invalid creditHours | creditHours = 0 | "Credit hours must be a whole number between 1 and 6." |
| Invalid creditHours | creditHours = 7 | "Credit hours must be a whole number between 1 and 6." |
| Duplicate code | code = "CS101" (exists) | 'Subject code "CS101" already exists.' |

#### ❌ Delete Subject
| Test | Steps | Expected Result |
|------|-------|-----------------|
| In curriculum | Delete subject used in program | "Cannot delete: subject is used in a program curriculum." |
| Has sections | Delete subject with sections | "Cannot delete: sections of this subject exist." |
| Clean subject | Delete unused subject | Success - subject deleted |

### Program CRUD Operations

#### ✅ Update Program
| Test | Input | Expected Result |
|------|-------|-----------------|
| Valid update | Change name, duration | Success - program updated |
| Empty code | code = "" | Code required (handled by backend) |
| Invalid department | departmentCode = "INVALID" | "Select a valid department." |

#### ❌ Delete Program
| Test | Steps | Expected Result |
|------|-------|-----------------|
| Has curriculum entries | Delete program with subjects | "Cannot delete: curriculum entries still belong to this program." |
| Has sections | Delete program with sections | "Cannot delete: sections still belong to this program." |
| Clean program | Delete unused program | Success - program deleted |

---

## Common Pitfalls & Solutions

### 1. Role Serialization Error
**Error**: `JSON parse error: Cannot construct instance of Role, problem: Unexpected value 'STUDENT'`

**Cause**: Frontend sending uppercase role ("STUDENT") but backend expects lowercase ("student")

**Solution**:
```typescript
// Always use lowercase
role: typeof input.role === "string" ? input.role.toLowerCase() : "student"

// Never convert to uppercase
// ❌ role.toUpperCase()
// ✅ role.toLowerCase() or just role
```

### 2. Table Name Mismatch
**Error**: SQL errors about missing tables

**Cause**: Backend SQL references table names that don't exist in schema

**Solution**:
```sql
-- Check actual table names in database/schema.sql
-- Schema uses: enrollment, class_schedule, user_account, etc.
-- Do NOT use: enrolment, timetable_slot, etc.
```

### 3. Missing Dependency Checks
**Error**: Database constraint violation on DELETE

**Cause**: Not checking related tables before deletion

**Solution**:
```java
// Backend service
if (mapper.hasDependencies(id)) {
    throw new ResponseStatusException(
        HttpStatus.CONFLICT,
        "Cannot delete: has dependencies. Disable instead."
    );
}
```

### 4. Incomplete Frontend Updates
**Error**: "fullName: must not be null; username: must not be null; ..."

**Cause**: Frontend sending partial data on update

**Solution**:
```typescript
// Fetch existing record first, preserve required fields
const existing = await adminApi.getUser(userId);
const updateBody = {
    username: existing.username,  // Preserve
    email: newEmail,               // Update
    fullName: newName,             // Update
    globalRole: existing.globalRole, // Preserve
    passwordHash: existing.passwordHash, // Preserve
    disabled: existing.disabled,   // Preserve
    createdAt: existing.createdAt, // Preserve
    departmentId: existing.departmentId, // Preserve
};
```

---

## Backend Implementation Checklist

- [ ] **Service Layer**: Check dependencies before DELETE
- [ ] **Mapper Layer**: Add EXISTS queries for dependency checks
- [ ] **Error Messages**: Clear, actionable, include what's blocking
- [ ] **Validation**: All NOT NULL fields must be validated
- [ ] **Type Safety**: Enums handled correctly (lowercase for Role)

## Frontend Implementation Checklist

- [ ] **Form Validation**: Required fields, format validation
- [ ] **Error Display**: Show errors from backend clearly
- [ ] **Type Matching**: TypeScript types match backend DTOs
- [ ] **Complete Data**: Send all required fields on update
- [ ] **Loading States**: Disable buttons during async operations

---

## Directory Structure

```
uni-lms/
├── backend/
│   ├── src/main/java/com/unilms/backend/
│   │   ├── api/          # Controllers/Delegates
│   │   ├── repository/  # MyBatis Mappers
│   │   ├── service/     # Business logic
│   │   └── model/        # Entities
│   └── openapi.yaml      # API specification
├── frontend/
│   ├── src/
│   │   ├── api/          # API clients
│   │   ├── lib/          # State management, stores
│   │   └── pages/        # UI components
└── database/
    ├── schema.sql        # Database schema
    └── seed/             # Seed data
```

---

## Quick Reference Commands

```bash
# Backend
cd backend
./mvnw compile           # Compile
./mvnw test              # Run tests
./mvnw spring-boot:run   # Run dev server

# Frontend
cd frontend
npm run build            # Production build
npm run dev              # Dev server
npm run lint             # Lint check
npm run tsc              # Type check

# Docker
cd / (project root)
docker compose down -v     # Clean everything
docker compose build --no-cache  # Full rebuild
docker compose up -d       # Start services
```

---

*Last updated: 2026-12-14*
*Maintainer: AI Agent (Mistral Vibe)*
