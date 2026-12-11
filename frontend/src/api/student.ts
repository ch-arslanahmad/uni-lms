import { http } from "./http";

export const studentApi = {
  // Sections & Schedule
  listSections: () => http.get<any[]>("/api/sections"),
  listTimetable: () => http.get<any[]>("/api/timetable"),
  listDatesheet: () => http.get<any[]>("/api/datesheet"),

  // Section content
  listAnnouncements: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/announcements`),
  listMaterials: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/materials`),
  listEvents: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/events`),
  listAssignments: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/assignments`),
  listAssessments: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/assessments`),

  // Questions
  listQuestions: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/questions`),
  askQuestion: (sectionId: number, body: { question: string }) =>
    http.post<any>(`/api/sections/${sectionId}/questions`, body),

  // Assignment Submissions
  submitAssignment: (assignmentId: number, body: Record<string, unknown>) =>
    http.post<any>(`/api/assignments/${assignmentId}/submissions`, body),

  // Assessment Attempts
  startAttempt: (assessmentId: number) => http.post<any>(`/api/assessments/${assessmentId}/attempts`),
  getAttempt: (attemptId: number) => http.get<any>(`/api/attempts/${attemptId}`),
  listAnswers: (attemptId: number) => http.get<any[]>(`/api/attempts/${attemptId}/answers`),
  saveAnswer: (attemptId: number, questionId: number, body: Record<string, unknown>) =>
    http.put<any>(`/api/attempts/${attemptId}/answers/${questionId}`, body),
  submitAttempt: (attemptId: number) => http.post<any>(`/api/attempts/${attemptId}/submit`),

  // Results
  getResults: (studentId: number) => http.get<any>(`/api/reports/students/${studentId}/results`),
};
