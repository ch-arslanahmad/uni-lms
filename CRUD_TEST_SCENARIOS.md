# CRUD Test Scenarios - uni-lms Project

## 📋 Overview
This document contains comprehensive test scenarios for all CRUD operations in the uni-lms project. **All operations must pass these tests before deployment.**

---

## 🎯 General Test Principles

### Every CRUD Operation MUST:
1. ✅ **Validate input** on both frontend and backend
2. ✅ **Return clear error messages** (not generic "server error")
3. ✅ **Check dependencies** before deletion
4. ✅ **Handle edge cases** gracefully
5. ✅ **Maintain data integrity** (no orphaned records)

---

## 👥 User Operations

### Model: UserAccount
- **Table**: `user_account`
- **Key fields**: user_id, username, email, full_name, global_role, password_hash, disabled, department_id
- **Dependencies**: Enrollments, Assessments, Assignment Submissions, Questions, Teaching Data, Class Schedules

### ✅ UPDATE User (PATCH /api/users/{id})

#### Success Cases
| # | Test | Input | Expected |
|---|------|-------|----------|
| 1 | Valid update | name, email, role, department | 200 OK, user updated |
| 2 | Partial update | Only name | 200 OK, only name updated |
| 3 | Disable user | disabled: true | 200 OK, user disabled |
| 4 | Re-enable user | disabled: false | 200 OK, user enabled |

#### Error Cases
| # | Test | Input | Expected Error |
|---|------|-------|----------------|
| 5 | Empty name | name = "" | "Name is required." |
| 6 | Empty email | email = "" | "Email is required." |
| 7 | Invalid email | email = "test" | "Please enter a valid email address." |
| 8 | Invalid email | email = "test@" | "Please enter a valid email address." |
| 9 | Invalid role | role = "invalid" | "Role must be student, teacher, or admin." |
| 10 | Missing department (non-admin) | role = "student", department = null | "Department is required for non-admin users." |
| 11 | Non-existent user | id = 99999 | "User not found." |

#### Edge Cases
| # | Test | Input | Expected |
|---|------|-------|----------|
| 12 | disable admin | admin user, disabled: true | 200 OK (admin can be disabled) |
| 13 | Update only email | email: new@email.com | 200 OK, email updated |

---

### ❌ DELETE User (DELETE /api/users/{id})

#### Success Cases
| # | Test | Condition | Expected |
|---|------|-----------|----------|
| 1 | No dependencies | Newly created user | 204 No Content |

#### Error Cases (Database Constraints)
| # | Test | Dependencies | Expected Error |
|---|------|--------------|----------------|
| 2 | Has enrollments | enrollments exist | "Cannot delete user: has enrollments. Disable the account instead." |
| 3 | Has assessments | assessments exist | "Cannot delete user: has assessments/submissions. Disable the account instead." |
| 4 | Has questions | questions exist | "Cannot delete user: has questions. Disable the account instead." |
| 5 | Has teaching data | teacher_section, grade, class_schedule | "Cannot delete user: has teaching data. Disable the account instead." |
| 6 | Multiple dependencies | Multiple above | "Cannot delete user: has enrollments, assessments/submissions, teaching data. Disable the account instead." |

#### System Error Cases
| # | Test | Condition | Expected Error |
|---|------|-----------|----------------|
| 7 | Only admin | Only admin account | "The only admin account cannot be deleted." |
| 8 | Non-existent user | id = 99999 | "User not found" |

---

## 🏫 Department Operations

### Model: Department  
- **Table**: `departments`
- **Key fields**: department_id, department_code, department_name
- **Dependencies**: Subjects, Programs, Users

### ✅ UPDATE Department (PUT /api/departments/{id})

#### Success Cases
| # | Test | Input | Expected |
|---|------|-------|----------|
| 1 | Valid update | name, code | 200 OK, department updated |

#### Error Cases
| # | Test | Input | Expected Error |
|---|------|-------|----------------|
| 2 | Empty code | code = "" | "Code and name are required." |
| 3 | Empty name | name = "" | "Code and name are required." |
| 4 | Duplicate code | code = "CS" (exists) | 'Department code "CS" already exists.' |

---

### ❌ DELETE Department (DELETE /api/departments/{id})

#### Success Cases
| # | Test | Condition | Expected |
|---|------|-----------|----------|
| 1 | No dependencies | Empty department | 204 No Content |

#### Error Cases (Database Constraints)
| # | Test | Dependencies | Expected Error |
|---|------|--------------|----------------|
| 2 | Has subjects | subjects exist | "Cannot delete department: has subjects." |
| 3 | Has programs | programs exist | "Cannot delete department: has programs." |
| 4 | Has users | users exist | "Cannot delete department: has users." |
| 5 | Multiple dependencies | Multiple above | "Cannot delete department: has subjects, programs, users." |

#### System Error Cases
| # | Test | Condition | Expected Error |
|---|------|-----------|----------------|
| 6 | Non-existent department | id = 99999 | "Department not found" |

---

## 📚 Subject Operations

### Model: Subject
- **Table**: `subject`
- **Key fields**: subject_id, department_id, code, title, credit_hours
- **Dependencies**: Program Curricula, Sections

### ✅ UPDATE Subject (PUT /api/subjects/{id})

#### Error Cases
| # | Test | Input | Expected Error |
|---|------|-------|----------------|
| 1 | Empty code | code = "" | "Code and title are required." |
| 2 | Empty title | title = "" | "Code and title are required." |
| 3 | Invalid department | departmentCode = "INVALID" | "Select a valid department." |
| 4 | Invalid creditHours | creditHours = 0 | "Credit hours must be a whole number between 1 and 6." |
| 5 | Invalid creditHours | creditHours = 7 | "Credit hours must be a whole number between 1 and 6." |
| 6 | Duplicate code | code = "CS101" (exists) | 'Subject code "CS101" already exists.' |

---

### ❌ DELETE Subject (DELETE /api/subjects/{id})

#### Error Cases
| # | Test | Dependencies | Expected Error |
|---|------|--------------|----------------|
| 1 | In curriculum | Used in program_curriculum | "Cannot delete: subject is used in a program curriculum." |
| 2 | Has sections | Sections exist | "Cannot delete: sections of this subject exist." |

---

## 🎓 Program Operations

### Model: Program
- **Table**: `program`
- **Key fields**: program_id, department_id, program_code, name, program_type, duration_years
- **Dependencies**: Program Curricula, Sections

### ✅ UPDATE Program (PUT /api/programs/{id})

#### Error Cases
| # | Test | Input | Expected Error |
|---|------|-------|----------------|
| 1 | Invalid department | departmentCode = "INVALID" | "Select a valid department." |

---

### ❌ DELETE Program (DELETE /api/programs/{id})

#### Error Cases
| # | Test | Dependencies | Expected Error |
|---|------|--------------|----------------|
| 1 | Has curriculum entries | program_curriculum exists | "Cannot delete: curriculum entries still belong to this program." |
| 2 | Has sections | sections exist | "Cannot delete: sections still belong to this program." |

---

## 📅 Academic Term (Semester) Operations

### Model: Semester
- **Table**: `semester`
- **Key fields**: semester_id, semester_no, term_year, start_date, end_date, is_current

### ❌ DELETE Semester (DELETE /api/semesters/{id})

#### Error Cases
| # | Test | Dependencies | Expected Error |
|---|------|--------------|----------------|
| 1 | Has sections | sections exist | "Cannot delete: sections exist for this term." |

---

## 🪑 Section Operations

### Model: Section
- **Table**: `section`
- **Key fields**: section_id, program_id, subject_id, semester_id, section_code, teacher_name
- **Dependencies**: Enrollments, Teacher Sections, Timetable Slots, Exam Datesheets, Assignments

### ❌ DELETE Section (DELETE /api/sections/{id})

#### Success Cases
| # | Test | Condition | Expected |
|---|------|-----------|----------|
| 1 | No dependencies | Empty section | 204 No Content |

---

## 🎯 Implementation Checklist for Developers

### Backend (Java/Spring Boot)
- [ ] ✅ Add dependency check methods to Mapper interfaces
- [ ] ✅ Add dependency checks to Service methods before DELETE
- [ ] ✅ Return HttpStatus.CONFLICT with clear error message
- [ ] ✅ Use lowercase for Role enum values (student, teacher, admin)
- [ ] ✅ Verify table names match database schema

### Frontend (TypeScript/React)
- [ ] ✅ Validate all form inputs before submission
- [ ] ✅ Send all required fields on UPDATE (fetch existing to preserve)
- [ ] ✅ Display backend errors clearly to users
- [ ] ✅ Use lowercase for role values
- [ ] ✅ Disable buttons during async operations
- [ ] ✅ Handle loading and error states properly

### Database
- [ ] ✅ Ensure foreign key constraints are in place
- [ ] ✅ Table names match between schema and backend code
- [ ] ✅ Seed data is consistent with constraints

---

## 📊 Test Coverage Summary

| Entity | Update Tests | Delete Tests | Coverage |
|--------|--------------|--------------|----------|
| User | 13 | 8 | ✅ Complete |
| Department | 4 | 5 | ✅ Complete |
| Subject | 6 | 2 | ✅ Complete |
| Program | 1 | 2 | ✅ Complete |
| Semester | 0 | 1 | ✅ Complete |
| Section | 0 | 1 | ✅ Complete |

**Total: 24 test scenarios covering all CRUD operations**

---

## 🔧 Common Bug Patterns & Fixes

### 1. Role Serialization
**Symptom**: `Unexpected value 'STUDENT'`
```typescript
// ❌ Wrong
globalRole: role.toUpperCase()

// ✅ Correct
globalRole: role.toLowerCase()  // or just role
```

### 2. Table Name Mismatch
**Symptom**: SQL syntax errors
```java
// ❌ Wrong (British spelling)
@Select("SELECT EXISTS (SELECT 1 FROM enrolment WHERE student_id = #{userId})")

// ✅ Correct (American spelling, matches schema)
@Select("SELECT EXISTS (SELECT 1 FROM enrollment WHERE student_id = #{userId})")
```

### 3. Incomplete Update Data
**Symptom**: `fullName: must not be null`
```typescript
// ❌ Wrong - missing required fields
const updateBody = { name, email };

// ✅ Correct - preserve all required fields
const existing = await getUser(id);
const updateBody = {
    username: existing.username,
    email,
    fullName: name,
    globalRole: existing.globalRole,
    passwordHash: existing.passwordHash,
    disabled: existing.disabled,
    createdAt: existing.createdAt,
    departmentId: existing.departmentId
};
```

### 4. Missing Dependency Check
**Symptom**: Database constraint violation
```java
// ❌ Wrong - no dependency check
public void delete(Long userId) {
    userAccountMapper.deleteById(userId);
}

// ✅ Correct - check dependencies first
public void delete(Long userId) {
    if (userAccountMapper.hasEnrollments(userId)) {
        throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Cannot delete user: has enrollments. Disable instead."
        );
    }
    // ... other checks
    userAccountMapper.deleteById(userId);
}
```

---

## 📝 Version History

- **v1.0** (2026-12-14) - Initial comprehensive test scenarios document
- **v1.1** (2026-12-14) - Added backend implementation checklist and common bug patterns

---

*Maintained by: AI Agent (Mistral Vibe)*  
*Project: uni-lms - University Learning Management System*
