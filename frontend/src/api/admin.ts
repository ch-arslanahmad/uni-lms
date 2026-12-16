import { http } from "./http";
import type { CsvDataType } from "../mock/csvTemplates";

export interface ExamDatesheetWrite {
  examType: "midterm" | "final" | "MIDTERM" | "FINAL";
  examDate: string;
  startTime: string;
  endTime: string;
  room: string;
}

export const adminApi = {
  // Departments
  listDepartments: () => http.get<any[]>("/api/departments"),
  createDepartment: (body: { departmentCode: string; departmentName: string }) => http.post<any>("/api/departments", body),
  updateDepartment: (id: number, body: { departmentCode?: string; departmentName?: string }) =>
    http.put<any>(`/api/departments/${id}`, body),
  deleteDepartment: (id: number) => http.delete(`/api/departments/${id}`),

  // Users
  listUsers: (role?: string) => http.get<any[]>(role ? `/api/users?globalRole=${encodeURIComponent(role)}` : "/api/users"),
  getUser: (id: number) => http.get<any>(`/api/users/${id}`),
  createUser: (body: Record<string, unknown>) => http.post<any>("/api/users", body),
  updateUser: (id: number, body: Record<string, unknown>) => http.put<any>(`/api/users/${id}`, body),
  deleteUser: (id: number) => http.delete(`/api/users/${id}`),

  // Programs
  listPrograms: () => http.get<any[]>("/api/programs"),
  createProgram: (body: Record<string, unknown>) => http.post<any>("/api/programs", body),
  updateProgram: (id: number, body: Record<string, unknown>) => http.put<any>(`/api/programs/${id}`, body),
  deleteProgram: (id: number) => http.delete(`/api/programs/${id}`),

  // Subjects
  listSubjects: () => http.get<any[]>("/api/subjects"),
  createSubject: (body: Record<string, unknown>) => http.post<any>("/api/subjects", body),
  updateSubject: (id: number, body: Record<string, unknown>) => http.put<any>(`/api/subjects/${id}`, body),
  deleteSubject: (id: number) => http.delete(`/api/subjects/${id}`),

  // Program Curricula
  listCurricula: (programId?: number) =>
    http.get<any[]>(programId ? `/api/program-curricula?programId=${programId}` : "/api/program-curricula"),
  createCurriculum: (body: Record<string, unknown>) => http.post<any>("/api/program-curricula", body),
  deleteCurriculum: (id: number) => http.delete(`/api/program-curricula/${id}`),

  // Semesters
  listSemesters: () => http.get<any[]>("/api/semesters"),
  createSemester: (body: Record<string, unknown>) => http.post<any>("/api/semesters", body),
  updateSemester: (id: number, body: Record<string, unknown>) => http.put<any>(`/api/semesters/${id}`, body),
  deleteSemester: (id: number) => http.delete(`/api/semesters/${id}`),

  // Sections
  listSections: () => http.get<any[]>("/api/sections"),
  createSection: (body: Record<string, unknown>) => http.post<any>("/api/sections", body),
  updateSection: (id: number, body: Record<string, unknown>) => http.put<any>(`/api/sections/${id}`, body),
  deleteSection: (id: number) => http.delete(`/api/sections/${id}`),

  // Teacher-Section assignments
  listTeacherSections: () => http.get<any[]>("/api/teacher-sections"),
  assignTeacher: (body: { teacherId: number; sectionId: number; assignedBy: number; assignedAt: string }) =>
    http.post<any>("/api/teacher-sections", body),
  unassignTeacher: (id: number) => http.delete(`/api/teacher-sections/${id}`),

  // Enrollments
  listEnrollments: () => http.get<any[]>("/api/enrollments"),
  createEnrollment: (body: { studentId: number; sectionId: number }) =>
    http.post<any>("/api/enrollments", body),
  deleteEnrollment: (id: number) => http.delete(`/api/enrollments/${id}`),

  // Timetable
  listTimetable: () => http.get<any[]>("/api/timetable"),
  createTimetableSlot: (body: Record<string, unknown>) => http.post<any>("/api/timetable", body),
  updateTimetableSlot: (id: number, body: Record<string, unknown>) =>
    http.put<any>(`/api/timetable/${id}`, body),
  deleteTimetableSlot: (id: number) => http.delete(`/api/timetable/${id}`),

  // Datesheet
  listSectionDatesheet: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/datesheet`),
  createDatesheetEntry: (sectionId: number, body: ExamDatesheetWrite) =>
    http.post<any>(`/api/sections/${sectionId}/datesheet`, body),
  updateDatesheetEntry: (id: number, body: ExamDatesheetWrite) =>
    http.put<any>(`/api/datesheet/${id}`, body),
  deleteDatesheetEntry: (id: number) => http.delete(`/api/datesheet/${id}`),
  publishDatesheet: (semesterId: number) => http.post<any>(`/api/semesters/${semesterId}/datesheet/publish`),
  retractDatesheet: (semesterId: number) => http.post<any>(`/api/semesters/${semesterId}/datesheet/retract`),

  // CSV Transfer
  importCsv: (type: CsvDataType, file: File) => {
    const form = new FormData();
    form.append("file", file);
    return http.post<any>(`/api/transfer/import/${type}`, form);
  },
  exportCsv: (type: CsvDataType) => http.get<string>(`/api/transfer/export/${type}`),
  downloadTemplate: (type: CsvDataType) => http.get<string>(`/api/transfer/templates/${type}`),
};
