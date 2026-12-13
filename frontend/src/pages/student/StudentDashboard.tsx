import { useEffect, useMemo, useState } from "react";
import { Clock, ListTodo } from "lucide-react";
import { Link } from "react-router-dom";
import Breadcrumbs from "../../components/student/Breadcrumbs";
import { StatMetric } from "../../components/StatMetric";
import { SearchInput } from "../../components/SearchInput";
import { Button } from "../../components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "../../components/ui/card";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "../../components/ui/select";
import { ErrorState, LoadingState } from "../../components/AsyncStates";
import { studentApi, type StudentSection } from "../../api/student";
import { useAuth } from "../../auth/AuthContext";

type Activity = { id: number; title: string; due: string; sectionId: number; course: string; kind: "assignment" | "assessment" };

function StudentDashboard() {
  const { user } = useAuth();
  const [sections, setSections] = useState<StudentSection[]>([]);
  const [activities, setActivities] = useState<Activity[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [query, setQuery] = useState("");
  const [sort, setSort] = useState("Due date");
  const [timeframe, setTimeframe] = useState("Next 7 days");
  const [courseFilter, setCourseFilter] = useState("All subjects");

  async function load() {
    setLoading(true);
    setError(null);
    try {
      const enrolled = await studentApi.listSections();
      const grouped = await Promise.all(enrolled.map(async (section) => {
        const [assignments, assessments] = await Promise.all([
          studentApi.listAssignments(section.sectionId),
          studentApi.listAssessments(section.sectionId),
        ]);
        const course = section.subjectCode ?? section.sectionCode;
        return [
          ...assignments.map((item) => ({ id: item.assignmentId, title: item.title, due: item.deadline, sectionId: section.sectionId, course, kind: "assignment" as const })),
          ...assessments.map((item) => ({ id: item.assessmentId, title: item.title, due: item.deadline, sectionId: section.sectionId, course, kind: "assessment" as const })),
        ];
      }));
      setSections(enrolled);
      setActivities(grouped.flat());
    } catch {
      setError("Dashboard data could not be loaded.");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { void load(); }, [user?.id]);

  const filtered = useMemo(() => {
    const today = new Date();
    const days = timeframe === "Next 7 days" ? 7 : timeframe === "Next 30 days" ? 30 : null;
    const cutoff = days == null ? null : new Date(today.getTime() + days * 86400000);
    const rows = activities.filter((item) => {
      const due = new Date(item.due);
      return item.title.toLowerCase().includes(query.toLowerCase()) &&
        (courseFilter === "All subjects" || item.course === courseFilter) &&
        (!cutoff || (due >= today && due <= cutoff));
    });
    return [...rows].sort((a, b) => sort === "Title" ? a.title.localeCompare(b.title) : a.due.localeCompare(b.due));
  }, [activities, query, sort, timeframe, courseFilter]);

  if (loading) return <LoadingState label="Loading your dashboard…" />;
  if (error) return <ErrorState message={error} onRetry={() => void load()} />;

  return <div className="mx-auto max-w-7xl space-y-6 px-4 py-8 sm:px-6"><Breadcrumbs items={[{ label: "Dashboard" }]} /><div className="flex flex-wrap items-start justify-between gap-3"><div><h1 className="text-2xl font-bold">Hello <span className="text-blue-500">{user?.fullName ?? "Student"}</span></h1><p className="text-sm text-muted-foreground">Your enrolled subjects and upcoming work</p></div><Link to="/student/results"><Button variant="outline" size="sm">View results</Button></Link></div><div className="grid grid-cols-2 gap-4 lg:grid-cols-4"><Link to="/student/courses"><StatMetric label="Subjects Enrolled" value={sections.length} /></Link><Link to="/student/results"><StatMetric label="Results" value="View" /></Link><StatMetric label="Upcoming activities" value={activities.length} highlight /><StatMetric label="Activities shown" value={filtered.length} /></div><Card><CardHeader><CardTitle className="flex items-center gap-2"><ListTodo className="size-4" /> Upcoming work</CardTitle></CardHeader><CardContent className="space-y-4"><div className="flex flex-wrap gap-2"><Select value={timeframe} onValueChange={(v) => v && setTimeframe(v)}><SelectTrigger className="w-40"><SelectValue /></SelectTrigger><SelectContent>{["Next 7 days", "Next 30 days", "All"].map((v) => <SelectItem key={v} value={v}>{v}</SelectItem>)}</SelectContent></Select><Select value={sort} onValueChange={(v) => v && setSort(v)}><SelectTrigger className="w-36"><SelectValue /></SelectTrigger><SelectContent>{["Due date", "Title"].map((v) => <SelectItem key={v} value={v}>{v}</SelectItem>)}</SelectContent></Select><Select value={courseFilter} onValueChange={(v) => v && setCourseFilter(v)}><SelectTrigger className="w-44"><SelectValue /></SelectTrigger><SelectContent>{["All subjects", ...sections.map((s) => s.subjectCode ?? s.sectionCode)].map((v) => <SelectItem key={v} value={v}>{v}</SelectItem>)}</SelectContent></Select><SearchInput value={query} onChange={setQuery} placeholder="Search activities" /></div>{filtered.length === 0 ? <p className="py-8 text-center text-sm text-muted-foreground">No activities match this view.</p> : <ul className="space-y-2">{filtered.map((item) => <li key={`${item.kind}-${item.id}`}><Link to={item.kind === "assignment" ? `/student/assignments/${item.id}` : `/student/quizzes/${item.id}`} className="flex items-center justify-between gap-3 rounded-lg border px-3 py-2 hover:bg-muted/50"><div><p className="text-sm font-medium">{item.title}</p><p className="text-xs text-muted-foreground">{item.course} · {item.kind}</p></div><span className="flex items-center gap-1 text-xs text-amber-600"><Clock className="size-3" /> {new Date(item.due).toLocaleString()}</span></Link></li>)}</ul>}</CardContent></Card></div>;
}

export default StudentDashboard;
