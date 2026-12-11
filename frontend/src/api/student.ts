import { http } from "./http";

export interface StudentAssignment {
  assignmentId: number;
  sectionId: number;
  gradingWeightId: number;
  title: string;
  instructions?: string;
  maxMarks: number;
  opensAt: string;
  deadline: string;
  publishedAt?: string | null;
  createdBy?: number;
}

export type StudentSubmissionMode = "upload" | "physical";

export interface StudentAssignmentSubmission {
  submissionId: number;
  assignmentId: number;
  studentId: number;
  submissionMode: StudentSubmissionMode;
  firstSubmittedAt: string;
  submittedAt: string;
  isLocked?: boolean;
}

export interface StudentRequirement {
  requirementId: number;
  assignmentId?: number | null;
  assessmentId?: number | null;
  requirementType: string;
  isRequired: boolean;
}

export const studentApi = {
  // Sections & Schedule
  listSections: () => http.get<any[]>("/api/sections"),
  listTimetable: () => http.get<any[]>("/api/timetable"),
  listDatesheet: () => http.get<any[]>("/api/datesheet"),

  // Section content
  listAnnouncements: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/announcements`),
  listMaterials: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/materials`),
  listEvents: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/events`),
  listAssignments: (sectionId: number) => http.get<StudentAssignment[]>(`/api/sections/${sectionId}/assignments`),
  getAssignment: (assignmentId: number) => http.get<StudentAssignment>(`/api/assignments/${assignmentId}`),
  listAssignmentRequirements: (assignmentId: number) =>
    http.get<StudentRequirement[]>(`/api/assignments/${assignmentId}/requirements`),
  listAssessments: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/assessments`),

  // Questions
  listQuestions: (sectionId: number) => http.get<any[]>(`/api/sections/${sectionId}/questions`),
  askQuestion: (sectionId: number, body: { question: string }) =>
    http.post<any>(`/api/sections/${sectionId}/questions`, body),

  // Assignment Submissions
  listAssignmentSubmissions: (assignmentId: number) =>
    http.get<StudentAssignmentSubmission[]>(`/api/assignments/${assignmentId}/submissions`),
  submitAssignment: (assignmentId: number, body: {
    submissionMode: StudentSubmissionMode;
    firstSubmittedAt: string;
    submittedAt: string;
  }) => http.post<StudentAssignmentSubmission>(`/api/assignments/${assignmentId}/submissions`, body),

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
