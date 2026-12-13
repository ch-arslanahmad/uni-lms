import { useState } from "react";
import { Outlet } from "react-router-dom";
import { AppShell } from "../AppShell";
import type { QuestionVisibility, StudentQuestion } from "../../mock/student";
import { Role } from "../../models";
import { useAuth, useRequireRole } from "../../auth/AuthContext";
import { useApiQuery } from "../../api/client";
import { studentApi } from "../../api/student";

export interface StudentQuestionsContext {
  questions: StudentQuestion[];
  markRead: (id: string) => Promise<void>;
  saveQuestion: (input: {
    contextType: "event" | "course";
    contextLabel: string;
    contextTo: string;
    question: string;
    visibility?: QuestionVisibility;
  }) => void;
  unreadCount: number;
}

function readQuestionsKey(userId: number | undefined) {
  return `uni-lms.student.readQuestions.${userId ?? "anonymous"}`;
}

function loadReadMap(userId: number | undefined): Record<string, string> {
  try {
    return JSON.parse(localStorage.getItem(readQuestionsKey(userId)) || "{}") as Record<string, string>;
  } catch {
    return {};
  }
}

function StudentLayout() {
  const guard = useRequireRole(Role.student);
  const { user } = useAuth();
  const [readVersion, setReadVersion] = useState(0);
  const questionsQuery = useApiQuery(async () => {
    const sections = await studentApi.listSections();
    const groups = await Promise.all(sections.map((section) => studentApi.listQuestions(section.sectionId)));
    const readMap = loadReadMap(user?.id);
    return groups.flat().filter((row) => row.studentId === user?.id).map((row): StudentQuestion => {
      const section = sections.find((item) => item.sectionId === row.sectionId);
      const contextTo = row.assignmentId
        ? `/student/assignments/${row.assignmentId}`
        : row.assessmentId
          ? `/student/quizzes/${row.assessmentId}`
          : `/student/courses/${row.sectionId}`;
      return {
        id: String(row.questionId),
        question: `${row.title}: ${row.body}`,
        askedAt: row.createdAt,
        contextType: row.assignmentId || row.assessmentId ? "event" : "course",
        contextLabel: section?.subjectCode ?? section?.sectionCode ?? "Subject",
        contextTo,
        status: row.reply ? "resolved" : "open",
        visibility: row.visibility,
        answer: row.reply?.body,
        answeredAt: row.reply?.createdAt,
        responderName: "Instructor",
        readAt: readMap[String(row.questionId)],
      };
    });
  }, [user?.id], Boolean(user));
  const readMap = loadReadMap(user?.id);
  const questions = (questionsQuery.data ?? []).map((question) => ({
    ...question,
    readAt: question.readAt ?? readMap[question.id],
  }));
  void readVersion;
  const unreadCount = questions.filter((q) => q.answer && !q.readAt).length;

  async function markRead(id: string) {
    const now = new Date().toISOString();
    const readMap = loadReadMap(user?.id);
    readMap[id] = now;
    localStorage.setItem(readQuestionsKey(user?.id), JSON.stringify(readMap));
    setReadVersion((version) => version + 1);
  }

  function saveQuestion(input: {
    contextType: "event" | "course";
    contextLabel: string;
    contextTo: string;
    question: string;
    visibility?: QuestionVisibility;
  }) {
    const text = input.question.trim();
    if (!text) return;
    void (async () => {
      const parts = input.contextTo.split("/").filter(Boolean);
      const kind = parts.at(-2);
      const parentId = Number(parts.at(-1));
      if (!Number.isInteger(parentId)) return;
      let sectionId = parentId;
      let assignmentId: number | undefined;
      let assessmentId: number | undefined;
      if (kind === "assignments") {
        const assignment = await studentApi.getAssignment(parentId);
        sectionId = assignment.sectionId;
        assignmentId = parentId;
      } else if (kind === "quizzes" || kind === "exams") {
        const assessment = await studentApi.getAssessment(parentId);
        sectionId = assessment.sectionId;
        assessmentId = parentId;
      }
      await studentApi.askQuestion(sectionId, {
        title: input.contextLabel,
        body: text,
        visibility: input.visibility ?? "public",
        assignmentId,
        assessmentId,
      });
      questionsQuery.retry();
    })().catch(() => undefined);
  }

  if (guard) return <>{guard}</>;

  return (
    <AppShell pendingQuestionsCount={unreadCount}>
      <Outlet
        context={{
          questions,
          markRead,
          saveQuestion,
          unreadCount,
        } satisfies StudentQuestionsContext}
      />
    </AppShell>
  );
}

export default StudentLayout;
