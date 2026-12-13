import { useCallback, useMemo, useRef, useState } from "react";
import { Link, useOutletContext, useSearchParams } from "react-router-dom";
import { assessmentSlug, studentSlug } from "../../lib/slugs";
import { BookOpen, Search } from "lucide-react";
import { Button } from "../../components/ui/button";
import { Field, FieldLabel } from "../../components/ui/field";
import { Label } from "../../components/ui/label";
import { RadioGroup, RadioGroupItem } from "../../components/ui/radio-group";
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetHeader,
  SheetTitle,
} from "../../components/ui/sheet";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "../../components/ui/select";
import { Textarea } from "../../components/ui/textarea";
import type { TeacherContext } from "../../components/teacher/TeacherLayout";
import { teacherApi } from "../../api/teacher";
import { http } from "../../api/http";
import {
  AssessmentAnswers,
  AssessmentReference,
  AttachmentCard,
} from "../../components/teacher/AssessmentEvidence";
import {
  calculateAttemptTotal,
  currentTeacherName,
  isMcqAssessment,
  isProjectAssessment,
  latestAttemptFor,
  nowTimestamp,
  requiresViva,
  vivaCapFor,
} from "../../api";
import {
  getSectionStudents,
  teacherSections,
  type AssessmentAnswer,
  type AssessmentAttempt,
  type AssessmentQuestion,
  type SubmissionFile,
  type SubmissionType,
  type TeacherAssessment,
  type TeacherSection,
  type TeacherSubmission,
  type VivaRecord,
} from "../../api";
import { programCurriculums, students, subjects } from "../../models";

type ViewMode = "student" | "assessment";
type DisplayStatus = "Submitted" | "Draft" | "Graded" | "Pending";

type Row = {
  id: string;
  studentId: number;
  studentName: string;
  assessmentId: string;
  assessmentTitle: string;
  assessment: TeacherAssessment;
  submittedAt?: string;
  status: DisplayStatus;
  marks?: number;
  feedback?: string;
  maxMarks: number;
  submissionType: SubmissionType;
  file?: SubmissionFile;
  viva?: VivaRecord;
  locked: boolean;
};

const STATUS_OPTIONS = ["All statuses", "Submitted", "Draft", "Graded", "Pending"] as const;

function displayStatus(raw: TeacherSubmission["status"]): DisplayStatus {
  if (raw === "locked") return "Graded";
  if (raw === "graded") return "Draft";
  if (raw === "not-submitted") return "Pending";
  return "Submitted";
}

function courseLabel(section: TeacherSection): string {
  const subject = subjects.find((item) => item.code === section.section.subjectCode);
  const curriculum = programCurriculums.find(
    (item) =>
      item.programCode === section.section.programCode &&
      item.subjectCode === section.section.subjectCode,
  );
  const course = subject?.departmentCode ?? section.section.programCode;
  return `${course} ${section.section.subjectCode}-${curriculum?.semesterNumber ?? "?"}${section.section.code}`;
}

function StatusText({ status }: { status: DisplayStatus }) {
  const tone =
    status === "Submitted"
      ? "bg-blue-400"
      : status === "Graded"
        ? "bg-emerald-500"
        : status === "Draft"
          ? "bg-amber-400"
          : "bg-slate-300";
  return (
    <span className="inline-flex items-center gap-2 text-slate-700">
      <span aria-hidden="true" className={`size-1.5 rounded-full ${tone}`} />
      {status}
    </span>
  );
}

type GradeDraft = { marks: number; feedback: string; publish: boolean; vivaMarks?: number };

type GradingDrawerProps = {
  row: Row;
  questions: AssessmentQuestion[];
  attempt?: AssessmentAttempt;
  answers: AssessmentAnswer[];
  onClose: () => void;
  onSave: (draft: GradeDraft) => Promise<void>;
  saving: boolean;
  onWrittenMark: (questionId: string, marks: number | null) => void;
};

function GradingDrawer({ row, questions, attempt, answers, onClose, onSave, saving, onWrittenMark }: GradingDrawerProps) {
  const [marks, setMarks] = useState(row.marks != null ? String(row.marks) : "");
  const [vivaMarks, setVivaMarks] = useState(() => {
    const current = isProjectAssessment(row.assessment) ? attempt?.viva?.marks : row.viva?.marks;
    return current != null ? String(current) : "";
  });
  const [feedback, setFeedback] = useState(row.feedback ?? "");
  const [error, setError] = useState("");

  const autoTotal = useMemo(() => calculateAttemptTotal(questions, answers), [questions, answers]);
  const hasMcq = questions.some((question) => question.type === "mcq");
  const isProject = isProjectAssessment(row.assessment);
  const vivaRequired = requiresViva(row.assessment);
  const vivaCap = isProject ? vivaCapFor(row.assessment, questions) : row.maxMarks;

  function handleSave(publish: boolean) {
    const raw = marks.trim();
    const manualScore = hasMcq && raw === "" ? autoTotal : Number(raw);
    if (!Number.isFinite(manualScore) || manualScore < 0 || manualScore > row.maxMarks) {
      setError(`Enter a number between 0 and ${row.maxMarks}.`);
      return;
    }
    const score = isProject && questions.length > 0 ? autoTotal : manualScore;
    let vivaValue: number | undefined;
    if (vivaRequired) {
      const rawViva = vivaMarks.trim();
      vivaValue = rawViva === "" ? 0 : Number(rawViva);
      if (!Number.isFinite(vivaValue) || vivaValue < 0 || vivaValue > vivaCap) {
        setError(isProject
          ? `Viva cannot exceed ${vivaCap} (max marks minus question marks).`
          : `Enter viva marks between 0 and ${vivaCap}.`);
        return;
      }
      if (score + vivaValue > row.maxMarks) {
        setError(`Score plus viva cannot exceed ${row.maxMarks}.`);
        return;
      }
    }
    setError("");
    void onSave({ marks: score, feedback: feedback.trim(), publish, vivaMarks: vivaValue }).catch((cause: unknown) => {
      setError(cause instanceof Error ? cause.message : "Unable to save the grade.");
    });
  }

  return (
    <Sheet open onOpenChange={(open) => { if (!open) onClose(); }}>
      <SheetContent side="right" className="w-full max-w-md overflow-y-auto p-0">
        <SheetHeader className="border-b border-slate-100 px-6 py-5 pr-14">
          <SheetTitle>{row.studentName} · #{row.studentId}</SheetTitle>
          <SheetDescription>{row.assessmentTitle}</SheetDescription>
          <div className="mt-2 flex items-center gap-3 text-xs">
            <StatusText status={row.status} />
            <Link
              to={`/teacher/grading/${studentSlug(row.studentId, row.studentName)}/${assessmentSlug(row.assessmentId, row.assessmentTitle)}`}
              className="text-blue-600 hover:underline"
              onClick={onClose}
            >
              Open full page
            </Link>
          </div>
        </SheetHeader>

        <AssessmentReference assessment={row.assessment} />

        {(questions.length > 0 || isMcqAssessment(row.assessment)) && (
          <AssessmentAnswers
            questions={questions}
            answers={answers}
            submittedAt={attempt?.submittedAt}
            onWrittenMark={onWrittenMark}
          />
        )}

        <section className="px-6 py-6">
          <h3 className="text-[11px] font-medium uppercase tracking-wide text-slate-400">Student submission</h3>
          <div className="mt-3 border-t border-slate-100 pt-4 text-sm">
            {isMcqAssessment(row.assessment) ? (
              <p className="text-slate-500">Answered in-app. See assessment answers above.</p>
            ) : row.submissionType === "digital" ? (
              row.file ? (
                <AttachmentCard file={row.file} />
              ) : (
                <p className="text-slate-500">No file recorded for this digital submission.</p>
              )
            ) : row.submissionType === "physical" ? (
              <p className="text-slate-500">Physical submission. No document attached.</p>
            ) : (
              <p className="text-slate-500">Submission type not recorded.</p>
            )}
          </div>
        </section>

        <section className="px-6 pb-8">
          <h3 className="text-[11px] font-medium uppercase tracking-wide text-slate-400">Grading</h3>
          <div className="mt-3 space-y-4 border-t border-slate-100 pt-4">
            <div className="space-y-1.5">
              <Label htmlFor="grading-marks">Marks</Label>
              <div className="flex items-center gap-2">
                <input
                  id="grading-marks"
                  type="number"
                  inputMode="decimal"
                  step="any"
                  min={0}
                  max={row.maxMarks}
                  value={marks}
                  onChange={(event) => {
                    setMarks(event.target.value);
                    setError("");
                  }}
                  aria-invalid={error ? true : undefined}
                  aria-describedby={error ? "grading-marks-error" : undefined}
                  className="h-9 w-28 rounded-lg border border-slate-200 bg-white px-3 text-sm text-slate-900 outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-500/15"
                />
                <span className="text-sm text-slate-400">/ {row.maxMarks}</span>
              </div>
              {hasMcq && (
                <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500">
                  <span>MCQ auto-marked: {autoTotal} / {row.maxMarks}</span>
                  <Button type="button" size="sm" variant="ghost" onClick={() => { setMarks(String(autoTotal)); setError(""); }}>
                    Apply auto mark
                  </Button>
                </div>
              )}
            </div>
            {vivaRequired && (
              <div className="space-y-1.5">
                <Label htmlFor="grading-viva">Viva marks</Label>
                <div className="flex items-center gap-2">
                  <input
                    id="grading-viva"
                    type="number"
                    inputMode="decimal"
                    step="any"
                    min={0}
                    max={vivaCap}
                    value={vivaMarks}
                    onChange={(event) => {
                      setVivaMarks(event.target.value);
                      setError("");
                    }}
                    aria-invalid={error ? true : undefined}
                    aria-describedby={error ? "grading-marks-error" : undefined}
                    className="h-9 w-28 rounded-lg border border-slate-200 bg-white px-3 text-sm text-slate-900 outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-500/15"
                  />
                  <span className="text-sm text-slate-400">/ {vivaCap}</span>
                </div>
                <p className="text-xs text-slate-500">
                  {isProject
                    ? `Cap is max marks (${row.maxMarks}) minus question marks (${row.maxMarks - vivaCap}).`
                    : `Marks plus viva cannot exceed ${row.maxMarks}.`}
                </p>
              </div>
            )}
            {error && (
              <p id="grading-marks-error" role="alert" className="text-xs text-red-600">
                {error}
              </p>
            )}
            <div className="space-y-1.5">
              <Label htmlFor="grading-feedback">Feedback</Label>
              <Textarea
                id="grading-feedback"
                value={feedback}
                onChange={(event) => setFeedback(event.target.value)}
                placeholder="Optional feedback for the student"
                className="min-h-20 rounded-lg border-slate-200 bg-white text-sm"
              />
            </div>
            <div className="flex flex-wrap gap-2">
              {row.locked ? (
                <Button size="sm" onClick={() => handleSave(true)} disabled={saving}>
                  Save correction
                </Button>
              ) : (
                <>
                  <Button size="sm" variant="outline" onClick={() => handleSave(false)} disabled={saving}>
                    Save draft
                  </Button>
                  <Button size="sm" onClick={() => handleSave(true)} disabled={saving}>
                    Publish &amp; lock
                  </Button>
                </>
              )}
              <Button size="sm" variant="ghost" onClick={onClose} disabled={saving}>
                Cancel
              </Button>
            </div>
            <p className="text-xs text-slate-500">
              {row.locked
                ? "Corrections update the current grade and latest update metadata."
                : "Drafts stay editable; publishing locks the submission."}
            </p>
          </div>
        </section>
      </SheetContent>
    </Sheet>
  );
}

function GradingPage() {
  const {
    submissions,
    assessments,
    setSubmissions,
    assessmentQuestions,
    assessmentAttempts,
    setAssessmentAttempts,
    assessmentAnswers,
    setAssessmentAnswers,
  } = useOutletContext<TeacherContext>();
  const [searchParams] = useSearchParams();
  const initialAssessment = searchParams.get("assessment") ?? "";

  const [courseId, setCourseId] = useState(teacherSections[0]?.id ?? 0);
  const [view, setView] = useState<ViewMode>("assessment");
  const [assessmentId, setAssessmentId] = useState(initialAssessment);
  const [studentId, setStudentId] = useState(students[0]?.id ?? 0);
  const [statusFilter, setStatusFilter] = useState<(typeof STATUS_OPTIONS)[number]>("All statuses");
  const [query, setQuery] = useState("");
  const [drawerRow, setDrawerRow] = useState<Row | null>(null);
  const [saving, setSaving] = useState(false);
  const triggerRef = useRef<HTMLTableRowElement | null>(null);

  const courseAssessments = useMemo(
    () => assessments.filter((assessment) => assessment.sectionId === courseId),
    [assessments, courseId],
  );
  const courseStudents = useMemo(() => getSectionStudents(courseId), [courseId]);

  // Derive the effective selection during render so changing the course cannot
  // leave the selectors pointing at a section they no longer belong to.
  const effectiveAssessmentId = courseAssessments.some((assessment) => assessment.id === assessmentId)
    ? assessmentId
    : courseAssessments.some((assessment) => assessment.id === initialAssessment)
      ? initialAssessment
      : courseAssessments[0]?.id ?? "";
  const effectiveStudentId = courseStudents.some((student) => student.id === studentId)
    ? studentId
    : courseStudents[0]?.id ?? 0;
  const selectedCourse = teacherSections.find((section) => section.id === courseId);
  const selectedStudent = courseStudents.find((student) => student.id === effectiveStudentId);

  const rows = useMemo<Row[]>(() => {
    const courseAssessmentIds = new Set(courseAssessments.map((assessment) => assessment.id));
    return submissions
      .filter((submission) => courseAssessmentIds.has(submission.assessmentId))
      .map((submission) => {
        const assessment = courseAssessments.find((item) => item.id === submission.assessmentId);
        return {
          id: submission.id,
          studentId: submission.studentId,
          studentName: students.find((student) => student.id === submission.studentId)?.name ?? String(submission.studentId),
          assessmentId: submission.assessmentId,
          assessmentTitle: assessment?.title ?? submission.assessmentId,
          assessment: assessment ?? courseAssessments[0],
          submittedAt: submission.submittedAt,
          status: displayStatus(submission.status),
          marks: submission.marks,
          feedback: submission.feedback,
          maxMarks: assessment?.maxMarks ?? 100,
          submissionType: submission.type ?? null,
          file: submission.file,
          viva: submission.viva,
          locked: submission.status === "locked",
        };
      });
  }, [submissions, courseAssessments]);

  const scoped = rows.filter((row) =>
    view === "assessment" ? row.assessmentId === effectiveAssessmentId : row.studentId === effectiveStudentId,
  );
  const q = query.trim().toLowerCase().replace(/^#/, "");
  const filtered = scoped.filter((row) => {
    const statusOk = statusFilter === "All statuses" || row.status === statusFilter;
    const queryOk = !q || (view === "student"
      ? row.assessmentTitle.toLowerCase().includes(q)
      : row.studentName.toLowerCase().includes(q) || String(row.studentId).includes(q));
    return statusOk && queryOk;
  });

  const selectedAssessment = courseAssessments.find((assessment) => assessment.id === effectiveAssessmentId);
  const marksMax = view === "assessment" ? selectedAssessment?.maxMarks ?? 100 : 100;

  const closeDrawer = useCallback(() => {
    setDrawerRow(null);
    triggerRef.current?.focus();
  }, []);

  function openDrawer(row: Row, trigger: HTMLTableRowElement) {
    triggerRef.current = trigger;
    setDrawerRow(row);
  }

  async function saveGrade({ marks, feedback, publish, vivaMarks }: GradeDraft) {
    if (!drawerRow || saving) return;
    const examiner = currentTeacherName();
    const conductedAt = nowTimestamp();
    setSaving(true);
    try {
      const attempt = latestAttemptFor(assessmentAttempts, drawerRow.assessmentId, drawerRow.studentId);
      const answers = attempt ? assessmentAnswers.filter((answer) => answer.attemptId === attempt.id) : [];
      if (drawerRow.assessment.itemType === "assessment" && !attempt) {
        throw new Error("No assessment attempt is available to grade.");
      }
      if (drawerRow.assessment.itemType === "assessment" && attempt) {
        const writtenQuestions = assessmentQuestions.filter((question) => question.assessmentId === drawerRow.assessmentId && question.type !== "mcq");
        for (const question of writtenQuestions) {
          const answer = answers.find((item) => item.questionId === question.id);
          if (answer?.marksAwarded == null) continue;
          await http.put(`/api/attempts/${attempt.id}/answers/${question.id}/mark`, { marksAwarded: answer.marksAwarded });
        }
        if (vivaMarks != null) {
          await http.put(`/api/attempts/${attempt.id}/viva`, {
            status: "conducted", marksAwarded: vivaMarks, conductedAt,
            room: drawerRow.assessment.physicalRoom ?? null, comment: feedback || null,
          });
        }
      }
      const grade = drawerRow.assessment.itemType === "assessment"
        ? await teacherApi.gradeAttempt(Number(attempt!.id), { marksAwarded: marks, feedback })
        : await teacherApi.gradeSubmission(Number(drawerRow.id), { marksAwarded: marks, feedback });
      if (publish) await http.post(`/api/grades/${grade.gradeId}/publish`);

      setSubmissions((previous) => previous.map((submission) => submission.id === drawerRow.id ? {
        ...submission, marks: grade.marksAwarded, feedback: grade.feedback ?? undefined,
        status: publish ? "locked" : "graded", updatedBy: examiner,
        updatedAt: conductedAt,
      } : submission));
      if (attempt && vivaMarks != null) {
        setAssessmentAttempts((previous) => previous.map((item) => item.id === attempt.id
          ? { ...item, viva: { examiner, conductedAt, marks: vivaMarks, comment: feedback || undefined } }
          : item));
      }
      closeDrawer();
    } finally {
      setSaving(false);
    }
  }

  const drawerQuestions = drawerRow
    ? assessmentQuestions.filter((question) => question.assessmentId === drawerRow.assessmentId)
    : [];
  const drawerAttempt = drawerRow
    ? latestAttemptFor(assessmentAttempts, drawerRow.assessmentId, drawerRow.studentId)
    : undefined;
  const drawerAnswers = drawerAttempt
    ? assessmentAnswers.filter((answer) => answer.attemptId === drawerAttempt.id)
    : [];

  function setWrittenMark(questionId: string, value: number | null) {
    if (!drawerAttempt) return;
    setAssessmentAnswers((previous) => previous.map((answer) =>
      answer.attemptId === drawerAttempt.id && answer.questionId === questionId
        ? { ...answer, marksAwarded: value ?? undefined }
        : answer,
    ));
  }

  return (
    <div className="mx-auto max-w-6xl px-6 py-10">
      <div className="flex flex-wrap items-start justify-between gap-6">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-slate-900">Grading</h1>
          <p className="mt-1 text-sm text-slate-500">
            View one assessment across all students, or all assessments for one student.
          </p>
        </div>
        <div className="flex flex-col items-start gap-1.5">
          <span className="flex items-center gap-1.5 text-xs text-slate-500">
            <BookOpen aria-hidden="true" className="size-3.5" />
            Subject
          </span>
          <Select value={String(courseId)} onValueChange={(value) => value && setCourseId(Number(value))}>
            <SelectTrigger className="h-9 w-64 rounded-lg border-slate-200 bg-white">
              <SelectValue>{selectedCourse ? courseLabel(selectedCourse) : "Subject"}</SelectValue>
            </SelectTrigger>
            <SelectContent>
              {teacherSections.map((section) => (
                <SelectItem key={section.id} value={String(section.id)}>
                  {courseLabel(section)}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
      </div>

      <div className="mt-10 flex flex-wrap items-end gap-4">
        <RadioGroup
          value={view}
          onValueChange={(value) => value && setView(value as "student" | "assessment")}
          aria-label="Grading view"
          className="flex w-auto flex-row gap-1 rounded-xl bg-slate-100 p-1"
        >
          {(["student", "assessment"] as const).map((mode) => (
            <Field
              key={mode}
              orientation="horizontal"
              className={`gap-2 rounded-lg px-3 py-1.5 ${view === mode ? "bg-white shadow-sm" : ""}`}
            >
              <RadioGroupItem value={mode} id={`grading-view-${mode}`} />
              <FieldLabel htmlFor={`grading-view-${mode}`} className="font-normal">
                {mode === "student" ? "By Student" : "By Assessment"}
              </FieldLabel>
            </Field>
          ))}
        </RadioGroup>

        <div className="flex flex-col gap-1.5">
          <span className="text-xs text-slate-500">{view === "assessment" ? "Assessment" : "Student"}</span>
          {view === "assessment" ? (
            <Select value={effectiveAssessmentId} onValueChange={(value) => value && setAssessmentId(value)}>
              <SelectTrigger className="h-9 w-64 rounded-lg border-slate-200 bg-white">
                <SelectValue>{selectedAssessment?.title ?? "Assessment"}</SelectValue>
              </SelectTrigger>
              <SelectContent>
                {courseAssessments.map((assessment) => (
                  <SelectItem key={assessment.id} value={assessment.id}>
                    {assessment.title}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          ) : (
            <Select value={String(effectiveStudentId)} onValueChange={(value) => value && setStudentId(Number(value))}>
              <SelectTrigger className="h-9 w-64 rounded-lg border-slate-200 bg-white">
                <SelectValue>
                  {selectedStudent ? `#${selectedStudent.id} — ${selectedStudent.name}` : "Student"}
                </SelectValue>
              </SelectTrigger>
              <SelectContent>
                {courseStudents.map((student) => (
                  <SelectItem key={student.id} value={String(student.id)}>
                    #{student.id} — {student.name}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          )}
        </div>
      </div>

      <div className="mt-4 flex flex-wrap items-end gap-4">
        <div className="flex flex-col gap-1.5">
          <span className="text-xs text-slate-500">Status</span>
          <Select
            value={statusFilter}
            onValueChange={(value) => value && setStatusFilter(value as (typeof STATUS_OPTIONS)[number])}
          >
            <SelectTrigger className="h-9 w-44 rounded-lg border-slate-200 bg-white">
              <SelectValue>{statusFilter}</SelectValue>
            </SelectTrigger>
            <SelectContent>
              {STATUS_OPTIONS.map((option) => (
                <SelectItem key={option} value={option}>
                  {option}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>

        <div className="flex min-w-64 flex-1 flex-col gap-1.5">
          <Label htmlFor="grading-search" className="text-xs font-normal text-slate-500">
            Search
          </Label>
          <div className="relative">
            <Search aria-hidden="true" className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-slate-400" />
            <input
              id="grading-search"
              type="search"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder={view === "student" ? "Search assessments..." : "Search students by name or #ID..."}
              className="h-9 w-full rounded-lg border border-slate-200 bg-white pl-9 pr-3 text-sm text-slate-900 outline-none placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-500/15"
            />
          </div>
        </div>
      </div>

      <div className="mt-8">
        <table className="w-full border-collapse text-sm">
          <caption className="sr-only">Grading results</caption>
          <thead>
            <tr className="border-b border-slate-200 text-left text-[11px] font-medium uppercase tracking-wide text-slate-400">
              <th scope="col" className="hidden px-3 py-3 font-medium sm:table-cell">ID</th>
              <th scope="col" className="hidden px-3 py-3 font-medium sm:table-cell">Student</th>
              <th scope="col" className="px-3 py-3 font-medium sm:hidden">Student</th>
              {view === "student" && (
                <th scope="col" className="px-3 py-3 font-medium">Assessment</th>
              )}
              <th scope="col" className="hidden px-3 py-3 font-medium md:table-cell">Submitted</th>
              <th scope="col" className="px-3 py-3 font-medium">Status</th>
              <th scope="col" className="px-3 py-3 text-right font-medium">
                Marks{view === "assessment" ? ` (out of ${marksMax})` : ""}
              </th>
            </tr>
          </thead>
          <tbody>
            {filtered.length === 0 ? (
              <tr>
                <td colSpan={view === "student" ? 7 : 6} className="px-3 py-16 text-center text-sm text-slate-500">
                  No results for the selected filters.
                  <button
                    type="button"
                    onClick={() => {
                      setQuery("");
                      setStatusFilter("All statuses");
                    }}
                    className="ml-2 text-blue-600 hover:underline"
                  >
                    Clear filters
                  </button>
                </td>
              </tr>
            ) : (
              filtered.map((row) => (
                <tr
                  key={row.id}
                  tabIndex={0}
                  aria-label={`Open grading for ${row.studentName}, student #${row.studentId}${view === "student" ? `, ${row.assessmentTitle}` : ""}`}
                  onClick={(event) => openDrawer(row, event.currentTarget)}
                  onKeyDown={(event) => {
                    if (event.key === "Enter" || event.key === " ") {
                      event.preventDefault();
                      openDrawer(row, event.currentTarget);
                    }
                  }}
                  className="h-14 cursor-pointer border-b border-slate-100 outline-none transition-colors hover:bg-slate-50 focus-visible:bg-slate-50 focus-visible:ring-1 focus-visible:ring-inset focus-visible:ring-slate-300"
                >
                  <td className="hidden px-3 py-3 font-mono text-xs text-slate-400 sm:table-cell">#{row.studentId}</td>
                  <td className="hidden px-3 py-3 font-medium text-slate-900 sm:table-cell">{row.studentName}</td>
                  <td className="px-3 py-3 font-medium text-slate-900 sm:hidden">
                    {row.studentName}
                    <span className="ml-2 font-mono text-xs font-normal text-slate-400">#{row.studentId}</span>
                  </td>
                  {view === "student" && (
                    <td className="px-3 py-3 text-slate-700">{row.assessmentTitle}</td>
                  )}
                  <td className="hidden px-3 py-3 font-mono text-xs text-slate-400 md:table-cell">
                    {row.submittedAt ?? "—"}
                  </td>
                  <td className="px-3 py-3">
                    <StatusText status={row.status} />
                  </td>
                  <td className="px-3 py-3 text-right tabular-nums text-slate-900">
                    {row.marks != null ? (
                      <>
                        {row.marks}
                        <span className="ml-1 text-slate-400">/ {row.maxMarks}</span>
                      </>
                    ) : (
                      <span className="text-slate-400">—</span>
                    )}
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {drawerRow && (
        <GradingDrawer
          row={drawerRow}
          questions={drawerQuestions}
          attempt={drawerAttempt}
          answers={drawerAnswers}
          onClose={closeDrawer}
          onSave={saveGrade}
          onWrittenMark={setWrittenMark}
          saving={saving}
        />
      )}
    </div>
  );
}

export default GradingPage;
