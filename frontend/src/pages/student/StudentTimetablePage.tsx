import { TimetableGrid } from "../../components/TimetableGrid";
import Breadcrumbs from "../../components/student/Breadcrumbs";
import { useApiQuery } from "../../api/client";
import { studentApi } from "../../api/student";
import type { SubjectRow } from "../../models";
import type { ScheduleSlot } from "../../mock/timetable";

export default function StudentTimetablePage() {
  const timetable = useApiQuery(async () => {
    const [rows, sections] = await Promise.all([studentApi.listTimetable(), studentApi.listSections()]);
    const sectionMap = new Map(sections.map((section) => [section.sectionId, section]));
    const subjects: SubjectRow[] = sections.map((section) => ({
      id: section.subjectId ?? section.sectionId,
      code: section.subjectCode ?? String(section.sectionId),
      title: section.subjectTitle ?? "Subject",
      departmentCode: "",
      creditHours: 0,
    }));
    const slots: ScheduleSlot[] = rows.map((row) => {
      const section = sectionMap.get(row.sectionId);
      return {
        id: row.slotId,
        sectionCode: section?.sectionCode ?? `Section ${row.sectionId}`,
        subjectCode: section?.subjectCode ?? String(section?.sectionId ?? "Subject"),
        teacherName: section?.teacherName ?? "Instructor",
        room: row.room ?? "",
        dayOfWeek: `${row.dayOfWeek.slice(0, 1).toUpperCase()}${row.dayOfWeek.slice(1)}` as ScheduleSlot["dayOfWeek"],
        timeSlot: `${String(row.startTime).slice(0, 5)} - ${String(row.endTime).slice(0, 5)}`,
      };
    });
    return { slots, subjects };
  });
  const slots = timetable.data?.slots ?? [];
  const subjects = timetable.data?.subjects ?? [];

  return (
    <div className="mx-auto max-w-6xl space-y-4 px-4 py-8 sm:px-6">
      <Breadcrumbs items={[{ label: "Weekly timetable" }]} />
      <div>
        <h1 className="text-2xl font-bold">My weekly timetable</h1>
        <p className="text-sm text-muted-foreground">Published class schedule from the live timetable.</p>
      </div>
      {timetable.loading ? <p className="rounded-lg border p-8 text-center text-sm text-muted-foreground">Loading timetable…</p> : timetable.error ? <p className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">{timetable.error} <button className="ml-2 underline" onClick={timetable.retry}>Try again</button></p> : <TimetableGrid slots={slots} subjects={subjects} onCellClick={() => {}} onSlotClick={() => {}} readOnly />}
    </div>
  );
}
