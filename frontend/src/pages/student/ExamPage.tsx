import { useState } from "react";
import { Clock, MapPin, MessageCircleQuestion } from "lucide-react";
import { Link, useParams } from "react-router-dom";
import Breadcrumbs from "../../components/student/Breadcrumbs";
import { Button } from "../../components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "../../components/ui/card";
import { QuestionThreadCard } from "../../components/student/QuestionThreadCard";
import { useAuth } from "../../auth/AuthContext";
import { useApiQuery } from "../../api/client";
import { studentApi, type StudentQuestionRecord } from "../../api/student";
import type { StudentQuestion } from "../../mock/student";

function formatDateTime(value: string) {
  return new Intl.DateTimeFormat(undefined, { dateStyle: "medium", timeStyle: "short" }).format(new Date(value));
}

function ExamPage() {
  const { examId = "" } = useParams();
  const assessmentId = Number(examId);
  const { user } = useAuth();
  const [askOpen, setAskOpen] = useState(false);
  const [note, setNote] = useState("");
  const [sending, setSending] = useState(false);
  const [sendError, setSendError] = useState<string | null>(null);
  const exam = useApiQuery(async () => {
    if (!Number.isSafeInteger(assessmentId) || assessmentId <= 0) throw new Error("Exam not found.");
    const assessment = await studentApi.getAssessment(assessmentId);
    if (assessment.mode !== "paper" || (assessment.kind !== "midterm" && assessment.kind !== "final")) {
      throw new Error("This assessment is not a paper-based midterm or final exam.");
    }
    const [section, datesheet, questions] = await Promise.all([
      studentApi.getSection(assessment.sectionId),
      studentApi.listDatesheet(),
      studentApi.listQuestions(assessment.sectionId),
    ]);
    const now = Date.now();
    return {
      assessment,
      section,
      datesheet: datesheet.find((entry) => entry.sectionId === assessment.sectionId && entry.examType === assessment.kind) ?? null,
      questions: questions.filter((question) => question.studentId === user?.id && question.assessmentId === assessmentId),
      status: new Date(assessment.opensAt).getTime() > now
        ? "upcoming" as const
        : new Date(assessment.deadline).getTime() < now ? "closed" as const : "open" as const,
    };
  }, [assessmentId, user?.id]);
  const data = exam.data;

  async function sendQuestion(text: string, visibility: "public" | "private") {
    if (!data || sending) return;
    setSending(true);
    setSendError(null);
    try {
      await studentApi.askQuestion(data.assessment.sectionId, {
        title: data.assessment.title,
        body: text,
        visibility,
        assessmentId,
      });
      setNote("");
      setAskOpen(false);
      exam.retry();
    } catch (error) {
      setSendError(error instanceof Error ? error.message : "Could not send your question. Please try again.");
    } finally {
      setSending(false);
    }
  }

  if (exam.loading) return <div className="mx-auto max-w-5xl px-4 py-8" role="status">Loading exam…</div>;
  if (exam.error || !data) return (
    <div className="mx-auto max-w-5xl space-y-3 px-4 py-8" role="alert">
      <h1 className="text-xl font-semibold">Could not load exam</h1>
      <p className="text-sm text-muted-foreground">{exam.error ?? "Exam not found."}</p>
      <Button variant="outline" onClick={exam.retry}>Try again</Button>
    </div>
  );

  const { assessment, section, datesheet } = data;
  const examQuestions: StudentQuestion[] = data.questions.map((question: StudentQuestionRecord) => ({
    id: String(question.questionId),
    question: `${question.title}: ${question.body}`,
    askedAt: question.createdAt,
    contextType: "event",
    contextLabel: assessment.title,
    contextTo: `/student/exams/${assessmentId}`,
    status: "open",
    visibility: question.visibility,
    answer: question.reply?.body,
    answeredAt: question.reply?.createdAt,
    responderName: "Instructor",
  }));
  const { status } = data;
  const label = assessment.kind === "midterm" ? "Midterm examination" : "Final examination";

  return (
    <div className="mx-auto max-w-5xl space-y-6 px-4 py-8 sm:px-6">
      <Breadcrumbs items={[
        { label: "My subjects", to: "/student/courses" },
        { label: section.subjectCode ?? section.sectionCode, to: `/student/courses/${section.sectionId}` },
        { label },
      ]} />
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">{assessment.title}</h1>
          <p className="mt-1 text-sm text-muted-foreground">{label} · Paper-based · Max {assessment.maxMarks} marks</p>
          <p className="mt-1 flex items-center gap-1 text-sm text-muted-foreground"><Clock className="size-4" /> Opens {formatDateTime(assessment.opensAt)} · Closes {formatDateTime(assessment.deadline)}</p>
          {datesheet && <p className="mt-1 flex items-center gap-1 text-sm text-muted-foreground"><MapPin className="size-4" />{datesheet.room} · {datesheet.examDate} · {datesheet.startTime}–{datesheet.endTime}</p>}
        </div>
        <Button variant="outline" size="sm" onClick={() => { setAskOpen((open) => !open); setSendError(null); }}><MessageCircleQuestion className="size-4" /> Ask teacher</Button>
      </div>
      <div className={`rounded-lg border px-4 py-3 text-sm ${status === "upcoming" ? "border-amber-200 bg-amber-500/10 text-amber-700" : status === "closed" ? "border-red-200 bg-red-500/10 text-red-700" : "border-emerald-200 bg-emerald-500/10 text-emerald-700"}`}>
        {status === "upcoming" ? `This exam is not open yet. It opens on ${formatDateTime(assessment.opensAt)}.` : status === "closed" ? "The exam window has closed." : "The exam window is open."}
        {datesheet ? ` Attend in person at ${datesheet.room} on ${datesheet.examDate} from ${datesheet.startTime} to ${datesheet.endTime}.` : " The published datesheet entry is not available yet."}
      </div>
      <Card>
        <CardHeader><CardTitle>Exam details</CardTitle></CardHeader>
        <CardContent className="space-y-2 text-sm">
          <p><span className="font-medium">Subject:</span> {section.subjectTitle ?? section.subjectCode ?? section.sectionCode}</p>
          <p><span className="font-medium">Type:</span> {label}</p>
          <p><span className="font-medium">Maximum marks:</span> {assessment.maxMarks}</p>
          <p className="text-muted-foreground">This is a paper-based examination. No online attempt or file submission is required.</p>
          {!datesheet && <Link className="text-blue-600 hover:underline" to="/student/datesheet">View published datesheet</Link>}
        </CardContent>
      </Card>
      {sendError && <p role="alert" className="text-sm text-destructive">{sendError}</p>}
      {sending && <p className="text-sm text-muted-foreground" role="status">Sending question…</p>}
      <QuestionThreadCard
        open={askOpen}
        title="Questions & responses"
        note={note}
        onNoteChange={setNote}
        onCancel={() => setAskOpen(false)}
        onSend={(text, visibility) => void sendQuestion(text, visibility)}
        questions={examQuestions}
      />
      {!askOpen && examQuestions.length === 0 && <p className="text-sm text-muted-foreground">You have not asked a question about this exam.</p>}
    </div>
  );
}

export default ExamPage;
