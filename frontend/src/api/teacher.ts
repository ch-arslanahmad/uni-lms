import { http } from "./http";
import type {
  AssessmentAnswer,
  AssessmentAttempt,
  AssessmentQuestion,
  GradeCategory,
  SectionResultState,
  TeacherAnnouncement,
  TeacherAssessment,
  TeacherEvent,
  TeacherMaterial,
  TeacherQuestion,
  TeacherSubmission,
} from "../mock/teacher";
import type { TeacherSnapshot } from "./client";

export interface BackendSection { sectionId: number; subjectId: number; semesterId: number; programId: number; subjectTitle?: string | null; subjectCode?: string | null; programCode?: string | null; sectionCode: string; termName?: string | null; teacherName?: string | null; enrolledCount?: number | null; resultsPublishedAt?: string | null; }
export interface TeacherSectionRecord { sectionId: number; subjectId: number; semesterId: number; programId: number; sectionCode: string; subjectCode?: string | null; subjectTitle?: string | null; programCode?: string | null; termName?: string | null; teacherName?: string | null; enrolledCount?: number | null; }
export interface TeacherTimetableSlot { slotId: number; sectionId: number; teacherId: number; dayOfWeek: string; startTime: string; endTime: string; room?: string | null; effectiveFrom: string; effectiveUntil?: string | null; }
export interface BackendAnnouncement { announcementId: number; sectionId: number; title: string; body: string; createdAt: string; }
export interface BackendMaterial { materialId: number; sectionId: number; name: string; materialType: "link" | "file"; externalUrl?: string | null; fileId?: number | null; createdAt: string; }
export interface BackendEvent { eventId: number; sectionId: number; title: string; startAt: string; endAt: string; room?: string | null; }
interface BackendQuestion { questionId: number; sectionId: number; assignmentId?: number | null; assessmentId?: number | null; studentId: number; title: string; body: string; visibility: "public" | "private"; createdAt: string; reply?: { body: string; createdAt: string } | null; }
export interface BackendWeight { gradingWeightId: number; sectionId: number; categoryName: string; weightPercent: number; }
export interface BackendAssignment { assignmentId: number; sectionId: number; title: string; instructions?: string; maxMarks: number; opensAt: string; deadline: string; gradingWeightId: number; }
export interface BackendSubmission { submissionId: number; assignmentId: number; studentId: number; submissionMode: "upload" | "physical"; firstSubmittedAt: string; submittedAt: string; isLocked?: boolean; }
export interface BackendAssessment { assessmentId: number; sectionId: number; title: string; instructions?: string; kind: "quiz" | "midterm" | "final" | "project"; mode: "mcq" | "upload" | "paper"; physicalRoom?: string | null; maxMarks: number; opensAt: string; deadline: string; publishedAt?: string | null; gradingWeightId: number; }
export interface BackendAttempt { assessmentAttemptId: number; assessmentId: number; studentId: number; submittedAt?: string | null; }
export interface BackendAnswer { assessmentAnswerId: number; assessmentAttemptId: number; assessmentQuestionId: number; assessmentOptionId?: number | null; textAnswer?: string | null; marksAwarded: number; }
export interface BackendAssessmentQuestion { assessmentQuestionId: number; assessmentId: number; prompt: string; }
export interface BackendOption { assessmentOptionId: number; assessmentQuestionId: number; label: string; isCorrect?: boolean; }
export interface BackendEnrollment { enrollmentId: number; sectionId: number; studentId: number; student?: { fullName?: string; email?: string; username?: string } | null; }
export interface BackendGradebook { sectionId: number; sectionCode: string; resultsPublishedAt?: string | null; students: { studentId: number; fullName: string; username: string; coursePercent: number; gradeLetter: string; gradePoints: number; final: boolean; categories: { categoryName: string; categoryPercent: number; itemsTotal: number }[] }[]; }
export interface BackendGrade { gradeId: number; marksAwarded: number; feedback?: string | null; publishedAt?: string | null; }
export interface TeacherClassDetailData {
  section: BackendSection; announcements: BackendAnnouncement[]; materials: BackendMaterial[]; events: BackendEvent[];
  weights: BackendWeight[]; assignments: BackendAssignment[]; submissions: BackendSubmission[];
  assessments: BackendAssessment[]; attempts: BackendAttempt[]; questions: BackendAssessmentQuestion[];
  options: BackendOption[]; answers: BackendAnswer[]; enrollments: BackendEnrollment[]; gradebook: BackendGradebook;
}

async function loadClassDetail(sectionId: number): Promise<TeacherClassDetailData> {
  const section = await http.get<BackendSection>(`/api/sections/${sectionId}`);
  const [announcements, materials, events, weights, assignments, assessments, enrollments, gradebook] = await Promise.all([
    http.get<BackendAnnouncement[]>(`/api/sections/${sectionId}/announcements`),
    http.get<BackendMaterial[]>(`/api/sections/${sectionId}/materials`),
    http.get<BackendEvent[]>(`/api/sections/${sectionId}/events`),
    http.get<BackendWeight[]>(`/api/sections/${sectionId}/grading-weight`),
    http.get<BackendAssignment[]>(`/api/sections/${sectionId}/assignments`),
    http.get<BackendAssessment[]>(`/api/sections/${sectionId}/assessments`),
    http.get<BackendEnrollment[]>(`/api/enrollments?sectionId=${sectionId}`),
    http.get<BackendGradebook>(`/api/reports/sections/${sectionId}/gradebook`),
  ]);
  const [submissions, attempts, questions] = await Promise.all([
    Promise.all(assignments.map((item) => http.get<BackendSubmission[]>(`/api/assignments/${item.assignmentId}/submissions`))).then((groups) => groups.flat()),
    Promise.all(assessments.map((item) => http.get<BackendAttempt[]>(`/api/assessments/${item.assessmentId}/attempts`))).then((groups) => groups.flat()),
    Promise.all(assessments.map((item) => http.get<BackendAssessmentQuestion[]>(`/api/assessments/${item.assessmentId}/questions`))).then((groups) => groups.flat()),
  ]);
  const [options, answers] = await Promise.all([
    Promise.all(questions.map((item) => http.get<BackendOption[]>(`/api/questions/${item.assessmentQuestionId}/options`))).then((groups) => groups.flat()),
    Promise.all(attempts.map((item) => http.get<BackendAnswer[]>(`/api/attempts/${item.assessmentAttemptId}/answers`))).then((groups) => groups.flat()),
  ]);
  return { section, announcements, materials, events, weights, assignments, submissions, assessments, attempts, questions, options, answers, enrollments, gradebook };
}

const id = (value: number) => String(value);

async function allForSections<T>(sections: BackendSection[], load: (sectionId: number) => Promise<T[]>): Promise<T[]> {
  const groups = await Promise.all(sections.map((section) => load(section.sectionId).catch(() => [])));
  return groups.flat();
}

export async function loadTeacherSnapshot(): Promise<TeacherSnapshot> {
  const sections = await http.get<BackendSection[]>("/api/sections");
  const [announcements, materials, events, questions, weights, assignments, assessments] = await Promise.all([
    allForSections(sections, teacherApi.listAnnouncements),
    allForSections(sections, teacherApi.listMaterials),
    allForSections(sections, teacherApi.listEvents),
    allForSections(sections, teacherApi.listQuestions),
    allForSections(sections, teacherApi.listGradingWeights),
    allForSections(sections, teacherApi.listAssignments),
    allForSections(sections, teacherApi.listAssessments),
  ]);

  const [submissions, attempts, assessmentQuestions] = await Promise.all([
    Promise.all(assignments.map((assignment) => teacherApi.listSubmissions(assignment.assignmentId).catch(() => []))).then((groups) => groups.flat()),
    Promise.all(assessments.map((assessment) => teacherApi.listAttempts(assessment.assessmentId).catch(() => []))).then((groups) => groups.flat()),
    Promise.all(assessments.map((assessment) => teacherApi.listAssessmentQuestions(assessment.assessmentId).catch(() => []))).then((groups) => groups.flat()),
  ]);
  const answers = await Promise.all(attempts.map((attempt) => teacherApi.listAssessmentAnswers(attempt.assessmentAttemptId).catch(() => []))).then((groups) => groups.flat());
  const options = await Promise.all(assessmentQuestions.map((question) => teacherApi.listAssessmentOptions(question.assessmentQuestionId).catch(() => []))).then((groups) => groups.flat());
  const sectionById = new Map(sections.map((section) => [section.sectionId, section]));
  const optionsByQuestion = new Map<number, BackendOption[]>();
  options.forEach((option) => optionsByQuestion.set(option.assessmentQuestionId, [...(optionsByQuestion.get(option.assessmentQuestionId) ?? []), option]));

  return {
    announcements: announcements.map((item): TeacherAnnouncement => ({ id: id(item.announcementId), sectionId: item.sectionId, title: item.title, body: item.body, date: item.createdAt })),
    materials: materials.map((item): TeacherMaterial => ({ id: id(item.materialId), sectionId: item.sectionId, name: item.name, type: item.materialType, url: item.externalUrl ?? undefined, fileName: item.fileId ? `File ${item.fileId}` : undefined, uploadedAt: item.createdAt })),
    events: events.map((item): TeacherEvent => ({ id: id(item.eventId), sectionId: item.sectionId, title: item.title, startAt: item.startAt, endAt: item.endAt, room: item.room ?? undefined })),
    questions: questions.map((item): TeacherQuestion => ({ id: id(item.questionId), sectionId: item.sectionId, assessmentId: item.assessmentId ? id(item.assessmentId) : undefined, studentId: item.studentId, question: `${item.title}\n${item.body}`, askedAt: item.createdAt, status: item.reply ? "resolved" : "open", visibility: item.visibility, answer: item.reply?.body, answeredAt: item.reply?.createdAt })),
    categories: weights.map((item): GradeCategory => ({ id: id(item.gradingWeightId), sectionId: item.sectionId, name: item.categoryName, weight: item.weightPercent, count: 0 })),
    assessments: [
      ...assignments.map((item): TeacherAssessment => ({ id: id(item.assignmentId), sectionId: item.sectionId, itemType: "assignment", title: item.title, instructions: item.instructions ?? "", category: "assignments", maxMarks: item.maxMarks, openAt: item.opensAt, dueAt: item.deadline, submissionMode: "upload", requirements: [], published: true })),
      ...assessments.map((item): TeacherAssessment => ({ id: id(item.assessmentId), sectionId: item.sectionId, itemType: "assessment", kind: item.kind, mode: item.mode === "mcq" ? "online_mcq" : item.mode === "paper" ? "paper" : "online_attachment", title: item.title, instructions: item.instructions ?? "", category: "assessment", maxMarks: item.maxMarks, openAt: item.opensAt, dueAt: item.deadline, submissionMode: item.mode === "paper" ? "physical" : "upload", requirements: [], physicalRoom: item.physicalRoom ?? undefined, published: Boolean(item.publishedAt) })),
    ],
    submissions: submissions.map((item): TeacherSubmission => ({ id: id(item.submissionId), assessmentId: id(item.assignmentId), studentId: item.studentId, submittedAt: item.submittedAt, status: item.isLocked ? "locked" : "submitted", type: item.submissionMode === "physical" ? "physical" : "digital" })),
    assessmentQuestions: assessmentQuestions.map((item): AssessmentQuestion => ({ id: id(item.assessmentQuestionId), assessmentId: id(item.assessmentId), type: "written", text: item.prompt, options: optionsByQuestion.get(item.assessmentQuestionId)?.map((option) => option.label), marks: 0 })),
    assessmentAttempts: attempts.map((item): AssessmentAttempt => ({ id: id(item.assessmentAttemptId), assessmentId: id(item.assessmentId), studentId: item.studentId, submittedAt: item.submittedAt ?? "" })),
    assessmentAnswers: answers.map((item): AssessmentAnswer => ({ id: id(item.assessmentAnswerId), attemptId: id(item.assessmentAttemptId), questionId: id(item.assessmentQuestionId), selectedOption: item.assessmentOptionId ?? undefined, textAnswer: item.textAnswer ?? undefined, marksAwarded: item.marksAwarded })),
    resultStates: sections.map((section): SectionResultState => ({ sectionId: section.sectionId, published: Boolean(sectionById.get(section.sectionId)?.resultsPublishedAt), frozenWeights: false })),
  };
}

export const teacherApi = {
  loadClassDetail,
  // Teacher-owned sections and recurring class schedule
  listSections: () => http.get<TeacherSectionRecord[]>("/api/sections"),
  listTimetable: () => http.get<TeacherTimetableSlot[]>("/api/timetable"),

  // Announcements
  listAnnouncements: (sectionId: number) => http.get<BackendAnnouncement[]>(`/api/sections/${sectionId}/announcements`),
  createAnnouncement: (sectionId: number, body: Record<string, unknown>) =>
    http.post<BackendAnnouncement>(`/api/sections/${sectionId}/announcements`, body),
  updateAnnouncement: (id: number, body: { title: string; body: string }) => http.put<BackendAnnouncement>(`/api/announcements/${id}`, body),
  deleteAnnouncement: (id: number) => http.delete(`/api/announcements/${id}`),

  // Materials
  listMaterials: (sectionId: number) => http.get<BackendMaterial[]>(`/api/sections/${sectionId}/materials`),
  createMaterial: (sectionId: number, body: Record<string, unknown>) =>
    http.post<BackendMaterial>(`/api/sections/${sectionId}/materials`, body),
  deleteMaterial: (id: number) => http.delete(`/api/materials/${id}`),

  // Events
  listEvents: (sectionId: number) => http.get<BackendEvent[]>(`/api/sections/${sectionId}/events`),
  createEvent: (sectionId: number, body: Record<string, unknown>) =>
    http.post<BackendEvent>(`/api/sections/${sectionId}/events`, body),
  updateEvent: (id: number, body: { title: string; startAt: string; endAt: string; room?: string }) => http.put<BackendEvent>(`/api/events/${id}`, body),
  deleteEvent: (id: number) => http.delete(`/api/events/${id}`),

  // Questions
  listQuestions: (sectionId: number) => http.get<BackendQuestion[]>(`/api/sections/${sectionId}/questions`),
  replyQuestion: (questionId: number, body: { reply: string }) =>
    http.put<any>(`/api/questions/${questionId}/reply`, body),

  // Grading weights
  listGradingWeights: (sectionId: number) => http.get<BackendWeight[]>(`/api/sections/${sectionId}/grading-weight`),
  replaceGradingWeights: (sectionId: number, body: { assignments: number; lab: number; quiz: number; project: number; midterm: number; final: number }) =>
    http.put<BackendWeight[]>(`/api/sections/${sectionId}/grading-weight`, body),

  // Assignments & Submissions
  listAssignments: (sectionId: number) => http.get<BackendAssignment[]>(`/api/sections/${sectionId}/assignments`),
  createAssignment: (sectionId: number, body: Record<string, unknown>) =>
    http.post<BackendAssignment>(`/api/sections/${sectionId}/assignments`, body),
  listSubmissions: (assignmentId: number) => http.get<BackendSubmission[]>(`/api/assignments/${assignmentId}/submissions`),
  gradeSubmission: (submissionId: number, body: Record<string, unknown>) =>
    http.put<BackendGrade>(`/api/submissions/${submissionId}/grade`, body),

  // Assessments & Attempts
  listAssessments: (sectionId: number) => http.get<BackendAssessment[]>(`/api/sections/${sectionId}/assessments`),
  createAssessment: (sectionId: number, body: Record<string, unknown>) =>
    http.post<BackendAssessment>(`/api/sections/${sectionId}/assessments`, body),
  updateAssessment: (id: number, body: Record<string, unknown>) => http.put<BackendAssessment>(`/api/assessments/${id}`, body),
  deleteAssessment: (id: number) => http.delete(`/api/assessments/${id}`),
  listAttempts: (assessmentId: number) => http.get<BackendAttempt[]>(`/api/assessments/${assessmentId}/attempts`),
  listAssessmentQuestions: (assessmentId: number) => http.get<BackendAssessmentQuestion[]>(`/api/assessments/${assessmentId}/questions`),
  listAssessmentOptions: (questionId: number) => http.get<BackendOption[]>(`/api/questions/${questionId}/options`),
  listAssessmentAnswers: (attemptId: number) => http.get<BackendAnswer[]>(`/api/attempts/${attemptId}/answers`),
  gradeAttempt: (attemptId: number, body: Record<string, unknown>) =>
    http.put<BackendGrade>(`/api/attempts/${attemptId}/grade`, body),

  // Results & Gradebook
  publishResults: (sectionId: number) => http.post<any>(`/api/sections/${sectionId}/results/publish`),
  retractResults: (sectionId: number) => http.post<any>(`/api/sections/${sectionId}/results/retract`),
  getGradebook: (sectionId: number) => http.get<BackendGradebook>(`/api/reports/sections/${sectionId}/gradebook`),
};
