import { useEffect, useState } from "react";
import { Clock, MessageCircleQuestion } from "lucide-react";
import { Link, useNavigate, useOutletContext, useParams, useSearchParams } from "react-router-dom";
import Breadcrumbs from "../../components/student/Breadcrumbs";
import { Button } from "../../components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "../../components/ui/card";
import { SubmissionFileUpload } from "../../components/student/SubmissionFileUpload";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "../../components/ui/select";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from "../../components/ui/dialog";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "../../components/ui/table";
import { QuestionThreadCard } from "../../components/student/QuestionThreadCard";
import type { StudentQuestionsContext } from "../../components/student/StudentLayout";
import {
  activityLabel,
  activityPath,
  allActivities,
  availabilityStatus,
  findActivity,
  offerings,
  requiresPhysicalActivity,
  requiresStudentUpload,
  requiresViva,
  type Activity,
  type QuestionVisibility,
} from "../../mock/student";
import { areResultsPublished, fileToSubmissionFile, type SubmissionFile } from "../../api";
import { studentApi } from "../../api/student";

function ActivityBar({ activity }: { activity?: Activity }) {
  const navigate = useNavigate();
  const all = allActivities();
  const index = activity ? all.findIndex((a) => a.id === activity.id) : -1;
  const prev = all[index - 1];
  const next = all[index + 1];
  const to = (a: Activity) => activityPath(a);
  return (
    <div className="flex flex-wrap items-center justify-between gap-2 rounded-lg border bg-card px-4 py-3">
      <Link to={prev ? to(prev) : "#"}>
        <Button variant="outline" size="sm" disabled={!prev}>Prev Section</Button>
      </Link>
      <Select
        value={activity?.id}
        onValueChange={(v) => {
          const selected = all.find((a) => a.id === v);
          if (selected) navigate(to(selected));
        }}
      >
        <SelectTrigger className="w-64">
          <SelectValue placeholder="Jump to..." />
        </SelectTrigger>
        <SelectContent>
          {all.map((a) => (
            <SelectItem key={a.id} value={a.id}>{a.title}</SelectItem>
          ))}
        </SelectContent>
      </Select>
      <Link to={next ? to(next) : "#"}>
        <Button variant="outline" size="sm" disabled={!next}>Next Activity</Button>
      </Link>
    </div>
  );
}

function AssignmentPage() {
  const { assignmentId } = useParams();
  const [params] = useSearchParams();
  const { questions, saveQuestion } = useOutletContext<StudentQuestionsContext>();
  const mockActivity = findActivity(assignmentId);
  const numericAssignmentId = assignmentId && /^\d+$/.test(assignmentId) ? Number(assignmentId) : null;
  const [backendAssignment, setBackendAssignment] = useState<Awaited<ReturnType<typeof studentApi.getAssignment>> | null>(null);
  const [backendSubmission, setBackendSubmission] = useState<Awaited<ReturnType<typeof studentApi.listAssignmentSubmissions>>[number] | null>(null);
  const [backendLoading, setBackendLoading] = useState(numericAssignmentId !== null);
  const [backendError, setBackendError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [actionLoading, setActionLoading] = useState(false);
  const [submitted, setSubmitted] = useState(mockActivity?.submitted ?? false);
  const [fileName, setFileName] = useState("");
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [uploadedFile, setUploadedFile] = useState<SubmissionFile | null>(null);
  const [askOpen, setAskOpen] = useState(params.get("ask") === "1" || params.get("extension") === "1");
  const [extensionMode, setExtensionMode] = useState(params.get("extension") === "1");
  const [noteDraft, setNoteDraft] = useState(() =>
    params.get("extension") ? "Extension request: Reason - \nNeeded until - \nWork completed so far - " : "",
  );
  const [savedNote, setSavedNote] = useState("");
  const [confirmRemove, setConfirmRemove] = useState(false);

  useEffect(() => {
    if (numericAssignmentId === null) return;
    let active = true;
    setBackendLoading(true);
    setBackendError(null);
    Promise.all([
      studentApi.getAssignment(numericAssignmentId),
      studentApi.listAssignmentSubmissions(numericAssignmentId),
    ])
      .then(([assignment, submissions]) => {
        if (!active) return;
        setBackendAssignment(assignment);
        setBackendSubmission(submissions[0] ?? null);
        setSubmitted(Boolean(submissions[0]));
      })
      .catch((reason: unknown) => {
        if (!active) return;
        setBackendError(reason instanceof Error ? reason.message : "Could not load the assignment.");
      })
      .finally(() => {
        if (active) setBackendLoading(false);
      });
    return () => { active = false; };
  }, [numericAssignmentId]);

  if (backendLoading) {
    return <div className="mx-auto max-w-7xl px-4 py-8">Loading assignment…</div>;
  }
  if (backendError) {
    return <div className="mx-auto max-w-7xl px-4 py-8 text-destructive">{backendError}</div>;
  }
  const displayedActivity: Activity | undefined = backendAssignment
    ? {
      id: String(backendAssignment.assignmentId),
      itemType: "assignment" as const,
      title: backendAssignment.title,
      opened: backendAssignment.opensAt.slice(0, 10),
      due: backendAssignment.deadline.slice(0, 10),
      submitted: Boolean(backendSubmission),
      max: backendAssignment.maxMarks,
      submissionMode: "upload" as const,
    } as Activity
    : mockActivity;
  if (!displayedActivity) {
    return <div className="mx-auto max-w-7xl px-4 py-8">Activity not found.</div>;
  }
  const activity = displayedActivity;
  const offering = offerings.find((o) => o.weeks.some((w) => w.activities.some((a) => a.id === activity.id)));
  const graded = activity.graded ?? false;
  const showGrade = graded && areResultsPublished(offering?.sectionId);
  const canUpload = requiresStudentUpload(activity);
  const isPhysical = requiresPhysicalActivity(activity);
  const dueTone = graded || submitted
    ? "text-emerald-600"
    : activity.due < "2026-11-22"
      ? "text-red-600"
      : activity.due <= "2026-11-24"
        ? "text-amber-600"
        : "text-emerald-600";
  const dueLabel = graded || submitted
    ? `Due ${activity.due}`
    : activity.due < "2026-11-22"
      ? `Past due - ${activity.due}`
      : activity.due <= "2026-11-24"
        ? `Due soon - ${activity.due}`
        : `Due ${activity.due}`;
  const eventQuestions = questions.filter((q) => q.contextTo === `/student/assignments/${activity.id}`);
  const availability = availabilityStatus(activity.opened, activity.closed ?? activity.due);
  const locked = availability === "upcoming";
  const closed = availability === "closed";

  return (
    <div className="mx-auto max-w-5xl space-y-6 px-4 py-8 sm:px-6">
      <Breadcrumbs items={[
        { label: "My courses", to: "/student/courses" },
        { label: offering?.code ?? "Course", to: offering ? `/student/courses/${offering.offeringId}` : undefined },
        { label: activityLabel(activity) },
      ]} />
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">{activity.title}</h1>
          <p className="text-sm text-muted-foreground">
            Opened {activity.opened} - Max {activity.max} marks
          </p>
          <p className={`mt-1 flex items-center gap-1 text-sm font-medium ${dueTone}`}>
            <Clock className="size-4" /> {dueLabel}
          </p>
          <p className="mt-1 text-xs text-muted-foreground">Type: {activityLabel(activity)}</p>
        </div>
        <div className="flex gap-2">
          <Button variant="outline" size="sm" onClick={() => { setExtensionMode(false); setAskOpen((v) => !v); setTimeout(() => document.getElementById("question-thread-note")?.focus(), 0); }}>
            <MessageCircleQuestion className="size-4" /> Ask teacher
          </Button>
          {!graded && activity.itemType === "assignment" && (
            <Button variant="outline" size="sm" onClick={() => { setExtensionMode(true); setAskOpen(true); setNoteDraft((d) => d || "Extension request: Reason - \nNeeded until - \nWork completed so far - "); setTimeout(() => document.getElementById("question-thread-note")?.focus(), 0); }}>
              <Clock className="size-4" /> Request time
            </Button>
          )}
        </div>
      </div>

      {(locked || closed) && (
        <Card>
          <CardHeader>
            <CardTitle>{locked ? "Not open yet" : "Submission window closed"}</CardTitle>
          </CardHeader>
          <CardContent className="text-sm text-muted-foreground">
            {locked
              ? `Details and submission become available on ${activity.opened}.`
              : `The window closed on ${activity.closed ?? activity.due}. Ask your teacher if you need an extension.`}
          </CardContent>
        </Card>
      )}

      <QuestionThreadCard
        open={askOpen}
        title={extensionMode ? "Request time" : "Questions & responses"}
        inputLabel={extensionMode ? "Request details" : "Your question"}
        placeholder={extensionMode ? "Reason, needed until, work completed so far" : "Ask one clear question, if needed"}
        note={noteDraft}
        onNoteChange={setNoteDraft}
        onCancel={() => setAskOpen(false)}
        onSend={(text, visibility: QuestionVisibility) => {
          setSavedNote(text);
          saveQuestion({ contextType: "event", contextLabel: activity.title, contextTo: `/student/assignments/${activity.id}`, question: text, visibility });
          setNoteDraft("");
          setAskOpen(false);
        }}
        questions={eventQuestions}
      />

      {graded && !showGrade && (
        <Card>
          <CardHeader><CardTitle>Feedback &amp; grading</CardTitle></CardHeader>
          <CardContent className="text-sm text-muted-foreground">
            Your result has been recorded. Marks and feedback appear after the section results are published.
          </CardContent>
        </Card>
      )}

      {showGrade && (
        <Card>
          <CardHeader><CardTitle>Feedback &amp; grading</CardTitle></CardHeader>
          <CardContent className="space-y-1 text-sm">
            <p className="text-xl font-bold">{activity.score?.toFixed(2)} / {activity.max.toFixed(2)}</p>
            <p>Graded on 2026-09-12 14:30</p>
            <p>Good structure - ensure every claim is backed by your SQL output.</p>
            <p>Graded by Imran Razzaq</p>
          </CardContent>
        </Card>
      )}

      {!locked && (
        <Card>
          <CardHeader><CardTitle>Submission requirements</CardTitle></CardHeader>
          <CardContent className="space-y-2 text-sm">
            {canUpload && <p>Attachment upload required.</p>}
            {activity.physical && (
              <p>
                {isPhysical ? "Physical submission" : "Viva venue"}: {activity.physical.timeWindow}, {activity.physical.room}.{" "}
                {isPhysical ? "You can come any working day before and on the due date." : "Attend your viva at this venue."}
              </p>
            )}
            {requiresViva(activity) && (
              <p>
                {activity.kind === "project"
                  ? "Your project attempt requires a viva."
                  : "This physical submission requires a viva."}{" "}
                The teacher records the result before results are published.
              </p>
            )}
            {!canUpload && !isPhysical && <p>No online submission required.</p>}
          </CardContent>
        </Card>
      )}

      <Card>
        <CardHeader><CardTitle>Submission</CardTitle></CardHeader>
        <CardContent className="space-y-4">
          {!graded && !submitted && !locked && !closed && (
            <div className="space-y-3">
              {canUpload && (
                <SubmissionFileUpload
                  id="file"
                  fileName={fileName}
                  onFileChange={setFileName}
                  onFileSelected={(file) => { setSelectedFile(file); setUploadedFile(null); setActionError(null); }}
                />
              )}
              {uploadedFile && <p className="text-xs text-muted-foreground">Selected: {uploadedFile.name} · {uploadedFile.mimeType} · {uploadedFile.size} bytes</p>}
              <Button
                onClick={async () => {
                  if (canUpload && !fileName) return;
                  if (numericAssignmentId === null) {
                    setSubmitted(true);
                    return;
                  }
                  setActionLoading(true);
                  setActionError(null);
                  try {
                    const now = new Date().toISOString();
                    const submission = await studentApi.submitAssignment(numericAssignmentId, {
                      submissionMode: canUpload ? "upload" : "physical",
                      firstSubmittedAt: now,
                      submittedAt: now,
                    });
                    setBackendSubmission(submission);
                    setSubmitted(true);
                    if (selectedFile) {
                      const uploaded = await fileToSubmissionFile(selectedFile, "submission", submission.submissionId);
                      setUploadedFile(uploaded);
                    }
                  } catch (reason: unknown) {
                    setActionError(reason instanceof Error ? reason.message : "Could not submit the assignment.");
                  } finally {
                    setActionLoading(false);
                  }
                }}
                disabled={(canUpload && !fileName) || actionLoading}
              >
                {actionLoading ? "Submitting…" : isPhysical && !canUpload ? "Mark as submitted" : "Add submission"}
              </Button>
              {canUpload && !fileName && <p className="text-xs text-muted-foreground">Select a file to submit.</p>}
              {actionError && <p className="text-sm text-destructive">{actionError}</p>}
            </div>
          )}

          {!graded && submitted && !closed && (
            <div className="flex flex-wrap items-center gap-2">
              <Button size="sm" variant="outline" onClick={() => { setNoteDraft(savedNote); setSubmitted(false); }}>Edit submission</Button>
              {numericAssignmentId === null && <Button size="sm" variant="destructive" onClick={() => setConfirmRemove(true)}>Remove submission</Button>}
            </div>
          )}

          {graded && <p className="rounded-lg bg-green-500/10 px-3 py-2 text-sm text-green-700">Graded and locked. No further edits allowed.</p>}
          {closed && !graded && <p className="rounded-lg bg-muted px-3 py-2 text-sm text-muted-foreground">Submissions are closed. Your existing submission is shown below.</p>}

          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Field</TableHead>
                <TableHead>Value</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              <TableRow><TableCell>Submission status</TableCell><TableCell>{submitted ? "Submitted for grading" : "No submissions have been made yet"}</TableCell></TableRow>
              <TableRow><TableCell>Grading status</TableCell><TableCell>{showGrade ? "Graded" : graded ? "Awaiting publication" : "Not graded"}</TableCell></TableRow>
              <TableRow><TableCell>Time remaining</TableCell><TableCell className={dueTone}>{dueLabel}</TableCell></TableRow>
              <TableRow><TableCell>Last modified</TableCell><TableCell>{submitted ? "2026-11-21 09:15" : "-"}</TableCell></TableRow>
              <TableRow><TableCell>Uploaded file</TableCell><TableCell>{submitted && fileName ? fileName : submitted && !canUpload ? "Physical submission" : "-"}</TableCell></TableRow>
              <TableRow><TableCell>Question for teacher</TableCell><TableCell>{savedNote || "No question submitted."}</TableCell></TableRow>
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      <Dialog open={confirmRemove} onOpenChange={setConfirmRemove}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Remove submission?</DialogTitle>
            <DialogDescription>This clears your submission for this activity.</DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button variant="outline" onClick={() => setConfirmRemove(false)}>Cancel</Button>
            <Button variant="destructive" onClick={() => { setSubmitted(false); setFileName(""); setSavedNote(""); setNoteDraft(""); setConfirmRemove(false); }}>Remove</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <ActivityBar activity={activity} />
    </div>
  );
}

export default AssignmentPage;
