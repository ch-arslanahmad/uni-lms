import { BookOpen, ClipboardCheck, HelpCircle, CalendarDays } from "lucide-react";
import { Link, useNavigate, useOutletContext } from "react-router-dom";
import Dashboard from "../../components/Dashboard";
import { ErrorState, LoadingState } from "../../components/AsyncStates";
import { Badge } from "../../components/ui/badge";
import { Card, CardContent, CardHeader, CardTitle } from "../../components/ui/card";
import type { TeacherContext } from "../../components/teacher/TeacherLayout";
import { useApiQuery } from "../../api";
import { useAuth } from "../../auth/AuthContext";
import { teacherApi } from "../../api/teacher";
import { useAdminStore } from "../../lib/adminStore";

function isUpcoming(dueAt: string): boolean {
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  return new Date(dueAt) >= today;
}

function TeacherDashboard() {
  const { submissions, questions, assessments } = useOutletContext<TeacherContext>();
  const { user } = useAuth();
  const navigate = useNavigate();
  const admin = useAdminStore();
  const sectionsQuery = useApiQuery(teacherApi.listSections, [user?.id], Boolean(user));
  const sections = sectionsQuery.data ?? [];
  const sectionIds = new Set(sections.map((section) => section.sectionId));
  const pendingGrading = submissions.filter((submission) =>
    submission.status === "submitted" && assessments.some((assessment) =>
      assessment.itemType === "assignment" && assessment.id === submission.assessmentId && sectionIds.has(assessment.sectionId),
    ),
  ).length;
  const unanswered = questions.filter((question) =>
    sectionIds.has(question.sectionId) && question.status === "open" && !question.answer,
  ).length;
  const upcoming = assessments
    .filter((assessment) => sectionIds.has(assessment.sectionId) && isUpcoming(assessment.dueAt))
    .sort((a, b) => a.dueAt.localeCompare(b.dueAt))
    .slice(0, 6);

  const stats = [
    { value: sections.length, label: "Assigned Classes", href: "/teacher/classes" },
    { value: pendingGrading, label: "Pending Grading", href: "/teacher/grading" },
    { value: unanswered, label: "Unanswered Questions", href: "/teacher/questions" },
    { value: upcoming.length, label: "Upcoming Assessments", href: "/teacher/classes" },
  ];

  const recentQuestions = questions.filter((question) => sectionIds.has(question.sectionId)).slice(0, 5);

  if (sectionsQuery.loading || !sectionsQuery.data) {
    return <LoadingState label="Loading your assigned classes…" />;
  }
  if (sectionsQuery.error) {
    return <ErrorState message={sectionsQuery.error} onRetry={sectionsQuery.retry} />;
  }

  return (
    <Dashboard
      name={user?.fullName ?? "Teacher"}
      subtitle="Teacher Dashboard - Assigned classes overview"
      stats={stats}
      quickActions={[
        { label: "My Classes", icon: BookOpen, href: "/teacher/classes" },
        { label: "Grading Queue", icon: ClipboardCheck, href: "/teacher/grading" },
        { label: "Questions", icon: HelpCircle, href: "/teacher/questions" },
        { label: "Timetable", icon: CalendarDays, href: "/teacher/timetable" },
      ]}
      tableSlot={
        <div className="space-y-4">
          <Card>
            <CardHeader><CardTitle className="text-base">Published exam deadlines</CardTitle></CardHeader>
            <CardContent className="space-y-2">
              {!admin.academicTerms.some((s) => s.datesheetPublished) ? (
                <p className="text-sm text-muted-foreground">The administrator has not published the midterm and final datesheet yet.</p>
              ) : admin.examDatesheet.filter((entry) => sectionIds.has(entry.sectionId) && isUpcoming(entry.examDate)).length === 0 ? (
                <p className="text-sm text-muted-foreground">No exam dates have been scheduled.</p>
              ) : admin.examDatesheet.filter((entry) => sectionIds.has(entry.sectionId) && isUpcoming(entry.examDate)).map((entry) => {
                const section = sections.find((item) => item.sectionId === entry.sectionId);
                return (
                <div key={entry.id} className="rounded-lg border border-amber-200 bg-amber-50/50 px-3 py-2 text-sm">
                  <p className="font-medium">{entry.examType === "midterm" ? "Midterm" : "Final"} · {section?.subjectCode ?? entry.subjectCode} {section?.subjectTitle ?? entry.subjectTitle}</p>
                  <p className="text-xs text-muted-foreground">
                    {entry.examDate} ({entry.dayOfWeek}) · {entry.timeSlot} · {section ? `${section.programCode ?? ""}-${section.sectionCode}` : `Section ${entry.sectionId}`}
                  </p>
                  <p className="text-xs text-muted-foreground">Prepare and post required material before this date.</p>
                </div>
              ); })}
            </CardContent>
          </Card>
          <Card>
            <CardHeader><CardTitle className="text-base">Upcoming assessments</CardTitle></CardHeader>
            <CardContent className="space-y-2">
              {upcoming.length === 0 ? <p className="text-sm text-muted-foreground">No upcoming assessments.</p> : upcoming.map((a) => {
                const sec = sections.find((section) => section.sectionId === a.sectionId);
                return (
                  <div key={a.id} className="flex items-center justify-between rounded-lg border px-3 py-2 text-sm hover:bg-muted/40">
                    <Link to={`/teacher/classes/${a.sectionId}`} className="min-w-0 flex-1">
                      <p className="font-medium flex flex-wrap items-center gap-2">
                        {a.title}
                        <Badge variant="outline">{a.category}</Badge>
                      </p>
                      <p className="text-xs text-muted-foreground">{sec ? `${sec.subjectCode ?? ""} - ${sec.sectionCode} · ` : ""}Due {a.dueAt}{a.physicalRoom ? ` · ${a.physicalRoom}` : ""}</p>
                    </Link>
                    <div className="flex items-center gap-1 ml-3 shrink-0">
                      <button type="button" title="Grading" aria-label="Grading" className="inline-flex size-8 items-center justify-center rounded-md text-muted-foreground hover:bg-muted hover:text-foreground" onClick={() => navigate(`/teacher/grading?assessment=${a.id}`)}><ClipboardCheck className="size-4" /></button>
                      <button type="button" title="Open class" aria-label="Open class" className="inline-flex size-8 items-center justify-center rounded-md text-muted-foreground hover:bg-muted hover:text-foreground" onClick={() => navigate(`/teacher/classes/${a.sectionId}`)}><BookOpen className="size-4" /></button>
                    </div>
                  </div>
                );
              })}
            </CardContent>
          </Card>
          <Card>
            <CardHeader><CardTitle className="text-base">Recent questions</CardTitle></CardHeader>
            <CardContent className="space-y-2">
              {recentQuestions.length === 0 ? <p className="text-sm text-muted-foreground">No questions yet.</p> : recentQuestions.map((q) => {
                const sec = sections.find((section) => section.sectionId === q.sectionId);
                return (
                  <Link key={q.id} to="/teacher/questions" className="block rounded-lg border px-3 py-2 text-sm hover:bg-muted/40">
                    <p className="font-medium line-clamp-1">{q.question}</p>
                    <p className="text-xs text-muted-foreground">{sec ? `${sec.subjectCode ?? ""} - ${sec.sectionCode} · ` : ""}{q.askedAt} · <span className="capitalize">{q.status}</span></p>
                  </Link>
                );
              })}
            </CardContent>
          </Card>
        </div>
      }
    />
  );
}

export default TeacherDashboard;
