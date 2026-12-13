import { useMemo, useState } from "react";
import { Link, useOutletContext, useParams, useSearchParams } from "react-router-dom";
import { MessageCircleQuestion } from "lucide-react";
import Breadcrumbs from "../../components/student/Breadcrumbs";
import { Button } from "../../components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "../../components/ui/card";
import { QuestionThreadCard } from "../../components/student/QuestionThreadCard";
import type { StudentQuestionsContext } from "../../components/student/StudentLayout";
import { ErrorState, LoadingState } from "../../components/AsyncStates";
import { useApiQuery } from "../../api/client";
import { studentApi } from "../../api/student";
import { useAuth } from "../../auth/AuthContext";

function CoursePage() {
  const { offeringId } = useParams();
  const sectionId = offeringId && /^\d+$/.test(offeringId) ? Number(offeringId) : null;
  const [params] = useSearchParams();
  const { questions, saveQuestion } = useOutletContext<StudentQuestionsContext>();
  const { user } = useAuth();
  const view = params.get("view") ?? "course";
  const [askOpen, setAskOpen] = useState(params.get("ask") === "1");
  const [courseNote, setCourseNote] = useState("");
  const course = useApiQuery(async () => {
    if (sectionId === null) throw new Error("Subject not found.");
    const [section, announcements, materials, timetable, assignments, assessments, results] = await Promise.all([
      studentApi.getSection(sectionId),
      studentApi.listAnnouncements(sectionId),
      studentApi.listMaterials(sectionId),
      studentApi.listTimetable(),
      studentApi.listAssignments(sectionId),
      studentApi.listAssessments(sectionId),
      studentApi.getResults(user!.id).catch(() => null),
    ]);
    return {
      section,
      announcements,
      materials,
      timetable: timetable.filter((slot) => slot.sectionId === sectionId),
      assignments,
      assessments,
      grades: results?.courses.filter((row) => row.sectionId === sectionId) ?? [],
    };
  }, [sectionId, user?.id], sectionId !== null && Boolean(user));

  const gradeRows = useMemo(() => course.data?.grades ?? [], [course.data]);
  const grade = gradeRows[0];
  const toTime = (time: string) => time.slice(0, 5);

  if (sectionId === null) return <ErrorState message="This subject link is not valid. Open a subject from My Subjects." onRetry={() => {}} />;
  if (course.loading) return <LoadingState label="Loading subject information…" />;
  if (course.error || !course.data) return <ErrorState message={course.error ?? "Subject data could not be loaded."} onRetry={course.retry} />;

  const { section, announcements, materials, timetable, assignments, assessments } = course.data;
  const contextTo = `/student/courses/${sectionId}`;
  const tabs = [
    { label: "Subject", value: "course", to: contextTo },
    { label: "Grades", value: "grades", to: `${contextTo}?view=grades` },
  ];

  return (
    <div className="mx-auto max-w-7xl space-y-6 px-4 py-8 sm:px-6">
      <Breadcrumbs items={[{ label: "My subjects", to: "/student/courses" }, { label: `${section.subjectCode ?? "Subject"} · ${section.sectionCode}` }]} />
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">{section.subjectCode ?? "Subject"} — {section.subjectTitle ?? "Subject details"}</h1>
          <p className="text-sm text-muted-foreground">{section.sectionCode} · {section.termName ?? "Term"} · {section.programCode ?? "Program"}</p>
        </div>
        <Button variant="outline" size="sm" onClick={() => setAskOpen((value) => !value)}><MessageCircleQuestion className="size-4" /> Ask instructor</Button>
      </div>

      <QuestionThreadCard
        open={askOpen}
        title="Ask instructor"
        note={courseNote}
        onNoteChange={setCourseNote}
        onCancel={() => setAskOpen(false)}
        onSend={(text, visibility) => {
          saveQuestion({ contextType: "course", contextLabel: `${section.subjectCode ?? "Subject"} · ${section.sectionCode}`, contextTo, question: text, visibility });
          setCourseNote("");
        }}
        questions={questions.filter((question) => question.contextTo === contextTo)}
      />

      <nav className="flex flex-wrap gap-1 border-b">
        {tabs.map((tab) => <Link key={tab.value} to={tab.to}><Button variant={view === tab.value ? "default" : "ghost"} size="sm">{tab.label}</Button></Link>)}
      </nav>

      {view === "grades" ? (
        grade ? (
          <div className="grid gap-4 sm:grid-cols-3">
            <Card><CardHeader><CardTitle className="text-sm">Subject result</CardTitle></CardHeader><CardContent className="text-2xl font-bold">{grade.coursePercent.toFixed(2)}%</CardContent></Card>
            <Card><CardHeader><CardTitle className="text-sm">Grade</CardTitle></CardHeader><CardContent className="text-2xl font-bold">{grade.gradeLetter}</CardContent></Card>
            <Card><CardHeader><CardTitle className="text-sm">Grade points</CardTitle></CardHeader><CardContent className="text-2xl font-bold">{grade.gradePoints.toFixed(2)}</CardContent></Card>
          </div>
        ) : <Card><CardHeader><CardTitle>Results not published</CardTitle></CardHeader><CardContent className="text-sm text-muted-foreground">Grades for this subject appear after the section results are published.</CardContent></Card>
      ) : (
        <div className="grid gap-4 lg:grid-cols-2">
          <Card>
            <CardHeader><CardTitle>Announcements</CardTitle></CardHeader>
            <CardContent className="space-y-4">
              {announcements.length === 0 ? <p className="text-sm text-muted-foreground">No announcements yet.</p> : announcements.map((item) => <article key={item.announcementId} className="border-b pb-3 last:border-0"><h2 className="font-medium">{item.title}</h2><p className="text-xs text-muted-foreground">{new Date(item.createdAt).toLocaleString()}</p><p className="mt-1 whitespace-pre-wrap text-sm">{item.body}</p></article>)}
            </CardContent>
          </Card>
          <Card>
            <CardHeader><CardTitle>Class timetable</CardTitle></CardHeader>
            <CardContent className="space-y-2 text-sm">
              {timetable.length === 0 ? <p className="text-muted-foreground">No timetable slots are scheduled for this section.</p> : timetable.map((slot) => <p key={slot.slotId}>{slot.dayOfWeek} · {toTime(slot.startTime)}–{toTime(slot.endTime)} · {slot.room ?? "Room not set"}</p>)}
            </CardContent>
          </Card>
          <Card>
            <CardHeader><CardTitle>Assignments</CardTitle></CardHeader>
            <CardContent className="space-y-2">
              {assignments.length === 0 ? <p className="text-sm text-muted-foreground">No assignments yet.</p> : assignments.map((item) => <Link key={item.assignmentId} to={`/student/assignments/${item.assignmentId}`} className="block rounded-lg border p-3 hover:bg-muted/50"><p className="font-medium">{item.title}</p><p className="text-xs text-muted-foreground">Due {new Date(item.deadline).toLocaleString()} · {item.maxMarks} marks</p></Link>)}
            </CardContent>
          </Card>
          <Card>
            <CardHeader><CardTitle>Assessments</CardTitle></CardHeader>
            <CardContent className="space-y-2">
              {assessments.length === 0 ? <p className="text-sm text-muted-foreground">No assessments yet.</p> : assessments.map((item) => <Link key={item.assessmentId} to={`/student/quizzes/${item.assessmentId}`} className="block rounded-lg border p-3 hover:bg-muted/50"><p className="font-medium">{item.title}</p><p className="text-xs capitalize text-muted-foreground">{item.kind} · {item.mode} · due {new Date(item.deadline).toLocaleString()}</p></Link>)}
            </CardContent>
          </Card>
          <Card className="lg:col-span-2">
            <CardHeader><CardTitle>Subject materials</CardTitle></CardHeader>
            <CardContent className="flex flex-wrap gap-3">
              {materials.length === 0 ? <p className="text-sm text-muted-foreground">No subject materials yet.</p> : materials.map((item) => item.fileId
                ? <a key={item.materialId} href={`/api/files/${item.fileId}`} className="rounded-lg border px-3 py-2 text-sm hover:bg-muted">{item.name} · Download</a>
                : item.externalUrl
                  ? <a key={item.materialId} href={item.externalUrl} target="_blank" rel="noreferrer" className="rounded-lg border px-3 py-2 text-sm hover:bg-muted">{item.name} · Open link</a>
                  : <span key={item.materialId} className="rounded-lg border px-3 py-2 text-sm">{item.name}</span>)}
            </CardContent>
          </Card>
        </div>
      )}
    </div>
  );
}

export default CoursePage;
