import { useCallback, useEffect, useState } from "react";
import { Outlet, useLocation } from "react-router-dom";
import { AppShell } from "../AppShell";
import { LoadingState, ErrorState } from "../AsyncStates";
import { useAuth, useRequireRole } from "../../auth/AuthContext";
import { Role } from "../../models";
import {
  useApiQuery,
  type AssessmentAnswer,
  type AssessmentAttempt,
  type AssessmentQuestion,
  type GradeCategory,
  type SectionResultState,
  type TeacherAnnouncement,
  type TeacherAssessment,
  type TeacherEvent,
  type TeacherMaterial,
  type TeacherQuestion,
  type TeacherSubmission,
} from "../../api";
import { loadTeacherSnapshot } from "../../api/teacher";

export interface TeacherContext {
  assessments: TeacherAssessment[];
  setAssessments: React.Dispatch<React.SetStateAction<TeacherAssessment[]>>;
  submissions: TeacherSubmission[];
  setSubmissions: React.Dispatch<React.SetStateAction<TeacherSubmission[]>>;
  questions: TeacherQuestion[];
  setQuestions: React.Dispatch<React.SetStateAction<TeacherQuestion[]>>;
  materials: TeacherMaterial[];
  setMaterials: React.Dispatch<React.SetStateAction<TeacherMaterial[]>>;
  announcements: TeacherAnnouncement[];
  setAnnouncements: React.Dispatch<React.SetStateAction<TeacherAnnouncement[]>>;
  events: TeacherEvent[];
  setEvents: React.Dispatch<React.SetStateAction<TeacherEvent[]>>;
  assessmentQuestions: AssessmentQuestion[];
  setAssessmentQuestions: React.Dispatch<React.SetStateAction<AssessmentQuestion[]>>;
  assessmentAttempts: AssessmentAttempt[];
  setAssessmentAttempts: React.Dispatch<React.SetStateAction<AssessmentAttempt[]>>;
  assessmentAnswers: AssessmentAnswer[];
  setAssessmentAnswers: React.Dispatch<React.SetStateAction<AssessmentAnswer[]>>;
  categories: GradeCategory[];
  setCategories: React.Dispatch<React.SetStateAction<GradeCategory[]>>;
  resultStates: SectionResultState[];
  setResultStates: React.Dispatch<React.SetStateAction<SectionResultState[]>>;
}

function readQuestionsKey(userId: number | undefined) {
  return `uni-lms.teacher.readQuestions.${userId ?? "anonymous"}`;
}

function loadReadQuestionIds(userId: number | undefined): Set<string> {
  try {
    return new Set(JSON.parse(localStorage.getItem(readQuestionsKey(userId)) || "[]") as string[]);
  } catch {
    return new Set();
  }
}

function TeacherLayout() {
  const guard = useRequireRole(Role.teacher);
  const { user } = useAuth();
  const location = useLocation();
  const snapshot = useApiQuery(loadTeacherSnapshot, [user?.id], user?.role === Role.teacher);

  const [assessments, setAssessments] = useState<TeacherAssessment[]>([]);
  const [submissions, setSubmissions] = useState<TeacherSubmission[]>([]);
  const [questions, setQuestions] = useState<TeacherQuestion[]>([]);
  const [materials, setMaterials] = useState<TeacherMaterial[]>([]);
  const [announcements, setAnnouncements] = useState<TeacherAnnouncement[]>([]);
  const [events, setEvents] = useState<TeacherEvent[]>([]);
  const [assessmentQuestions, setAssessmentQuestions] = useState<AssessmentQuestion[]>([]);
  const [assessmentAttempts, setAssessmentAttempts] = useState<AssessmentAttempt[]>([]);
  const [assessmentAnswers, setAssessmentAnswers] = useState<AssessmentAnswer[]>([]);
  const [categories, setCategories] = useState<GradeCategory[]>([]);
  const [resultStates, setResultStates] = useState<SectionResultState[]>([]);
  const [readQuestionIds, setReadQuestionIds] = useState<Set<string>>(() => loadReadQuestionIds(user?.id));

  const markQuestionsRead = useCallback((ids: string[]) => {
    const next = loadReadQuestionIds(user?.id);
    ids.forEach((id) => next.add(id));
    localStorage.setItem(readQuestionsKey(user?.id), JSON.stringify([...next]));
    setReadQuestionIds(next);
  }, [user?.id]);

  useEffect(() => {
    setReadQuestionIds(loadReadQuestionIds(user?.id));
  }, [user?.id]);

  useEffect(() => {
    if (location.pathname === "/teacher/questions" && snapshot.data) {
      markQuestionsRead(snapshot.data.questions.map((question) => question.id));
    }
  }, [location.pathname, markQuestionsRead, snapshot.data]);

  useEffect(() => {
    if (!snapshot.data) return;
    const data = snapshot.data;
    setAssessments(data.assessments);
    setSubmissions(data.submissions);
    setQuestions(data.questions);
    setMaterials(data.materials);
    setAnnouncements(data.announcements);
    setEvents(data.events);
    setAssessmentQuestions(data.assessmentQuestions);
    setAssessmentAttempts(data.assessmentAttempts);
    setAssessmentAnswers(data.assessmentAnswers);
    setCategories(data.categories);
    setResultStates(data.resultStates);
  }, [snapshot.data]);

  const pendingQuestionsCount = snapshot.data?.questions.filter((question) => !readQuestionIds.has(question.id)).length ?? 0;

  if (guard) return <>{guard}</>;
  if (snapshot.error) return <ErrorState message={snapshot.error} onRetry={snapshot.retry} />;
  if (snapshot.loading || !snapshot.data) return <LoadingState label="Loading teacher workspace…" />;

  return (
    <AppShell pendingQuestionsCount={pendingQuestionsCount}>
      <Outlet context={{
            assessments, setAssessments,
            submissions, setSubmissions,
            questions, setQuestions,
            materials, setMaterials,
            announcements, setAnnouncements,
            events, setEvents,
            assessmentQuestions, setAssessmentQuestions,
            assessmentAttempts, setAssessmentAttempts,
            assessmentAnswers, setAssessmentAnswers,
            categories, setCategories,
            resultStates, setResultStates,
      } satisfies TeacherContext} />
    </AppShell>
  );
}

export default TeacherLayout;
