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

interface BackendSection { sectionId: number; subjectTitle?: string | null; subjectCode?: string | null; sectionCode: string; termName?: string | null; resultsPublishedAt?: string | null; }
interface BackendAnnouncement { announcementId: number; sectionId: number; title: string; body: string; createdAt: string; }
interface BackendMaterial { materialId: number; sectionId: number; name: string; materialType: "link" | "file"; externalUrl?: string | null; fileId?: number | null; createdAt: string; }
interface BackendEvent { eventId: number; sectionId: number; title: string; startAt: string; endAt: string; room?: string | null; }
interface BackendQuestion { questionId: number; sectionId: number; assignmentId?: number | null; assessmentId?: number | null; studentId: number; title: string; body: string; visibility: "public" | "private"; createdAt: string; reply?: { body: string; createdAt: string } | null; }
interface BackendWeight { gradingWeightId: number; sectionId: number; categoryName: string; weightPercent: number; }
interface BackendAssignment { assignmentId: number; sectionId: number; title: string; instructions?: string; maxMarks: number; opensAt: string; deadline: string; }
interface BackendSubmission { submissionId: number; assignmentId: number; studentId: number; submissionMode: "upload" | "physical"; firstSubmittedAt: string; submittedAt: string; isLocked?: boolean; }
interface BackendAssessment { assessmentId: number; sectionId: number; title: string; instructions?: string; kind: "quiz" | "midterm" | "final" | "project"; mode: "mcq" | "upload" | "paper"; physicalRoom?: string | null; maxMarks: number; opensAt: string; deadline: string; publishedAt?: string | null; }
interface BackendAttempt { assessmentAttemptId: number; assessmentId: number; studentId: number; submittedAt?: string | null; }
interface BackendAnswer { assessmentAnswerId: number; assessmentAttemptId: number; assessmentQuestionId: number; assessmentOptionId?: number | null; textAnswer?: string | null; marksAwarded: number; }
interface BackendAssessmentQuestion { assessmentQuestionId: number; assessmentId: number; prompt: string; }
interface BackendOption { assessmentOptionId: number; assessmentQuestionId: number; label: string; isCorrect?: boolean; }

const id = (value: number) => String(value);

async function allForSections<T>(sections: BackendSection[], load: (sectionId: number) => Promise<T[]>): Promise<T[]> {
  const groups = await Promise.all(sections.map((section) => load(section.sectionId)));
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
    Promise.all(assignments.map((assignment) => teacherApi.listSubmissions(assignment.assignmentId))).then((groups) => groups.flat()),
    Promise.all(assessments.map((assessment) => teacherApi.listAttempts(assessment.assessmentId))).then((groups) => groups.flat()),
    Promise.all(assessments.map((assessment) => teacherApi.listAssessmentQuestions(assessment.assessmentId))).then((groups) => groups.flat()),
  ]);
  const answers = await Promise.all(attempts.map((attempt) => teacherApi.listAssessmentAnswers(attempt.assessmentAttemptId))).then((groups) => groups.flat());
  const options = await Promise.all(assessmentQuestions.map((question) => teacherApi.listAssessmentOptions(question.assessmentQuestionId))).then((groups) => groups.flat());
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
  // Announcements
  listAnnouncements: (sectionId: number) => http.get<BackendAnnouncement[]>(`/api/sections/${sectionId}/announcements`),
  createAnnouncement: (sectionId: number, body: Record<string, unknown>) =>
    http.post<any>(`/api/sections/${sectionId}/announcements`, body),
  deleteAnnouncement: (id: number) => http.delete(`/api/announcements/${id}`),

  // Materials
  listMaterials: (sectionId: number) => http.get<BackendMaterial[]>(`/api/sections/${sectionId}/materials`),
  createMaterial: (sectionId: number, body: Record<string, unknown>) =>
    http.post<any>(`/api/sections/${sectionId}/materials`, body),
  deleteMaterial: (id: number) => http.delete(`/api/materials/${id}`),

  // Events
  listEvents: (sectionId: number) => http.get<BackendEvent[]>(`/api/sections/${sectionId}/events`),
  createEvent: (sectionId: number, body: Record<string, unknown>) =>
    http.post<any>(`/api/sections/${sectionId}/events`, body),
  deleteEvent: (id: number) => http.delete(`/api/events/${id}`),

  // Questions
  listQuestions: (sectionId: number) => http.get<BackendQuestion[]>(`/api/sections/${sectionId}/questions`),
  replyQuestion: (questionId: number, body: { reply: string }) =>
    http.put<any>(`/api/questions/${questionId}/reply`, body),

  // Grading weights
  listGradingWeights: (sectionId: number) => http.get<BackendWeight[]>(`/api/sections/${sectionId}/grading-weight`),
  upsertGradingWeight: (sectionId: number, body: Record<string, unknown>) =>
    http.put<any>(`/api/sections/${sectionId}/grading-weight`, body),

  // Assignments & Submissions
  listAssignments: (sectionId: number) => http.get<BackendAssignment[]>(`/api/sections/${sectionId}/assignments`),
  createAssignment: (sectionId: number, body: Record<string, unknown>) =>
    http.post<any>(`/api/sections/${sectionId}/assignments`, body),
  listSubmissions: (assignmentId: number) => http.get<BackendSubmission[]>(`/api/assignments/${assignmentId}/submissions`),
  gradeSubmission: (submissionId: number, body: Record<string, unknown>) =>
    http.put<any>(`/api/submissions/${submissionId}/grade`, body),

  // Assessments & Attempts
  listAssessments: (sectionId: number) => http.get<BackendAssessment[]>(`/api/sections/${sectionId}/assessments`),
  createAssessment: (sectionId: number, body: Record<string, unknown>) =>
    http.post<any>(`/api/sections/${sectionId}/assessments`, body),
  listAttempts: (assessmentId: number) => http.get<BackendAttempt[]>(`/api/assessments/${assessmentId}/attempts`),
  listAssessmentQuestions: (assessmentId: number) => http.get<BackendAssessmentQuestion[]>(`/api/assessments/${assessmentId}/questions`),
  listAssessmentOptions: (questionId: number) => http.get<BackendOption[]>(`/api/questions/${questionId}/options`),
  listAssessmentAnswers: (attemptId: number) => http.get<BackendAnswer[]>(`/api/attempts/${attemptId}/answers`),
  gradeAttempt: (attemptId: number, body: Record<string, unknown>) =>
    http.put<any>(`/api/attempts/${attemptId}/grade`, body),

  // Results & Gradebook
  publishResults: (sectionId: number) => http.post<any>(`/api/sections/${sectionId}/results/publish`),
  retractResults: (sectionId: number) => http.post<any>(`/api/sections/${sectionId}/results/retract`),
  getGradebook: (sectionId: number) => http.get<any>(`/api/reports/sections/${sectionId}/gradebook`),
};
