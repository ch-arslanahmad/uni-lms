import { useMemo, useState } from "react";
import { ArrowUpDown, BookOpen } from "lucide-react";
import { Link } from "react-router-dom";
import Breadcrumbs from "../../components/student/Breadcrumbs";
import { Button } from "../../components/ui/button";
import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "../../components/ui/card";
import { SearchInput } from "../../components/SearchInput";
import { ErrorState, LoadingState } from "../../components/AsyncStates";
import { useApiQuery } from "../../api/client";
import { studentApi } from "../../api/student";
import { useAuth } from "../../auth/AuthContext";

function MyCourses() {
  const { user } = useAuth();
  const [query, setQuery] = useState("");
  const [sortAsc, setSortAsc] = useState(true);
  const courses = useApiQuery(async () => {
    const sections = await studentApi.listSections();
    return Promise.all(sections.map(async (section) => {
      const [assignments, assessments, announcements, materials] = await Promise.all([
        studentApi.listAssignments(section.sectionId),
        studentApi.listAssessments(section.sectionId),
        studentApi.listAnnouncements(section.sectionId),
        studentApi.listMaterials(section.sectionId),
      ]);
      return { section, assignmentCount: assignments.length, assessmentCount: assessments.length, announcementCount: announcements.length, materialCount: materials.length };
    }));
  }, [user?.id], Boolean(user));

  const rows = useMemo(() => {
    const search = query.trim().toLowerCase();
    return [...(courses.data ?? [])]
      .filter(({ section }) => `${section.subjectCode ?? ""} ${section.subjectTitle ?? ""} ${section.sectionCode} ${section.termName ?? ""}`.toLowerCase().includes(search))
      .sort((a, b) => sortAsc
        ? (a.section.subjectTitle ?? "").localeCompare(b.section.subjectTitle ?? "")
        : (b.section.subjectTitle ?? "").localeCompare(a.section.subjectTitle ?? ""));
  }, [courses.data, query, sortAsc]);

  if (courses.loading) return <LoadingState label="Loading your subjects…" />;
  if (courses.error) return <ErrorState message={courses.error} onRetry={courses.retry} />;

  return (
    <div className="mx-auto max-w-7xl space-y-6 px-4 py-8 sm:px-6">
      <Breadcrumbs items={[{ label: "My subjects" }]} />
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div><h1 className="text-2xl font-bold">My Subjects</h1><p className="text-sm text-muted-foreground">Subjects you are enrolled in, loaded from your account.</p></div>
        <Button variant="outline" size="sm" onClick={() => setSortAsc((value) => !value)}><ArrowUpDown className="size-4" /> Name {sortAsc ? "A–Z" : "Z–A"}</Button>
      </div>
      <SearchInput value={query} onChange={setQuery} placeholder="Search subjects" />
      {rows.length === 0 ? (
        <Card><CardContent className="py-12 text-center text-sm text-muted-foreground">{query ? "No subjects match your search." : "No subjects are assigned to this account yet."}</CardContent></Card>
      ) : (
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          {rows.map(({ section, assignmentCount, assessmentCount, announcementCount, materialCount }) => (
            <Card key={section.sectionId} className="flex h-full flex-col">
              <CardHeader>
                <CardDescription className="text-xs uppercase tracking-wide">{section.programCode ?? "Program"} · {section.termName ?? "Term"}</CardDescription>
                <CardTitle>{section.subjectCode ?? `Section ${section.sectionId}`} · {section.sectionCode}</CardTitle>
                <CardDescription>{section.subjectTitle ?? "Subject title unavailable"}</CardDescription>
              </CardHeader>
              <CardContent className="space-y-2 text-sm text-muted-foreground">
                <p>Teacher: {section.teacherName ?? "Not assigned"}</p>
                <p>{assignmentCount} assignments · {assessmentCount} assessments</p>
                <p>{announcementCount} announcements · {materialCount} materials</p>
              </CardContent>
              <CardFooter className="mt-auto">
                <Link to={`/student/courses/${section.sectionId}`} className="w-full"><Button size="sm" variant="outline" className="w-full"><BookOpen className="size-4" /> Open subject</Button></Link>
              </CardFooter>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}

export default MyCourses;
