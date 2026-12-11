import { http } from "./http";

export const teacherApi = {
  // Announcements
  listAnnouncements: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/announcements`),
  createAnnouncement: (sectionId: number, body: Record<string, unknown>) =>
    http.post<any>(`/api/sections/${sectionId}/announcements`, body),
  deleteAnnouncement: (id: number) => http.delete(`/api/announcements/${id}`),

  // Materials
  listMaterials: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/materials`),
  createMaterial: (sectionId: number, body: Record<string, unknown>) =>
    http.post<any>(`/api/sections/${sectionId}/materials`, body),
  deleteMaterial: (id: number) => http.delete(`/api/materials/${id}`),

  // Events
  listEvents: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/events`),
  createEvent: (sectionId: number, body: Record<string, unknown>) =>
    http.post<any>(`/api/sections/${sectionId}/events`, body),
  deleteEvent: (id: number) => http.delete(`/api/events/${id}`),

  // Questions
  listQuestions: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/questions`),
  replyQuestion: (questionId: number, body: { reply: string }) =>
    http.put<any>(`/api/questions/${questionId}/reply`, body),

  // Grading weights
  listGradingWeights: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/grading-weight`),
  upsertGradingWeight: (sectionId: number, body: Record<string, unknown>) =>
    http.put<any>(`/api/sections/${sectionId}/grading-weight`, body),

  // Assignments & Submissions
  listAssignments: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/assignments`),
  createAssignment: (sectionId: number, body: Record<string, unknown>) =>
    http.post<any>(`/api/sections/${sectionId}/assignments`, body),
  listSubmissions: (assignmentId: number) => http.get<any[]>(`/api/assignments/${assignmentId}/submissions`),
  gradeSubmission: (submissionId: number, body: Record<string, unknown>) =>
    http.put<any>(`/api/submissions/${submissionId}/grade`, body),

  // Assessments & Attempts
  listAssessments: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/assessments`),
  createAssessment: (sectionId: number, body: Record<string, unknown>) =>
    http.post<any>(`/api/sections/${sectionId}/assessments`, body),
  listAttempts: (assessmentId: number) => http.get<any[]>(`/api/assessments/${assessmentId}/attempts`),
  gradeAttempt: (attemptId: number, body: Record<string, unknown>) =>
    http.put<any>(`/api/attempts/${attemptId}/grade`, body),

  // Results & Gradebook
  publishResults: (sectionId: number) => http.post<any>(`/api/sections/${sectionId}/results/publish`),
  retractResults: (sectionId: number) => http.post<any>(`/api/sections/${sectionId}/results/retract`),
  getGradebook: (sectionId: number) => http.get<any>(`/api/reports/sections/${sectionId}/gradebook`),
};
