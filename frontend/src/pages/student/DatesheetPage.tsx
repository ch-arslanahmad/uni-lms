import { Link } from "react-router-dom";
import Breadcrumbs from "../../components/student/Breadcrumbs";
import { SimpleTable, type Column } from "../../components/SimpleTable";
import { Card, CardContent, CardHeader, CardTitle } from "../../components/ui/card";
import { useApiQuery } from "../../api/client";
import { studentApi } from "../../api/student";

interface DatesheetRow {
  examDatesheetId: number;
  examType: string;
  subjectCode: string;
  subjectTitle: string;
  examDate: string;
  dayOfWeek: string;
  startTime: string;
  endTime: string;
  room: string;
  classCode: string;
}

const columns: Column<DatesheetRow>[] = [
  { key: "examType", label: "Exam", render: (entry) => entry.examType === "midterm" ? "Midterm" : "Final" },
  { key: "subjectCode", label: "Subject" },
  { key: "subjectTitle", label: "Title" },
  { key: "examDate", label: "Date" },
  { key: "dayOfWeek", label: "Day" },
  { key: "startTime", label: "Time", render: (entry) => `${entry.startTime} - ${entry.endTime}` },
  { key: "room", label: "Room" },
  { key: "classCode", label: "Class" },
];

export default function DatesheetPage({ standalone = false }: { standalone?: boolean }) {
  const datesheet = useApiQuery(async () => {
    const [rows, sections] = await Promise.all([studentApi.listDatesheet(), studentApi.listSections()]);
    const sectionMap = new Map(sections.map((section) => [section.sectionId, section]));
    return rows.map((row): DatesheetRow => ({
      ...row,
      subjectCode: row.subjectCode || sectionMap.get(row.sectionId)?.subjectCode || "—",
      subjectTitle: row.subjectTitle || sectionMap.get(row.sectionId)?.subjectTitle || "Subject",
      classCode: row.classCode || sectionMap.get(row.sectionId)?.sectionCode || String(row.sectionId),
    }));
  });
  const entries = datesheet.data ?? [];

  return (
    <div className="mx-auto max-w-6xl space-y-4 px-4 py-8 sm:px-6">
      {!standalone && <Breadcrumbs items={[{ label: "Exam datesheet" }]} />}
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Midterm & final datesheet</h1>
          <p className="text-sm text-muted-foreground">
            Published by the administrator. Teachers use the same dates as preparation deadlines.
          </p>
        </div>
        {standalone && (
          <Link to="/student/datesheet" className="text-sm text-blue-600 hover:underline">
            Open student area
          </Link>
        )}
      </div>

      {datesheet.loading ? (
        <Card><CardContent className="py-12 text-center text-sm text-muted-foreground">Loading datesheet…</CardContent></Card>
      ) : datesheet.error ? (
        <Card><CardHeader><CardTitle>Could not load datesheet</CardTitle></CardHeader><CardContent className="space-y-3 text-sm text-muted-foreground"><p>{datesheet.error}</p><button className="text-blue-600 hover:underline" onClick={datesheet.retry}>Try again</button></CardContent></Card>
      ) : entries.length === 0 ? (
        <Card>
          <CardHeader><CardTitle>No published datesheet</CardTitle></CardHeader>
          <CardContent className="text-sm text-muted-foreground">
            Check back once the administrator releases the midterm and final schedule.
          </CardContent>
        </Card>
      ) : (
        <Card>
          <CardHeader><CardTitle>Scheduled papers</CardTitle></CardHeader>
          <CardContent className="space-y-3">
            <SimpleTable columns={columns} data={entries} paginated={false} />
          </CardContent>
        </Card>
      )}
    </div>
  );
}
