// Phase 1 bridge: student quizzes show the questions their teacher created in
// the teacher workspace. Questions and the single attempt per assessment are
// read from localStorage, so a reload reflects edits on both sides immediately.

import { quizzes, type Quiz, type QuizQuestion } from "../mock/student";
import type { AssessmentQuestion } from "../mock/teacher";
import { nowTimestamp, readSavedTeacherSnapshot } from "./client";
import { ApiError, http } from "./http";

export interface StudentAssessment {
  assessmentId: number;
  sectionId: number;
  title: string;
  instructions?: string;
  kind: "quiz" | "midterm" | "final" | "project";
  mode: "mcq" | "upload" | "paper";
  maxMarks: number;
  opensAt: string;
  deadline: string;
  physicalRoom?: string | null;
}

export interface StudentAssessmentQuestion {
  assessmentQuestionId: number;
  assessmentId: number;
  prompt: string;
}

export interface StudentAssessmentOption {
  assessmentOptionId: number;
  assessmentQuestionId: number;
  label: string;
}

export interface StudentAssessmentAttempt {
  assessmentAttemptId: number;
  assessmentId: number;
  studentId: number;
  submittedAt?: string | null;
}

export interface StudentAssessmentAnswer {
  assessmentAnswerId: number;
  assessmentAttemptId: number;
  assessmentQuestionId: number;
  assessmentOptionId?: number | null;
  textAnswer?: string | null;
  marksAwarded: number;
  comment?: string | null;
}

export interface AssessmentAnswerWrite {
  assessmentOptionId?: number;
  textAnswer?: string;
}

export const studentQuizApi = {
  getAssessment: (assessmentId: number) =>
    http.get<StudentAssessment>(`/api/assessments/${assessmentId}`),
  listQuestions: (assessmentId: number) =>
    http.get<StudentAssessmentQuestion[]>(`/api/assessments/${assessmentId}/questions`),
  listOptions: (questionId: number) =>
    http.get<StudentAssessmentOption[]>(`/api/student/assessment-questions/${questionId}/options`),
  getMyAttempt: async (assessmentId: number): Promise<StudentAssessmentAttempt | undefined> => {
    try {
      return await http.get<StudentAssessmentAttempt>(`/api/assessments/${assessmentId}/my-attempt`);
    } catch (error) {
      if (error instanceof ApiError && error.status === 404) return undefined;
      throw error;
    }
  },
  createAttempt: (assessmentId: number) =>
    http.post<StudentAssessmentAttempt>(`/api/assessments/${assessmentId}/attempts`),
  saveAnswer: (attemptId: number, questionId: number, answer: AssessmentAnswerWrite) =>
    http.put<StudentAssessmentAnswer>(`/api/attempts/${attemptId}/answers/${questionId}`, answer),
  submitAttempt: (attemptId: number) =>
    http.post<StudentAssessmentAttempt>(`/api/attempts/${attemptId}/submit`),
};

const QUIZ_ATTEMPT_KEY = "uni-lms.student-quiz-attempts.v1";

// FR4/FR22: MCQs are marked on submission and revealed on the review page.
// Written answers still wait for teacher grading.
export const QUIZ_SCORES_MESSAGE = "MCQ scores and answers appear on the review page after you submit.";

export interface StoredQuizAttempt {
  answers: Record<string, QuizAnswerValue>;
  score: number;
  started: string;
  completed: string;
  duration: string;
  grade: string;
}

type QuizAttemptMap = Record<string, StoredQuizAttempt>;

function readStoredAttempts(): QuizAttemptMap {
  try {
    const raw = localStorage.getItem(QUIZ_ATTEMPT_KEY);
    if (!raw) return {};
    const parsed = JSON.parse(raw) as QuizAttemptMap;
    return parsed && typeof parsed === "object" && !Array.isArray(parsed) ? parsed : {};
  } catch {
    return {};
  }
}

function writeStoredAttempts(attempts: QuizAttemptMap): void {
  try {
    localStorage.setItem(QUIZ_ATTEMPT_KEY, JSON.stringify(attempts));
  } catch {
    // Storage quota can be reached by large demo uploads; keep this attempt in memory.
  }
}

export function getQuizAttempt(quiz: Quiz): StoredQuizAttempt | undefined {
  const saved = readStoredAttempts()[quiz.id];
  if (saved) return saved;
  if (!quiz.attempt) return undefined;

  const answers: Record<string, QuizAnswerValue> = { ...(quiz.attempt.answers ?? {}) };
  if (!quiz.attempt.answers) {
    // Older seeds without an answer sheet stayed readable during migration.
    quiz.questions.forEach((question, index) => {
      if (question.type === "written") {
        answers[question.id] = "";
        return;
      }
      const missed = quiz.grade < quiz.max && index === quiz.questions.length - 1;
      answers[question.id] = missed ? (question.answer + 1) % question.options.length : question.answer;
    });
  }
  return { ...quiz.attempt, answers, score: quiz.grade };
}

export function saveQuizAttempt(
  quiz: Quiz,
  answers: Record<string, QuizAnswerValue>,
  elapsedSeconds: number,
): StoredQuizAttempt {
  const score = quiz.questions.reduce((sum, question) =>
    sum + (question.type !== "written" && answers[question.id] === question.answer ? question.points : 0), 0);
  const attempt: StoredQuizAttempt = {
    answers,
    score,
    started: nowTimestamp(),
    completed: nowTimestamp(),
    duration: `${Math.max(1, Math.round(elapsedSeconds / 60))} min`,
    grade: `${score.toFixed(2)} / ${quiz.max.toFixed(2)}`,
  };
  writeStoredAttempts({ ...readStoredAttempts(), [quiz.id]: attempt });
  return attempt;
}

export function areQuizScoresRevealed(quiz: Quiz): boolean {
  return getQuizAttempt(quiz) != null;
}

function toQuizQuestion(question: AssessmentQuestion): QuizQuestion {
  const written = question.type === "written";
  return {
    id: question.id,
    text: question.text,
    options: written ? [] : question.options ?? [],
    answer: written ? -1 : question.correctOption ?? 0,
    points: question.marks,
    type: written ? "written" : "mcq",
  };
}

export function getStudentQuizzes(): Quiz[] {
  const teacherQuestions = readSavedTeacherSnapshot().assessmentQuestions ?? [];
  if (teacherQuestions.length === 0) return quizzes;

  return quizzes.map((quiz) => {
    if (!quiz.sourceAssessmentId) return quiz;
    const sourced = teacherQuestions.filter((q) => q.assessmentId === quiz.sourceAssessmentId);
    if (sourced.length === 0) return quiz;
    return { ...quiz, questions: sourced.map(toQuizQuestion) };
  });
}

export function isWrittenQuestion(question: QuizQuestion): boolean {
  return question.type === "written";
}

export type QuizAnswerValue = number | string;
