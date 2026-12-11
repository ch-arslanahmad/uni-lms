import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import Breadcrumbs from "../../components/student/Breadcrumbs";
import { StatMetric } from "../../components/StatMetric";
import { Button } from "../../components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "../../components/ui/card";
import { SimpleTable, type Column } from "../../components/SimpleTable";
import { studentApi, type StudentResultCourse, type StudentResults } from "../../api/student";
import { useAuth } from "../../auth/AuthContext";

const columns: Column<StudentResultCourse>[] = [
  { key: "sectionCode", label: "Course", render: (r) => <div><p className="font-medium">{r.subjectCode ?? r.sectionCode}</p><p className="text-xs text-muted-foreground">{r.subjectTitle ?? ""}</p></div> },
  { key: "creditHours", label: "Credits" }, { key: "coursePercent", label: "Total", render: (r) => `${r.coursePercent}%` }, { key: "gradeLetter", label: "Grade" },
  { key: "gradePoints", label: "Grade points", render: (r) => r.gradePoints.toFixed(2) }, { key: "final", label: "Status", render: (r) => r.final ? <span className="text-emerald-600">Completed</span> : <span className="text-amber-600">In progress</span> },
  { key: "sectionId", label: "Details", render: (r) => <Link to={`/student/courses/${r.sectionId}?view=grades`} className="text-blue-600 hover:underline">View</Link> },
];

function ResultsPage() {
  const { user } = useAuth(); const [results, setResults] = useState<StudentResults | null>(null); const [selected, setSelected] = useState<number | null>(null); const [error, setError] = useState<string | null>(null);
  useEffect(() => { if (!user) return; studentApi.getResults(user.id).then((value) => { setResults(value); setSelected(value.semesters.at(-1)?.semesterId ?? null); }).catch(() => setError("Results could not be loaded.")); }, [user]);
  const semester = results?.semesters.find((item) => item.semesterId === selected); const rows = results?.courses.filter((item) => item.semesterId === selected) ?? [];
  return <div className="mx-auto max-w-7xl space-y-6 px-4 py-8 sm:px-6"><Breadcrumbs items={[{ label: "Results" }]} /><div><h1 className="text-2xl font-bold">Results</h1><p className="text-sm text-muted-foreground">View your grades by semester, semester GPA, and overall CGPA.</p></div>{error && <p className="text-sm text-red-600">{error}</p>}<div className="grid grid-cols-2 gap-4 lg:grid-cols-4"><StatMetric label="CGPA" value={results ? results.cgpa.toFixed(2) : "—"} highlight /><StatMetric label="Semester GPA" value={semester ? semester.semesterGpa.toFixed(2) : "—"} /><StatMetric label="Completed courses" value={results?.courses.filter((r) => r.final).length ?? 0} /><StatMetric label="Credits earned" value={results?.totalCredits ?? 0} /></div><div className="flex flex-wrap gap-2">{(results?.semesters ?? []).map((item) => <Button key={item.semesterId} size="sm" variant={selected === item.semesterId ? "default" : "outline"} onClick={() => setSelected(item.semesterId)}>Semester {item.semesterNo ?? item.semesterId}</Button>)}</div><Card><CardHeader className="flex flex-row items-center justify-between gap-4"><CardTitle>Semester {semester?.semesterNo ?? selected ?? "—"}</CardTitle><div className="text-sm text-muted-foreground">GPA: <span className="font-semibold text-foreground">{semester ? semester.semesterGpa.toFixed(2) : "—"}</span></div></CardHeader><CardContent><SimpleTable columns={columns} data={rows} searchable={false} searchKeys={["sectionCode", "subjectCode", "subjectTitle"]} /></CardContent></Card></div>;
}
export default ResultsPage;
