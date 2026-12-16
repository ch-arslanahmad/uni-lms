// Shared in-memory cache of admin data fetched from the backend.

import { useSyncExternalStore } from "react";
import { adminApi } from "../api/admin";
import {
  Role,
  type DepartmentRow,
  type ProgramRow,
  type SubjectRow,
  type ProgramCurriculumRow,
  type AcademicTermRow,
  type SectionRow,
  type UserRow,
  type StudentRow,
  type TeacherRow,
} from "../models";
import { type ScheduleSlot } from "../mock/timetable";
import { type ExamDatesheetEntry } from "../mock/calendar";

export interface EnrolmentRow {
  id: number;
  studentId: number;
  course: string;
  semester: string;
  section: string;
}

export interface AdminState {
  departments: DepartmentRow[];
  programs: ProgramRow[];
  subjects: SubjectRow[];
  programCurriculums: ProgramCurriculumRow[];
  academicTerms: AcademicTermRow[];
  sections: SectionRow[];
  scheduleSlots: ScheduleSlot[];
  users: UserRow[];
  enrolments: EnrolmentRow[];
  teacherCourses: Record<number, string>;
  examDatesheet: ExamDatesheetEntry[];
  apiError: string | null;
}

const emptyState = (): AdminState => ({
  departments: [], programs: [], subjects: [], programCurriculums: [], academicTerms: [],
  sections: [], scheduleSlots: [], users: [], enrolments: [], teacherCourses: {},
  examDatesheet: [], apiError: null,
});

let state = emptyState();
const listeners = new Set<() => void>();

function commit(next: AdminState) {
  state = next;
  listeners.forEach((listener) => listener());
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function getAdminState(): AdminState {
  return state;
}

export function useAdminStore(): AdminState {
  return useSyncExternalStore(subscribe, getAdminState);
}

async function runMutation(promise: Promise<unknown>): Promise<string | null> {
  commit({ ...state, apiError: null });
  try {
    await promise;
    await hydrateAdminStore();
    return null;
  } catch (error: unknown) {
    const message = error instanceof Error ? error.message : "The server rejected the admin change.";
    await hydrateAdminStore();
    commit({ ...state, apiError: message });
    return message;
  }
}

function departmentIdFor(code: string): number | undefined {
  return (state.departments.find((d) => d.code === code) as (DepartmentRow & { departmentId?: number }) | undefined)?.departmentId;
}
function programIdFor(code: string): number | undefined {
  return (state.programs.find((p) => p.code === code) as (typeof state.programs[number] & { programId?: number }) | undefined)?.id;
}
function subjectIdFor(code: string): number | undefined {
  return (state.subjects.find((s) => s.code === code) as (SubjectRow & { subjectId?: number }) | undefined)?.id;
}
function semesterIdFor(name: string): number | undefined {
  return (state.academicTerms.find((t) => t.name === name) as (AcademicTermRow & { semesterId?: number }) | undefined)?.id;
}

/** Hydrate the store from live backend APIs (role-safe via allSettled). */
export async function hydrateAdminStore(): Promise<void> {
  const [
    deptsRes,
    usersRes,
    progsRes,
    subjsRes,
    curriculaRes,
    semsRes,
    secsRes,
    teacherSecsRes,
    enrollmentsRes,
    timetableRes,
  ] = await Promise.allSettled([
    adminApi.listDepartments(),
    adminApi.listUsers(),
    adminApi.listPrograms(),
    adminApi.listSubjects(),
    adminApi.listCurricula(),
    adminApi.listSemesters(),
    adminApi.listSections(),
    adminApi.listTeacherSections(),
    adminApi.listEnrollments(),
    adminApi.listTimetable(),
  ]);

  const next: AdminState = emptyState();
  if (deptsRes.status === "fulfilled" && Array.isArray(deptsRes.value)) {
    next.departments = deptsRes.value.map((d: any) => ({
      departmentId: d.departmentId, code: d.departmentCode, name: d.departmentName,
      courses: d.courseCount ?? 0, teachers: d.teacherCount ?? 0, students: d.studentCount ?? 0,
    }));
  }
  if (usersRes.status === "fulfilled" && Array.isArray(usersRes.value)) {
    next.users = usersRes.value.map((u: any) => {
      const department = next.departments.find((d: any) => d.departmentId === u.departmentId);
      return { id: u.userId, name: u.fullName, email: u.email,
        role: String(u.globalRole ?? "STUDENT").toLowerCase() as Role,
        department: department?.code ?? "ALL", username: u.username, disabled: u.disabled,
        departmentId: u.departmentId };
    });
  }
  if (progsRes.status === "fulfilled" && Array.isArray(progsRes.value)) {
    next.programs = progsRes.value.map((p: any) => ({
      id: p.programId, departmentCode: next.departments.find((d: any) => d.departmentId === p.departmentId)?.code ?? "",
      code: p.programCode, name: p.name, programType: p.programType, durationYears: p.durationYears,
      totalSemesters: p.totalSemesters,
    }));
  }
  if (subjsRes.status === "fulfilled" && Array.isArray(subjsRes.value)) {
    next.subjects = subjsRes.value.map((s: any) => ({ id: s.subjectId, departmentCode: s.departmentCode ??
      next.departments.find((d: any) => d.departmentId === s.departmentId)?.code ?? "",
      code: s.code, title: s.title, creditHours: s.creditHours }));
  }
  if (curriculaRes.status === "fulfilled" && Array.isArray(curriculaRes.value)) {
    next.programCurriculums = curriculaRes.value.map((c: any) => ({ id: c.programCurriculumId,
      programCode: next.programs.find((p) => p.id === c.programId)?.code ?? "",
      subjectCode: c.subjectCode ?? next.subjects.find((s) => s.id === c.subjectId)?.code ?? "",
      semesterNumber: c.programSemesterNo }));
  }
  if (semsRes.status === "fulfilled" && Array.isArray(semsRes.value)) {
    next.academicTerms = semsRes.value.map((s: any) => ({ id: s.semesterId,
      name: `Semester ${s.semesterNo}${s.termYear ? ` (${s.termYear})` : ""}`, startDate: s.startDate, endDate: s.endDate,
      isActive: s.isCurrent, datesheetPublished: s.datesheetPublished }));
  }
  if (secsRes.status === "fulfilled" && Array.isArray(secsRes.value)) {
    next.sections = secsRes.value.map((s: any) => ({ id: s.sectionId,
      subjectCode: s.subjectCode ?? next.subjects.find((sub) => sub.id === s.subjectId)?.code ?? "",
      termName: s.termName ?? next.academicTerms.find((term) => term.id === s.semesterId)?.name ?? "",
      programCode: s.programCode ?? next.programs.find((program) => program.id === s.programId)?.code ?? "",
      code: s.sectionCode, teacherName: s.teacherName ?? "", enrolledCount: s.enrolledCount ?? 0,
      subjectId: s.subjectId, semesterId: s.semesterId, programId: s.programId }));
  }
  if (teacherSecsRes.status === "fulfilled" && Array.isArray(teacherSecsRes.value)) {
    const map: Record<number, string> = {};
    for (const ts of teacherSecsRes.value) {
      const section = next.sections.find((item: any) => item.id === ts.sectionId);
      const teacher = next.users.find((item: any) => item.id === ts.teacherId);
      if (ts.teacherId && section) {
        map[ts.teacherId] = map[ts.teacherId] ? `${map[ts.teacherId]}, ${section.programCode}-${section.code}` : `${section.programCode}-${section.code}`;
        section.teacherName = teacher?.name ?? "";
      }
    }
    next.teacherCourses = map;
  }
  if (enrollmentsRes.status === "fulfilled" && Array.isArray(enrollmentsRes.value)) {
    next.enrolments = enrollmentsRes.value.map((e: any) => {
      const section = next.sections.find((item: any) => item.id === e.sectionId);
      return { id: e.enrollmentId, studentId: e.studentId,
        course: e.subjectCode ?? section?.subjectCode ?? "", semester: e.termName ?? section?.termName ?? "",
        section: section?.code ?? "", sectionId: e.sectionId };
    });
  }
  if (timetableRes.status === "fulfilled" && Array.isArray(timetableRes.value)) {
    next.scheduleSlots = timetableRes.value.map((slot: any) => {
      const section = next.sections.find((item: any) => item.id === slot.sectionId);
      const curriculum = section && next.programCurriculums.find((item) => item.programCode === section.programCode && item.subjectCode === section.subjectCode);
      const teacher = next.users.find((item: any) => item.id === slot.teacherId);
      const [start = "", end = ""] = [slot.startTime, slot.endTime].map((value) => String(value ?? "").slice(0, 5));
      return { id: slot.slotId, sectionCode: section ? `${section.programCode}-${curriculum?.semesterNumber ?? "?"}${section.code}` : "",
        subjectCode: section?.subjectCode ?? "", teacherName: teacher?.name ?? "", room: slot.room ?? "",
        dayOfWeek: String(slot.dayOfWeek).toLowerCase().replace(/^./, (letter) => letter.toUpperCase()) as ScheduleSlot["dayOfWeek"], timeSlot: `${start} - ${end}`, sectionId: slot.sectionId,
        teacherId: slot.teacherId, effectiveFrom: slot.effectiveFrom, effectiveUntil: slot.effectiveUntil };
    });
  }
  let datesheetLoadFailed = false;
  if (secsRes.status === "fulfilled" && Array.isArray(secsRes.value)) {
    const datesheetResponses = await Promise.allSettled(
      secsRes.value
        .map((section: any) => section.sectionId)
        .filter((sectionId: unknown): sectionId is number => typeof sectionId === "number")
        .map((sectionId) => adminApi.listSectionDatesheet(sectionId)),
    );
    datesheetLoadFailed = datesheetResponses.some((result) => result.status === "rejected");
    next.examDatesheet = datesheetResponses
      .filter((result): result is PromiseFulfilledResult<any[]> => result.status === "fulfilled")
      .flatMap((result) => result.value)
      .map((entry: any) => ({
        id: entry.examDatesheetId,
        examType: String(entry.examType).toLowerCase() as ExamDatesheetEntry["examType"],
        sectionId: entry.sectionId,
        subjectCode: next.sections.find((section) => section.id === entry.sectionId)?.subjectCode ?? entry.subjectCode ?? "",
        subjectTitle: next.subjects.find((subject) => subject.code === next.sections.find((section) => section.id === entry.sectionId)?.subjectCode)?.title ?? entry.subjectTitle ?? "",
        examDate: entry.examDate,
        dayOfWeek: entry.dayOfWeek ?? dayOfWeekFor(entry.examDate),
        timeSlot: `${String(entry.startTime).slice(0, 5)} - ${String(entry.endTime).slice(0, 5)}`,
      }));
  }
  const failed = [deptsRes, usersRes, progsRes, subjsRes, curriculaRes, semsRes, secsRes,
    teacherSecsRes, enrollmentsRes, timetableRes].some((result) => result.status === "rejected") || datesheetLoadFailed;
  next.apiError = failed ? "Some admin data could not be loaded from the server. Check API access and refresh." : null;
  commit(next);
}

/** Disable a user account through the backend's DELETE (soft-delete) operation. */
export async function deleteUser(userId: number): Promise<string | null> {
  return runMutation(adminApi.deleteUser(userId));
}

/** Create or update a user account via the admin API. */
export async function saveUser(userId: number, input: Record<string, unknown>): Promise<string | null> {
  const name = typeof input.name === "string" ? input.name.trim() : "";
  const email = typeof input.email === "string" ? input.email.trim() : "";
  const role = typeof input.role === "string" ? input.role.toLowerCase() : "student";
  const departmentCode = typeof input.department === "string" ? input.department : null;
  const disabled = typeof input.disabled === "string" ? input.disabled === "true" : Boolean(input.disabled);

  // Validation
  if (!name) return "Name is required.";
  if (!email) return "Email is required.";
  if (!/^[^@]+@[^@]+\.[^@]+$/.test(email)) return "Please enter a valid email address.";
  if (!["student", "teacher", "admin"].includes(role)) return "Role must be student, teacher, or admin.";

  if (userId) {
    // For updates, fetch existing user to preserve required fields
    let existing: any;
    try {
      existing = await adminApi.getUser(userId);
    } catch (e) {
      return "User not found.";
    }

    const departmentId = departmentCode ? state.departments.find((d) => d.code === departmentCode)?.departmentId : existing.departmentId;

    // Default bcrypt hash for Pass@123 - backend UPDATE SQL ignores passwordHash
    const DEFAULT_HASH = "$2b$10$ayP8bz3YDe/XfqqMYknbwuuk0W/bUUDrMQ.ke1NO5RLAUHrGnlzKy";

    // Construct update body with all required fields
    // Note: Backend UPDATE SQL ignores passwordHash and createdAt, but OpenAPI requires them
    const updateBody: Record<string, unknown> = {
      username: existing.username,
      email,
      fullName: name,
      globalRole: role,
      passwordHash: existing.passwordHash || DEFAULT_HASH,  // Valid bcrypt hash
      disabled,
      createdAt: existing.createdAt || new Date().toISOString(),
      departmentId,
    };
    return runMutation(adminApi.updateUser(userId, updateBody));
  }

  // For create, we need all required fields
  const departmentId = departmentCode ? state.departments.find((d) => d.code === departmentCode)?.departmentId : null;
  if (!departmentId && role !== "admin") return "Department is required for non-admin users.";

  // For new users, generate username from email and use default password hash
  const username = email.split("@")[0];
  const newUserBody: Record<string, unknown> = {
    username,
    email,
    fullName: name,
    globalRole: role,
    passwordHash: "$2b$10$ayP8bz3YDe/XfqqMYknbwuuk0W/bUUDrMQ.ke1NO5RLAUHrGnlzKy",
    disabled,
    createdAt: new Date().toISOString(),
    departmentId,
  };

  return runMutation(adminApi.createUser(newUserBody));
}

/** Publish (or retract) the mid/final datesheet for one semester. */
export async function setDatesheetPublished(semesterId: number, published: boolean): Promise<string | null> {
  if (!state.academicTerms.some((term) => term.id === semesterId))
    return "The selected semester is not linked to a server record.";
  return runMutation(published ? adminApi.publishDatesheet(semesterId) : adminApi.retractDatesheet(semesterId));
}

// Derived views (computed, never stored — no duplicated state)
// ---------------------------------------------------------------------------

export function departmentRowsWithCounts(s: AdminState): DepartmentRow[] {
  return s.departments.map((d) => ({
    ...d,
    courses: s.subjects.filter((sub) => sub.departmentCode === d.code).length,
    teachers: s.users.filter((u) => u.role === Role.teacher && u.department === d.code).length,
    students: s.users.filter((u) => u.role === Role.student && u.department === d.code).length,
  }));
}

export function studentRows(s: AdminState): StudentRow[] {
  return s.users
    .filter((u) => u.role === Role.student)
    .map((u) => {
      const enrolment = s.enrolments.find((e) => e.studentId === u.id);
      return {
        id: u.id,
        name: u.name,
        email: u.email,
        department: u.department,
        course: enrolment?.course ?? "—",
        semester: enrolment?.semester ?? "—",
        section: enrolment?.section ?? "—",
      };
    });
}

export function teacherRows(s: AdminState): TeacherRow[] {
  return s.users
    .filter((u) => u.role === Role.teacher)
    .map((u) => ({
      id: u.id,
      name: u.name,
      email: u.email,
      department: u.department,
      courses: s.teacherCourses[u.id] ?? "—",
    }));
}

// ---------------------------------------------------------------------------
// FR18 — academic structure CRUD. Each action returns an error string or null.
// ---------------------------------------------------------------------------

export async function saveDepartment(name: string, code: string, originalCode?: string): Promise<string | null> {
  const trimmedName = name.trim();
  const trimmedCode = code.trim().toUpperCase();
  if (!trimmedName || !trimmedCode) return "Code and name are required.";
  const clash = state.departments.find(
    (d) => d.code === trimmedCode && d.code !== originalCode,
  );
  if (clash) return `Department code "${trimmedCode}" already exists.`;
  if (originalCode) {
    const existing = state.departments.find((d) => d.code === originalCode) as (DepartmentRow & { departmentId?: number }) | undefined;
    if (!existing?.departmentId) return "Department is not linked to a server record. Refresh the page and try again.";
    return runMutation(adminApi.updateDepartment(existing.departmentId, { departmentCode: trimmedCode, departmentName: trimmedName }));
  } else {
    return runMutation(adminApi.createDepartment({ departmentCode: trimmedCode, departmentName: trimmedName }));
  }
}

export async function deleteDepartment(code: string): Promise<string | null> {
  if (state.subjects.some((s) => s.departmentCode === code))
    return "Cannot delete: subjects still belong to this department.";
  if (state.programs.some((p) => p.departmentCode === code))
    return "Cannot delete: programs still belong to this department.";
  if (state.users.some((u) => u.department === code))
    return "Cannot delete: users still belong to this department.";
  const existing = state.departments.find((d) => d.code === code) as (DepartmentRow & { departmentId?: number }) | undefined;
  if (existing?.departmentId) {
    return runMutation(adminApi.deleteDepartment(existing.departmentId));
  }
  return "Department is not linked to a server record. Refresh the page and try again.";
}

export async function saveProgram(
  input: { departmentCode: string; code: string; name: string; programType: string; durationYears: number },
  originalCode?: string,
): Promise<string | null> {
  const code = input.code.trim().toUpperCase();
  const name = input.name.trim();
  const programType = input.programType.trim().toLowerCase();
  if (!code || !name) return "Program code and name are required.";
  if (!state.departments.some((department) => department.code === input.departmentCode))
    return "Select a valid department.";
  if (!/^(bs|ms|mphil|phd)$/.test(programType))
    return "Select a valid program type.";
  if (!Number.isInteger(input.durationYears) || input.durationYears < 1)
    return "Duration must be a whole number greater than zero.";
  if (state.programs.some((program) => program.code.toUpperCase() === code && program.code !== originalCode))
    return `Program code \"${code}\" already exists.`;

  const existing = originalCode ? state.programs.find((program) => program.code === originalCode) : undefined;
  if (originalCode && !existing?.id)
    return "Program is not linked to a server record. Refresh the page and try again.";
  const departmentId = departmentIdFor(input.departmentCode);
  if (departmentId == null) return "Department is not linked to a server record. Refresh the page and try again.";
  const write = {
    departmentId,
    programCode: code,
    name,
    programType,
    durationYears: input.durationYears,
    totalSemesters: input.durationYears * 2,
  };
  return runMutation(existing ? adminApi.updateProgram(existing.id, write) : adminApi.createProgram(write));
}

export async function deleteProgram(code: string): Promise<string | null> {
  if (state.programCurriculums.some((entry) => entry.programCode === code))
    return "Cannot delete: curriculum entries still belong to this program.";
  if (state.sections.some((section) => section.programCode === code))
    return "Cannot delete: sections still belong to this program.";
  const existing = state.programs.find((program) => program.code === code);
  return existing ? runMutation(adminApi.deleteProgram(existing.id)) : "Program is not linked to a server record. Refresh the page and try again.";
}

export async function saveSubject(
  input: { code: string; title: string; departmentCode: string; creditHours: number },
  originalCode?: string,
): Promise<string | null> {
  const code = input.code.trim().toUpperCase();
  const title = input.title.trim();
  if (!code || !title) return "Code and title are required.";
  if (!state.departments.some((d) => d.code === input.departmentCode))
    return "Select a valid department.";
  if (!Number.isInteger(input.creditHours) || input.creditHours < 1 || input.creditHours > 6)
    return "Credit hours must be a whole number between 1 and 6.";
  if (state.subjects.some((s) => s.code === code && s.code !== originalCode))
    return `Subject code "${code}" already exists.`;
  const existing = state.subjects.find((subject) => subject.code === originalCode);
  const departmentId = departmentIdFor(input.departmentCode);
  if (departmentId == null) return "Department is not linked to a server record. Refresh the page and try again.";
  const write = { departmentId, code, title, creditHours: input.creditHours };
  return runMutation(existing ? adminApi.updateSubject(existing.id, write) : adminApi.createSubject(write));
}

export async function deleteSubject(code: string): Promise<string | null> {
  if (state.programCurriculums.some((c) => c.subjectCode === code))
    return "Cannot delete: subject is used in a program curriculum.";
  if (state.sections.some((s) => s.subjectCode === code))
    return "Cannot delete: sections of this subject exist.";
  const existing = state.subjects.find((subject) => subject.code === code);
  return existing ? runMutation(adminApi.deleteSubject(existing.id)) : "Subject is not linked to a server record. Refresh the page and try again.";
}

export async function saveTerm(
  input: { name: string; startDate: string; endDate: string; isActive: boolean },
  originalName?: string,
): Promise<string | null> {
  const name = input.name.trim();
  if (!name) return "Term name is required.";
  if (!input.startDate || !input.endDate) return "Start and end dates are required.";
  if (input.startDate > input.endDate) return "Start date must be on or before the end date.";

  const semesterMatch = /^semester\s+(\d+)$/i.exec(name);
  if (!semesterMatch) return 'Name the term as "Semester 1", "Semester 2", and so on; the API stores a semester number, not a custom term name.';
  const semesterNo = Number(semesterMatch[1]);
  if (!Number.isInteger(semesterNo) || semesterNo < 1 || semesterNo > 12)
    return "Semester number must be between 1 and 12.";

  const parsedStart = new Date(`${input.startDate}T00:00:00.000Z`);
  if (Number.isNaN(parsedStart.getTime()) || parsedStart.toISOString().slice(0, 10) !== input.startDate)
    return "Enter a valid start date.";
  const month = parsedStart.getUTCMonth() + 1;
  const season = month <= 3 ? "winter" : month <= 6 ? "spring" : month <= 9 ? "summer" : "fall";
  const termYear = `${season}-${parsedStart.getUTCFullYear()}`;
  const generatedName = `Semester ${semesterNo} (${termYear})`;

  const existing = originalName ? state.academicTerms.find((term) => term.name === originalName) : undefined;
  if (originalName && !existing?.id)
    return "Term is not linked to a server record. Refresh the page and try again.";
  if (state.academicTerms.some((term) => term.name === generatedName && term.id !== existing?.id))
    return `${generatedName} already exists.`;

  const body = { semesterNo, startDate: input.startDate, endDate: input.endDate, isCurrent: input.isActive };
  return runMutation(existing ? adminApi.updateSemester(existing.id, body) : adminApi.createSemester(body));
}

export async function deleteTerm(name: string): Promise<string | null> {
  if (state.sections.some((s) => s.termName === name))
    return "Cannot delete: sections exist for this term.";
  const existing = state.academicTerms.find((term) => term.name === name);
  return existing ? runMutation(adminApi.deleteSemester(existing.id)) : "Term is not linked to a server record. Refresh the page and try again.";
}

export async function saveSection(
  input: { subjectCode: string; termName: string; programCode: string; code: string; teacherName?: string },
  id?: number,
): Promise<string | null> {
  const code = input.code.trim().toUpperCase();
  if (!code) return "Section code is required.";
  if (!state.subjects.some((s) => s.code === input.subjectCode)) return "Select a valid subject.";
  if (!state.academicTerms.some((t) => t.name === input.termName)) return "Select a valid term.";
  if (!state.programs.some((p) => p.code === input.programCode)) return "Select a valid program.";
  const clash = state.sections.find(
    (s) =>
      s.id !== id &&
      s.subjectCode === input.subjectCode &&
      s.termName === input.termName &&
      s.programCode === input.programCode &&
      s.code === code,
  );
  if (clash) return `Section ${input.programCode} ${input.subjectCode}-${code} already exists for ${input.termName}.`;
  const write = {
    subjectId: subjectIdFor(input.subjectCode), semesterId: semesterIdFor(input.termName),
    programId: programIdFor(input.programCode), sectionCode: code,
  };
  if (!write.subjectId || !write.semesterId || !write.programId)
    return "The selected subject, term, or program is not linked to a server record.";
  const save = id != null ? adminApi.updateSection(id, write) : adminApi.createSection(write);
  return runMutation(save.then(async (created: any) => {
    const sectionId = id ?? created?.sectionId;
    if (!sectionId) return;
    const assignments = await adminApi.listTeacherSections();
    const current = assignments.filter((item: any) => item.sectionId === sectionId);
    await Promise.all(current.map((item: any) => adminApi.unassignTeacher(item.teacherSectionId)));
    if (input.teacherName) {
      const teacher = state.users.find((user) => user.name === input.teacherName && user.role === Role.teacher);
      const admin = state.users.find((user) => user.role === Role.admin);
      if (!teacher || !admin) throw new Error("Teacher assignment needs a valid teacher and admin account.");
      await adminApi.assignTeacher({ sectionId, teacherId: teacher.id, assignedBy: admin.id, assignedAt: new Date().toISOString() });
    }
  }));
}

export function deleteSection(id: number): Promise<string | null> {
  return runMutation(adminApi.deleteSection(id));
}

export async function saveCurriculumEntry(input: {
  programCode: string;
  subjectCode: string;
  semesterNumber: number;
}): Promise<string | null> {
  const program = state.programs.find((p) => p.code === input.programCode);
  if (!program) return "Select a valid program.";
  if (!state.subjects.some((s) => s.code === input.subjectCode)) return "Select a valid subject.";
  if (
    !Number.isInteger(input.semesterNumber) ||
    input.semesterNumber < 1 ||
    input.semesterNumber > program.totalSemesters
  )
    return `Semester must be between 1 and ${program.totalSemesters}.`;
  if (
    state.programCurriculums.some(
      (c) => c.programCode === input.programCode && c.subjectCode === input.subjectCode,
    )
  )
    return "This subject is already in the program curriculum.";
  const programId = programIdFor(input.programCode);
  const subjectId = subjectIdFor(input.subjectCode);
  if (!programId || !subjectId) return "The selected program or subject is not linked to a server record.";
  return runMutation(adminApi.createCurriculum({ programId, subjectId, programSemesterNo: input.semesterNumber }));
}

export function deleteCurriculumEntry(id: number): Promise<string | null> {
  return runMutation(adminApi.deleteCurriculum(id));
}

// ---------------------------------------------------------------------------
// FR19 — recurring class schedules with basic overlap validation (§13)
// ---------------------------------------------------------------------------

export async function saveSlot(input: Omit<ScheduleSlot, "id">, id?: number): Promise<string | null> {
  if (!input.subjectCode || !input.teacherName || !input.room.trim())
    return "Subject, teacher and room are all required.";
  if (!input.sectionCode) return "Select a class first.";
  const classMatch = /^([A-Z]+)-(\d+)([A-Z])$/i.exec(input.sectionCode);
  const section = classMatch ? state.sections.find((row) => row.programCode === classMatch[1] && row.code === classMatch[3] &&
    row.subjectCode === input.subjectCode &&
    state.programCurriculums.some((entry) => entry.programCode === row.programCode && entry.subjectCode === row.subjectCode && entry.semesterNumber === Number(classMatch[2]))) as (SectionRow & { semesterId?: number }) | undefined : undefined;
  const sectionId = section?.id;
  const examConflict = state.examDatesheet.find(
    (e) =>
      sectionId !== null &&
      e.sectionId === sectionId &&
      e.dayOfWeek === input.dayOfWeek &&
      (e.examType === "midterm" || e.examType === "final"),
  );
  if (examConflict) {
    return `Cannot schedule a recurring class on ${input.dayOfWeek}: ${input.sectionCode} has ${examConflict.examType} (${examConflict.subjectCode}) on ${examConflict.examDate}.`;
  }

  const conflict = state.scheduleSlots.find(
    (s) =>
      s.id !== id &&
      s.dayOfWeek === input.dayOfWeek &&
      s.timeSlot === input.timeSlot &&
      (s.teacherName === input.teacherName ||
        s.room === input.room.trim() ||
        s.sectionCode === input.sectionCode),
  );
  if (conflict) {
    const reason =
      conflict.teacherName === input.teacherName
        ? `teacher ${conflict.teacherName} is already teaching`
        : conflict.room === input.room.trim()
          ? `room ${conflict.room} is already booked`
          : `class ${conflict.sectionCode} already has a slot`;
    return `Conflict on ${input.dayOfWeek} ${input.timeSlot}: ${reason} (${conflict.subjectCode}).`;
  }
  if (!sectionId) return `Class ${input.sectionCode} is not linked to a server section.`;
  const teacher = state.users.find((user) => user.name === input.teacherName && user.role === Role.teacher);
  if (!teacher) return "Select a teacher account that exists on the server.";
  const semester = state.academicTerms.find((term) => term.name === section.termName);
  const to24Hour = (value: string) => {
    const [hourText, minute = "00"] = value.trim().split(":");
    let hour = Number(hourText);
    if (hour >= 1 && hour <= 4) hour += 12;
    return `${String(hour).padStart(2, "0")}:${minute}:00`;
  };
  const [start, end] = input.timeSlot.split(" - ").map((value) => value.trim());
  if (!start || !end || !semester?.startDate) return "The time or semester dates are not available from the server.";
  const body = { sectionId, teacherId: teacher.id, dayOfWeek: input.dayOfWeek.toLowerCase(),
    startTime: to24Hour(start), endTime: to24Hour(end), room: input.room.trim(), effectiveFrom: semester.startDate };
  return runMutation(id != null ? adminApi.updateTimetableSlot(id, body) : adminApi.createTimetableSlot(body));
}

export function deleteSlot(id: number): Promise<string | null> {
  return runMutation(adminApi.deleteTimetableSlot(id));
}

// ---------------------------------------------------------------------------
// FR24 — admin-owned mid/final exam datesheet
// ---------------------------------------------------------------------------

export function dayOfWeekFor(date: string): string {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) return "";
  return new Date(`${date}T00:00:00`).toLocaleDateString("en-US", { weekday: "long" });
}

export async function saveDatesheetEntry(
  input: Omit<ExamDatesheetEntry, "id" | "dayOfWeek">,
  id?: number,
): Promise<string | null> {
  if (!input.subjectCode.trim() || !input.subjectTitle.trim() || !input.sectionId)
    return "Subject code, subject title and class section are required.";
  if (!/^\d{4}-\d{2}-\d{2}$/.test(input.examDate)) return "Choose a valid exam date.";
  if (!input.timeSlot.trim()) return "Time window is required.";

  const duplicate = state.examDatesheet.find(
    (e) =>
      e.id !== id &&
      e.examType === input.examType &&
      e.sectionId === input.sectionId &&
      e.subjectCode.toUpperCase() === input.subjectCode.toUpperCase(),
  );
  if (duplicate) return "That subject already has an entry for this exam type in this class.";

  const section = state.sections.find((row) => row.id === input.sectionId) as (SectionRow & { semesterId?: number }) | undefined;
  if (!section?.semesterId) return "The selected section is not linked to a server semester.";
  const [startTime, endTime] = input.timeSlot.split(" - ").map((value) => value.trim());
  if (!startTime || !endTime) return "Enter the exam time as start - end.";
  const write = { examType: input.examType, examDate: input.examDate,
    startTime: `${startTime}:00`, endTime: `${endTime}:00`, room: "TBD" };
  return runMutation(id == null
    ? adminApi.createDatesheetEntry(section.id, write)
    : adminApi.updateDatesheetEntry(id, write));
}

export function deleteDatesheetEntry(id: number): Promise<string | null> {
  return runMutation(adminApi.deleteDatesheetEntry(id));
}
