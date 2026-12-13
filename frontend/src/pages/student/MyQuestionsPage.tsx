import { useMemo, useRef, useState } from "react";
import { Link, useOutletContext } from "react-router-dom";
import Breadcrumbs from "../../components/student/Breadcrumbs";
import { Badge } from "../../components/ui/badge";
import { Button } from "../../components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "../../components/ui/card";
import { useApiQuery } from "../../api/client";
import { studentApi, type StudentQuestionRecord } from "../../api/student";
import { useAuth } from "../../auth/AuthContext";
import type { StudentQuestionsContext } from "../../components/student/StudentLayout";
import { studentQuestionStatusLabel, type StudentQuestion } from "../../mock/student";

type Status = ReturnType<typeof studentQuestionStatusLabel>;
function readQuestionsKey(userId: number | undefined) {
  return `uni-lms.student.readQuestions.${userId ?? "anonymous"}`;
}

function readTimestamps(userId: number | undefined): Record<string, string> {
  try {
    return JSON.parse(localStorage.getItem(readQuestionsKey(userId)) || "{}") as Record<string, string>;
  } catch {
    return {};
  }
}

function statusOf(question: StudentQuestion): Status {
  return studentQuestionStatusLabel(question);
}

function isUnread(question: StudentQuestion) {
  return Boolean(question.answer && !question.readAt);
}

function sortQuestions(questions: StudentQuestion[]) {
  const byAsked = (a: StudentQuestion, b: StudentQuestion) => b.askedAt.localeCompare(a.askedAt);
  const byActivity = (a: StudentQuestion, b: StudentQuestion) => (b.answeredAt ?? b.askedAt).localeCompare(a.answeredAt ?? a.askedAt);
  return [
    ...questions.filter((question) => statusOf(question) === "Pending").sort(byAsked),
    ...questions.filter((question) => statusOf(question) !== "Pending").sort(byActivity),
  ];
}

function StatusBadge({ status, unread }: { status: Status; unread: boolean }) {
  if (unread) return <Badge className="rounded-full bg-blue-500 text-white hover:bg-blue-500">New reply</Badge>;
  if (status === "Pending") return <Badge variant="ghost" className="text-muted-foreground">Pending</Badge>;
  return <Badge variant="ghost" className="text-muted-foreground">{status}</Badge>;
}

function MyQuestionsPage() {
  const { markRead } = useOutletContext<StudentQuestionsContext>();
  const { user } = useAuth();
  const [openId, setOpenId] = useState<string | null>(null);
  const [locallyRead, setLocallyRead] = useState<Set<string>>(() => new Set());
  const marked = useRef<Set<string>>(new Set());
  const questionsQuery = useApiQuery(async () => {
    const sections = await studentApi.listSections();
    const grouped = await Promise.all(sections.map((section) => studentApi.listQuestions(section.sectionId)));
    const read = readTimestamps(user?.id);
    const sectionMap = new Map(sections.map((section) => [section.sectionId, section]));
    return grouped.flat().filter((row) => row.studentId === user?.id).map((row: StudentQuestionRecord): StudentQuestion => {
      const section = sectionMap.get(row.sectionId);
      const target = row.assignmentId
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
        contextTo: target,
        status: "open",
        visibility: row.visibility,
        answer: row.reply?.body,
        answeredAt: row.reply?.createdAt,
        responderName: "Instructor",
        readAt: read[String(row.questionId)],
      };
    });
  }, [user?.id], Boolean(user));
  const rows = useMemo(() => sortQuestions((questionsQuery.data ?? []).map((question) => (
    locallyRead.has(question.id) ? { ...question, readAt: question.readAt ?? "just-read" } : question
  ))), [questionsQuery.data, locallyRead]);
  const unreadCount = rows.filter(isUnread).length;

  async function openQuestion(question: StudentQuestion) {
    const next = openId === question.id ? null : question.id;
    setOpenId(next);
    if (next && question.answer && !question.readAt && !marked.current.has(question.id)) {
      marked.current.add(question.id);
      setLocallyRead((current) => new Set(current).add(question.id));
      await markRead(question.id);
    }
  }

  return (
    <div className="mx-auto max-w-5xl space-y-6 px-4 py-8 sm:px-6">
      <Breadcrumbs items={[{ label: "My questions" }]} />
      <div>
        <h1 className="text-2xl font-bold">My questions</h1>
        <p className="text-sm text-muted-foreground">{unreadCount} unread answer{unreadCount === 1 ? "" : "s"}</p>
      </div>
      {questionsQuery.loading ? (
        <Card><CardContent className="py-12 text-center text-sm text-muted-foreground" role="status">Loading your questions…</CardContent></Card>
      ) : questionsQuery.error ? (
        <Card><CardHeader><CardTitle>Could not load questions</CardTitle></CardHeader><CardContent className="space-y-3 text-sm">
          <p className="text-muted-foreground">{questionsQuery.error}</p><Button variant="outline" onClick={questionsQuery.retry}>Try again</Button>
        </CardContent></Card>
      ) : rows.length === 0 ? (
        <Card><CardContent className="py-12 text-center text-sm text-muted-foreground">No questions yet. Ask your instructor from a subject, assignment, or assessment page.</CardContent></Card>
      ) : (
        <div className="space-y-2">
          {rows.map((question) => {
            const status = statusOf(question);
            const open = openId === question.id;
            const unread = isUnread(question);
            return (
              <div key={question.id} className={`rounded-lg border ${unread ? "border-blue-300 bg-blue-50/70" : ""}`}>
                <button type="button" className="flex w-full flex-wrap items-center justify-between gap-3 px-4 py-3 text-left hover:bg-muted/50" onClick={() => void openQuestion(question)} aria-expanded={open}>
                  <div className="min-w-0 space-y-1">
                    <p className="font-medium">{unread && <span className="mr-2 inline-block size-2 rounded-full bg-blue-500 align-middle" aria-hidden="true" />}{question.question}</p>
                    <p className="text-xs text-muted-foreground">{question.contextType === "event" ? "Assessment" : "Subject"}: {question.contextLabel} · {question.visibility === "public" ? "Public" : "Private"}</p>
                  </div>
                  <StatusBadge status={status} unread={unread} />
                </button>
                {open && <div className="space-y-3 border-t px-4 py-3 text-sm">
                  <div>
                    <p className="text-xs font-medium text-muted-foreground">Your question · {question.askedAt}</p>
                    <p className="mt-1">{question.question}</p>
                    <Link to={question.contextTo} className="mt-1 inline-block text-xs text-blue-600 hover:underline">Open {question.contextType === "event" ? "assessment" : "subject"}</Link>
                  </div>
                  <div>
                    <p className="text-xs font-medium text-muted-foreground">Teacher response</p>
                    {question.answer ? <><p className="mt-1">{question.answer}</p><p className="mt-1 text-xs text-muted-foreground">{question.responderName} · {question.answeredAt}</p></> : <p className="mt-1 text-muted-foreground">No reply yet.</p>}
                  </div>
                </div>}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}

export default MyQuestionsPage;
