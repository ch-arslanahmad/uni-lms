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
export interface StudentFileRecord { fileRecordId: number; originalName: string; mimeType: string; byteSize: number; }

export interface StudentRequirement {
  requirementId: number;
  assignmentId?: number | null;
  assessmentId?: number | null;
  requirementType: string;
  isRequired: boolean;
}

export interface StudentSection { sectionId: number; subjectId?: number; subjectCode?: string | null; subjectTitle?: string | null; sectionCode: string; termName?: string | null; semesterId?: number; teacherName?: string | null; programCode?: string | null; enrolledCount?: number; resultsPublishedAt?: string | null; }
export interface StudentSemester { semesterId: number; semesterNo: number; termYear?: string | null; startDate?: string; endDate?: string; isCurrent?: boolean; }
export interface StudentAssessment { assessmentId: number; sectionId: number; title: string; kind: "quiz" | "midterm" | "final" | "project"; mode: "mcq" | "upload" | "paper"; opensAt: string; deadline: string; maxMarks: number; physicalRoom?: string | null; }
export interface StudentCourseEvent { eventId: number; sectionId: number; title: string; startAt: string; endAt: string; }
export interface StudentResultCourse { sectionId: number; sectionCode: string; subjectCode?: string | null; subjectTitle?: string | null; semesterId: number; semesterNo?: number | null; termName?: string | null; creditHours: number; coursePercent: number; gradeLetter: string; gradePoints: number; final: boolean; resultsPublishedAt?: string | null; }
export interface StudentResultSemester { semesterId: number; semesterNo?: number | null; termName?: string | null; totalCredits: number; totalQualityPoints: number; semesterGpa: number; }
export interface StudentResults { studentId: number; fullName: string; totalCredits: number; totalQualityPoints: number; cgpa: number; courses: StudentResultCourse[]; semesters: StudentResultSemester[]; }
export interface StudentQuestionRecord { questionId: number; sectionId: number; assignmentId?: number | null; assessmentId?: number | null; studentId: number; title: string; body: string; visibility: "public" | "private"; createdAt: string; reply?: { body: string; createdAt: string } | null; }
export interface StudentTimetableRecord { slotId: number; sectionId: number; teacherId: number; room?: string | null; dayOfWeek: "monday" | "tuesday" | "wednesday" | "thursday" | "friday"; startTime: string; endTime: string; }
export interface StudentDatesheetRecord { examDatesheetId: number; semesterId: number; sectionId: number; examType: "midterm" | "final"; examDate: string; dayOfWeek: string; startTime: string; endTime: string; room: string; classCode: string; subjectCode: string; subjectTitle: string; }
export interface StudentMaterial { materialId: number; sectionId: number; name: string; materialType: "link" | "file"; externalUrl?: string | null; fileId?: number | null; }
export interface StudentAnnouncement { announcementId: number; sectionId: number; title: string; body: string; createdAt: string; }

export const studentApi = {
  // Sections & Schedule
  listSections: () => http.get<StudentSection[]>("/api/sections"),
  listSemesters: () => http.get<StudentSemester[]>("/api/semesters"),
  getSection: (sectionId: number) => http.get<StudentSection>(`/api/sections/${sectionId}`),
  listTimetable: () => http.get<StudentTimetableRecord[]>("/api/timetable"),
  listDatesheet: () => http.get<StudentDatesheetRecord[]>("/api/datesheet"),

  // Section content
  listAnnouncements: (sectionId: number) => http.get<StudentAnnouncement[]>(`/api/sections/${sectionId}/announcements`),
  listMaterials: (sectionId: number) => http.get<StudentMaterial[]>(`/api/sections/${sectionId}/materials`),
  listEvents: (sectionId: number) => http.get<StudentCourseEvent[]>(`/api/sections/${sectionId}/events`),
  listAssignments: (sectionId: number) => http.get<StudentAssignment[]>(`/api/sections/${sectionId}/assignments`),
  getAssignment: (assignmentId: number) => http.get<StudentAssignment>(`/api/assignments/${assignmentId}`),
  listAssignmentRequirements: (assignmentId: number) =>
    http.get<StudentRequirement[]>(`/api/assignments/${assignmentId}/requirements`),
  listAssessments: (sectionId: number) => http.get<StudentAssessment[]>(`/api/sections/${sectionId}/assessments`),
  getAssessment: (assessmentId: number) => http.get<StudentAssessment>(`/api/assessments/${assessmentId}`),

  // Questions
  listQuestions: (sectionId: number) => http.get<StudentQuestionRecord[]>(`/api/sections/${sectionId}/questions`),
  askQuestion: (sectionId: number, body: { title: string; body: string; visibility: "public" | "private"; assignmentId?: number; assessmentId?: number }) =>
    http.post<StudentQuestionRecord>(`/api/sections/${sectionId}/questions`, body),

  // Assignment Submissions
  listAssignmentSubmissions: (assignmentId: number) =>
    http.get<StudentAssignmentSubmission[]>(`/api/assignments/${assignmentId}/submissions`),
  listSubmissionFiles: (submissionId: number) =>
    http.get<StudentFileRecord[]>(`/api/submissions/${submissionId}/files`),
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
  getResults: (studentId: number) => http.get<StudentResults>(`/api/reports/students/${studentId}/results`),
};
