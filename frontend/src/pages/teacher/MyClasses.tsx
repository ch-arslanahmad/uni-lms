import { Users } from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import Breadcrumbs from "../../components/student/Breadcrumbs";
import { SearchInput } from "../../components/SearchInput";
import FilterSelect from "../../components/FilterSelect";
import { LoadingState, ErrorState } from "../../components/AsyncStates";
import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "../../components/ui/card";
import { Button } from "../../components/ui/button";
import { Empty, EmptyDescription, EmptyHeader, EmptyTitle } from "../../components/ui/empty";
import { teacherApi, type TeacherSectionRecord, type TeacherTimetableSlot } from "../../api/teacher";

const WEEKDAYS = ["monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"];

function scheduleLabel(sectionId: number, slots: TeacherTimetableSlot[]) {
  return slots
    .filter((slot) => slot.sectionId === sectionId)
    .sort((a, b) => WEEKDAYS.indexOf(a.dayOfWeek.toLowerCase()) - WEEKDAYS.indexOf(b.dayOfWeek.toLowerCase()) || a.startTime.localeCompare(b.startTime))
    .map((slot) => `${slot.dayOfWeek.slice(0, 3)} ${slot.startTime.slice(0, 5)}–${slot.endTime.slice(0, 5)}${slot.room ? ` · ${slot.room}` : ""}`)
    .join(", ");
}

function MyClasses() {
  const [sections, setSections] = useState<TeacherSectionRecord[]>([]);
  const [slots, setSlots] = useState<TeacherTimetableSlot[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [query, setQuery] = useState("");
  const [term, setTerm] = useState("All");

  useEffect(() => {
    let active = true;
    Promise.all([teacherApi.listSections(), teacherApi.listTimetable()])
      .then(([sectionData, timetableData]) => {
        if (!active) return;
        setSections(sectionData);
        setSlots(timetableData);
      })
      .catch((reason: unknown) => { if (active) setError(reason instanceof Error ? reason.message : "Could not load assigned classes."); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, []);

  const terms = useMemo(() => ["All", ...new Set(sections.map((section) => section.termName).filter((value): value is string => Boolean(value)))], [sections]);
  const filtered = useMemo(() => sections.filter((section) => {
    const searchText = `${section.subjectCode ?? ""} ${section.subjectTitle ?? ""} ${section.sectionCode} ${section.programCode ?? ""}`.toLowerCase();
    return searchText.includes(query.toLowerCase()) && (term === "All" || section.termName === term);
  }), [sections, query, term]);

  if (loading) return <LoadingState label="Loading assigned classes…" />;
  if (error) return <ErrorState message={error} onRetry={() => {
    setLoading(true);
    setError(null);
    Promise.all([teacherApi.listSections(), teacherApi.listTimetable()])
      .then(([sectionData, timetableData]) => { setSections(sectionData); setSlots(timetableData); })
      .catch((reason: unknown) => setError(reason instanceof Error ? reason.message : "Could not load assigned classes."))
      .finally(() => setLoading(false));
  }} />;

  return (
    <div className="mx-auto max-w-7xl space-y-6 px-4 py-8 sm:px-6">
      <Breadcrumbs items={[{ label: "My classes" }]} />
      <div>
        <h1 className="text-2xl font-bold">My Classes</h1>
        <p className="text-sm text-muted-foreground">Sections assigned to your teacher account.</p>
      </div>
      <div className="flex flex-wrap gap-3">
        <FilterSelect filters={terms} value={term} onChange={setTerm} />
        <SearchInput value={query} onChange={setQuery} placeholder="Search classes" />
      </div>
      {filtered.length === 0 ? (
        <Empty>
          <EmptyHeader>
            <EmptyTitle>{sections.length ? "No matching classes" : "No assigned classes"}</EmptyTitle>
            <EmptyDescription>{sections.length ? "Try a different term or search term." : "No sections are currently assigned to your account."}</EmptyDescription>
          </EmptyHeader>
        </Empty>
      ) : (
        <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
          {filtered.map((section) => (
            <Card key={section.sectionId} className="h-full">
              <CardHeader>
                <CardDescription className="text-xs uppercase tracking-wide">{section.programCode || "Program"} · {section.termName || "Term unavailable"}</CardDescription>
                <CardTitle>{section.subjectCode || "Subject"} - Section {section.sectionCode}</CardTitle>
                <CardDescription>{section.subjectTitle || "Subject title unavailable"}</CardDescription>
              </CardHeader>
              <CardContent className="space-y-1 text-sm text-muted-foreground">
                <p>{scheduleLabel(section.sectionId, slots) || "No timetable slots assigned"}</p>
                <p className="inline-flex items-center gap-1.5"><Users className="size-4" />{section.enrolledCount ?? 0} enrolled students</p>
              </CardContent>
              <CardFooter className="mt-auto">
                <Link to={`/teacher/classes/${section.sectionId}`} className="w-full"><Button variant="outline" size="sm" className="w-full">Open class</Button></Link>
              </CardFooter>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}

export default MyClasses;
