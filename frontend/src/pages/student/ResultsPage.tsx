import { useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import Breadcrumbs from "../../components/student/Breadcrumbs";
import { StatMetric } from "../../components/StatMetric";
import { Button } from "../../components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "../../components/ui/card";
import { SimpleTable, type Column } from "../../components/SimpleTable";
import {
  studentApi,
  type StudentResultCourse,
  type StudentResultSemester,
  type StudentResults,
  type StudentSection,
  type StudentSemester,
} from "../../api/student";
import { useAuth } from "../../auth/AuthContext";

interface ResultRow {
  sectionId: number;
  sectionCode: string;
  subjectCode?: string | null;
  subjectTitle?: string | null;
  semesterId: number;
  semesterNo?: number | null;
  termName?: string | null;
  creditHours: number | null;
  coursePercent: number | null;
  gradeLetter: string | null;
  gradePoints: number | null;
  final: boolean;
  resultsPublishedAt?: string | null;
}

interface SemesterChoice {
  key: number;
  semesterNo?: number | null;
  semesterIds: number[];
}

const columns: Column<ResultRow>[] = [
  {
    key: "sectionCode",
    label: "Subject",
    render: (row) => (
      <div>
        <p className="font-medium">{row.subjectCode ?? row.sectionCode}</p>
        <p className="text-xs text-muted-foreground">{row.subjectTitle ?? ""}</p>
      </div>
    ),
  },
  { key: "creditHours", label: "Credits", render: (row) => row.creditHours ?? "—" },
  { key: "coursePercent", label: "Total", render: (row) => row.coursePercent == null ? "—" : `${row.coursePercent}%` },
  { key: "gradeLetter", label: "Grade", render: (row) => row.gradeLetter ?? "—" },
  { key: "gradePoints", label: "Grade points", render: (row) => row.gradePoints == null ? "—" : row.gradePoints.toFixed(2) },
  {
    key: "final",
    label: "Status",
    render: (row) => row.coursePercent == null
      ? <span className="text-amber-600">{row.resultsPublishedAt ? "Grade pending" : "Awaiting publication"}</span>
      : row.final
        ? <span className="text-emerald-600">Completed</span>
        : <span className="text-amber-600">In progress</span>,
  },
  {
    key: "sectionId",
    label: "Details",
    render: (row) => <Link to={`/student/courses/${row.sectionId}?view=grades`} className="text-blue-600 hover:underline">View</Link>,
  },
];

function resultRow(section: StudentSection, result?: StudentResultCourse, semesterNo?: number): ResultRow {
  if (result) return { ...result, semesterNo: result.semesterNo ?? semesterNo };
  return {
    sectionId: section.sectionId,
    sectionCode: section.sectionCode,
    subjectCode: section.subjectCode,
    subjectTitle: section.subjectTitle,
    semesterId: section.semesterId ?? 0,
    semesterNo,
    termName: section.termName,
    creditHours: null,
    coursePercent: null,
    gradeLetter: null,
    gradePoints: null,
    final: false,
    resultsPublishedAt: section.resultsPublishedAt,
  };
}

function semesterLabel(semester: SemesterChoice) {
  return `Semester ${semester.semesterNo ?? semester.key}`;
}

function ResultsPage() {
  const { user } = useAuth();
  const userId = user?.id;
  const [results, setResults] = useState<StudentResults | null>(null);
  const [sections, setSections] = useState<StudentSection[]>([]);
  const [semesterRecords, setSemesterRecords] = useState<StudentSemester[]>([]);
  const [selected, setSelected] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (userId == null) {
      setLoading(false);
      return;
    }

    setLoading(true);
    setError(null);
    Promise.all([studentApi.getResults(userId), studentApi.listSections(), studentApi.listSemesters()])
      .then(([value, enrolledSections, allSemesters]) => {
        setResults(value);
        setSections(enrolledSections);
        setSemesterRecords(allSemesters);
        const semesterById = new Map(allSemesters.map((record) => [record.semesterId, record]));
        const latestEnrolled = enrolledSections.reduce<number | null>(
          (latest, section) => {
            if (section.semesterId == null) return latest;
            const key = semesterById.get(section.semesterId)?.semesterNo ?? section.semesterId;
            return latest == null || key > latest ? key : latest;
          },
          null,
        );
        setSelected(latestEnrolled ?? value.semesters.at(-1)?.semesterNo ?? value.semesters.at(-1)?.semesterId ?? null);
      })
      .catch(() => setError("Results could not be loaded."))
      .finally(() => setLoading(false));
  }, [userId]);

  const semesters = useMemo(() => {
    const byKey = new Map<number, SemesterChoice>();
    const semesterById = new Map(semesterRecords.map((record) => [record.semesterId, record]));
    const resultById = new Map((results?.semesters ?? []).map((semester: StudentResultSemester) => [semester.semesterId, semester]));
    sections.forEach((section) => {
      if (section.semesterId == null) return;
      const resultSemester = resultById.get(section.semesterId);
      const semesterRecord = semesterById.get(section.semesterId);
      const semesterNo = resultSemester?.semesterNo ?? semesterRecord?.semesterNo;
      const key = semesterNo ?? section.semesterId;
      const existing = byKey.get(key);
      if (existing) {
        if (!existing.semesterIds.includes(section.semesterId)) {
          existing.semesterIds.push(section.semesterId);
        }
      } else {
        byKey.set(key, {
          key,
          semesterNo,
          semesterIds: [section.semesterId],
        });
      }
    });
    return [...byKey.values()].sort((a, b) => a.key - b.key);
  }, [results, sections, semesterRecords]);

  const semester = semesters.find((item) => item.key === selected);
  const semesterResult = results?.semesters.find((item) => semester?.semesterIds.includes(item.semesterId));
  const resultBySection = new Map((results?.courses ?? []).map((course) => [course.sectionId, course]));
  const rows = sections
    .filter((section) => section.semesterId != null && semester?.semesterIds.includes(section.semesterId))
    .map((section) => {
      const semesterNo = semesterRecords.find((record) => record.semesterId === section.semesterId)?.semesterNo;
      return resultRow(section, resultBySection.get(section.sectionId), semesterNo);
    });

  return (
    <div className="mx-auto max-w-7xl space-y-6 px-4 py-8 sm:px-6">
      <Breadcrumbs items={[{ label: "Results" }]} />
      <div>
        <h1 className="text-2xl font-bold">Results</h1>
        <p className="text-sm text-muted-foreground">View your weighted grades by semester, semester GPA, and overall CGPA.</p>
      </div>
      {error && <p className="text-sm text-red-600">{error}</p>}
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <StatMetric label="CGPA" value={results && results.courses.length > 0 ? results.cgpa.toFixed(2) : "—"} highlight />
        <StatMetric label="Semester GPA" value={semesterResult ? semesterResult.semesterGpa.toFixed(2) : "—"} />
        <StatMetric label="Subjects enrolled" value={sections.length} />
        <StatMetric label="Credits earned" value={results?.totalCredits ?? 0} />
      </div>
      {loading ? (
        <Card><CardContent className="py-10 text-center text-sm text-muted-foreground" role="status">Loading courses and results…</CardContent></Card>
      ) : semesters.length === 0 ? (
        <Card><CardContent className="py-10 text-center text-sm text-muted-foreground">No enrolled courses yet.</CardContent></Card>
      ) : (
        <>
          <div className="flex flex-wrap gap-2">
            {semesters.map((item) => (
              <Button key={item.key} size="sm" variant={selected === item.key ? "default" : "outline"} onClick={() => setSelected(item.key)}>
                {semesterLabel(item)}
              </Button>
            ))}
          </div>
          <Card>
            <CardHeader className="flex flex-row items-center justify-between gap-4">
              <CardTitle>{semester ? semesterLabel(semester) : "Semester"}</CardTitle>
              <div className="text-sm text-muted-foreground">
                GPA: <span className="font-semibold text-foreground">{semesterResult ? semesterResult.semesterGpa.toFixed(2) : "—"}</span>
              </div>
            </CardHeader>
            <CardContent>
              <SimpleTable columns={columns} data={rows} searchable={false} searchKeys={["sectionCode", "subjectCode", "subjectTitle"]} />
            </CardContent>
          </Card>
        </>
      )}
    </div>
  );
}

export default ResultsPage;
