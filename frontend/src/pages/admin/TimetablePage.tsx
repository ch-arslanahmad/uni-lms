import { useState, useMemo } from "react";
import FilterDropdown from "../../components/FilterDropdown";
import Tabs from "../../components/Tabs";
import { SearchInput } from "../../components/SearchInput";
import { SimpleTable, type Column } from "../../components/SimpleTable";
import { Button } from "../../components/ui/button";
import { Card, CardHeader, CardTitle, CardDescription } from "../../components/ui/card";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from "../../components/ui/dialog";
import { Input } from "../../components/ui/input";
import { Label } from "../../components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "../../components/ui/select";
import { Plus, Pencil, Trash2, Calendar as CalendarIcon } from "lucide-react";
import {
  useAdminStore,
  saveSlot,
  deleteSlot,
  saveDatesheetEntry,
  deleteDatesheetEntry,
  setDatesheetPublished,
  dayOfWeekFor,
} from "../../lib/adminStore";
import { DAYS_OF_WEEK, TIME_SLOTS, type ScheduleSlot } from "../../mock/timetable";
import {
  academicCalendarMilestones,
  examTypeLabel,
  type ExamDatesheetEntry,
} from "../../mock/calendar";
import { TimetableGrid } from "../../components/TimetableGrid";

export default function TimetablePage() {
  const store = useAdminStore();
  const { departments, programs } = store;
  const sectionClassLabel = (section: (typeof store.sections)[number]) => {
    const curriculum = store.programCurriculums.find((entry) => entry.programCode === section.programCode && entry.subjectCode === section.subjectCode);
    return `${section.programCode}-${curriculum?.semesterNumber ?? "?"}${section.code}`;
  };
  const dateSectionLabel = (id: number) => {
    const section = store.sections.find((item) => item.id === id);
    return section ? sectionClassLabel(section) : `Section ${id}`;
  };
  const sectionForClass = (code: string) => store.sections.find((item) => sectionClassLabel(item) === code) ?? store.sections[0];
  const initialExamSection = sectionForClass(`${programs[0]?.code ?? "BSCS"}-5A`);
  const datesheetCols: Column<ExamDatesheetEntry>[] = [
    { key: "examType", label: "Exam Type", render: (entry) => examTypeLabel(entry.examType) },
    { key: "examDate", label: "Date" }, { key: "dayOfWeek", label: "Day" },
    { key: "timeSlot", label: "Time Window" }, { key: "subjectCode", label: "Subject Code" },
    { key: "subjectTitle", label: "Subject Title" },
    { key: "sectionId", label: "Class Section", render: (entry) => dateSectionLabel(entry.sectionId) },
  ];

  const [activeTab, setActiveTab] = useState<"timetable" | "datesheet" | "milestones">("timetable");
  const [dept, setDept] = useState(departments[0]?.code ?? "CS");
  const filteredPrograms = useMemo(
    () => programs.filter((p) => p.departmentCode === dept),
    [dept, programs],
  );
  const [prog, setProg] = useState(filteredPrograms[0]?.code ?? "BSCS");
  const [semester, setSemester] = useState("5");
  const [section, setSection] = useState("A");

  const totalSemesters = programs.find((p) => p.code === prog)?.totalSemesters ?? 8;
  const semesterOptions = Array.from({ length: totalSemesters }, (_, i) => String(i + 1));
  const activeSemester = String(Math.min(Number(semester), totalSemesters));

  // Datesheet search & filter
  const [datesheetSearch, setDatesheetSearch] = useState("");
  const [examTypeFilter, setExamTypeFilter] = useState("ALL");

  // Slots come from the shared store, filtered to the selected class.
  const classCode = `${prog}-${activeSemester}${section}`;
  const slots = useMemo(
    () => store.scheduleSlots.filter((s) => s.sectionCode === classCode),
    [store.scheduleSlots, classCode],
  );

  // Subjects offered to this class: its curriculum semester, plus any
  // subject already scheduled (so existing slots stay editable).
  const subjectOptions = useMemo(() => {
    const curriculumCodes = new Set(
      store.programCurriculums
        .filter((c) => c.programCode === prog && c.semesterNumber === Number(activeSemester))
        .map((c) => c.subjectCode),
    );
    slots.forEach((s) => curriculumCodes.add(s.subjectCode));
    return store.subjects.filter((s) => curriculumCodes.has(s.code));
  }, [store.programCurriculums, store.subjects, prog, activeSemester, slots]);

  // Modal State
  const [dialogOpen, setDialogOpen] = useState(false);
  const [editingSlot, setEditingSlot] = useState<ScheduleSlot | null>(null);
  const [slotForm, setSlotForm] = useState<Omit<ScheduleSlot, "id" | "sectionCode">>({ dayOfWeek: "Monday", timeSlot: TIME_SLOTS[0], subjectCode: "", teacherName: "", room: "" });
  const [slotError, setSlotError] = useState("");
  const [slotPending, setSlotPending] = useState(false);

  // Datesheet editing state
  const [datesheetDialogOpen, setDatesheetDialogOpen] = useState(false);
  const [editingEntry, setEditingEntry] = useState<ExamDatesheetEntry | null>(null);
  const [entryForm, setEntryForm] = useState({
    examType: "midterm" as ExamDatesheetEntry["examType"],
    subjectCode: initialExamSection?.subjectCode ?? "",
    subjectTitle: store.subjects.find((subject) => subject.code === initialExamSection?.subjectCode)?.title ?? "",
    sectionId: initialExamSection?.id ?? 0,
    examDate: "",
    timeSlot: "",
  });
  const [entryErr, setEntryErr] = useState("");
  const [entryPending, setEntryPending] = useState(false);
  const [datesheetPending, setDatesheetPending] = useState(false);
  const [mutationError, setMutationError] = useState("");

  function openEntryDialog(entry?: ExamDatesheetEntry) {
    setEditingEntry(entry ?? null);
    setEntryForm(entry ? {
      examType: entry.examType,
      subjectCode: entry.subjectCode,
      subjectTitle: entry.subjectTitle,
      sectionId: entry.sectionId,
      examDate: entry.examDate,
      timeSlot: entry.timeSlot,
    } : (() => {
      const section = sectionForClass(classCode);
      return { examType: "midterm" as const, subjectCode: section?.subjectCode ?? "",
        subjectTitle: store.subjects.find((subject) => subject.code === section?.subjectCode)?.title ?? "",
        sectionId: section?.id ?? 0, examDate: "", timeSlot: "" };
    })());
    setEntryErr("");
    setDatesheetDialogOpen(true);
  }

  async function saveEntry() {
    if (entryPending) return;
    setEntryPending(true);
    setEntryErr("");
    try {
      const error = await saveDatesheetEntry(entryForm, editingEntry?.id);
      if (error) { setEntryErr(error); return; }
      setDatesheetDialogOpen(false);
    } finally {
      setEntryPending(false);
    }
  }

  async function removeDatesheetEntry(id: number) {
    setMutationError("");
    setDatesheetPending(true);
    try {
      const error = await deleteDatesheetEntry(id);
      if (error) setMutationError(error);
    } finally {
      setDatesheetPending(false);
    }
  }

  // The datesheet is published per semester; the flag lives on the term, not the store.
  const [datesheetSemesterId, setDatesheetSemesterId] = useState<number | null>(null);
  const datesheetTerm = useMemo(
    () =>
      store.academicTerms.find((term) => term.id === datesheetSemesterId) ??
      store.academicTerms.find((term) => term.isActive) ??
      store.academicTerms[0],
    [store.academicTerms, datesheetSemesterId],
  );
  const datesheetPublished = Boolean(datesheetTerm?.datesheetPublished);

  async function toggleDatesheetPublished() {
    setMutationError("");
    if (!datesheetTerm) {
      setMutationError("No semester is linked to a server record. Refresh the page and try again.");
      return;
    }
    setDatesheetPending(true);
    try {
      const error = await setDatesheetPublished(datesheetTerm.id, !datesheetPublished);
      if (error) setMutationError(error);
    } finally {
      setDatesheetPending(false);
    }
  }

  const entryActionsColumn: Column<ExamDatesheetEntry> = {
    key: "id",
    id: "actions",
    label: "Actions",
    render: (entry) => (
      <div className="flex gap-1">
        <Button size="icon" variant="ghost" title="Edit exam entry" onClick={() => openEntryDialog(entry)}>
          <Pencil size={14} />
        </Button>
        <Button size="icon" variant="ghost" title="Delete exam entry" disabled={datesheetPending} onClick={() => void removeDatesheetEntry(entry.id)}>
          <Trash2 size={14} />
        </Button>
      </div>
    ),
  };

  const filteredDatesheet = useMemo(() => {
    return store.examDatesheet
      .filter((entry) => examTypeFilter === "ALL" || entry.examType.toUpperCase() === examTypeFilter.toUpperCase())
      .filter(
        (entry) =>
          entry.subjectCode.toLowerCase().includes(datesheetSearch.toLowerCase()) ||
          entry.subjectTitle.toLowerCase().includes(datesheetSearch.toLowerCase()) ||
          dateSectionLabel(entry.sectionId).toLowerCase().includes(datesheetSearch.toLowerCase()),
      );
  }, [examTypeFilter, datesheetSearch, store.examDatesheet, dateSectionLabel]);

  const handleCellClick = (day: string, time: string) => {
    setEditingSlot(null);
    setSlotForm({ dayOfWeek: day as ScheduleSlot["dayOfWeek"], timeSlot: time as ScheduleSlot["timeSlot"], subjectCode: subjectOptions[0]?.code ?? "", teacherName: store.users.find((user) => user.role === "teacher")?.name ?? "", room: "" });
    setSlotError("");
    setDialogOpen(true);
  };

  const handleSlotClick = (slot: ScheduleSlot) => {
    setEditingSlot(slot);
    setSlotForm({ dayOfWeek: slot.dayOfWeek, timeSlot: slot.timeSlot, subjectCode: slot.subjectCode, teacherName: slot.teacherName, room: slot.room });
    setSlotError("");
    setDialogOpen(true);
  };

  const handleCreateNew = () => {
    setEditingSlot(null);
    setSlotForm({ dayOfWeek: DAYS_OF_WEEK[0], timeSlot: TIME_SLOTS[0], subjectCode: subjectOptions[0]?.code ?? "", teacherName: store.users.find((user) => user.role === "teacher")?.name ?? "", room: "" });
    setSlotError("");
    setDialogOpen(true);
  };

  async function saveSlotForm() {
    if (slotPending) return;
    setSlotPending(true);
    setSlotError("");
    try {
      const error = await saveSlot({ ...slotForm, sectionCode: classCode }, editingSlot?.id);
      if (error) setSlotError(error);
      else setDialogOpen(false);
    } finally {
      setSlotPending(false);
    }
  }

  async function deleteSlotForm() {
    if (!editingSlot || slotPending) return;
    setSlotPending(true);
    setSlotError("");
    try {
      const error = await deleteSlot(editingSlot.id);
      if (error) setSlotError(error);
      else setDialogOpen(false);
    } finally {
      setSlotPending(false);
    }
  }

  return (
    <div className="flex flex-col min-h-screen p-4 gap-4 max-w-6xl mx-auto w-full">
      {store.apiError && <div role="alert" className="rounded-md border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">{store.apiError}</div>}
      {/* Top Header */}
      <div className="flex flex-wrap items-center justify-between gap-4 border-b pb-3">
        <div>
          <h1 className="text-2xl font-bold">Schedule & Datesheet</h1>
          <p className="text-xs text-muted-foreground mt-0.5">
            Weekly class schedule matrix, midterm & final exam datesheets
          </p>
        </div>

        <div className="flex items-center gap-2">
          {activeTab === "datesheet" && (
            <>
              <div className="flex items-center gap-1.5 font-medium">
                <span className="text-muted-foreground text-xs">Semester:</span>
                <FilterDropdown
                  filters={store.academicTerms.map((term) => term.name)}
                  value={datesheetTerm?.name ?? ""}
                  onChange={(name) => {
                    const term = store.academicTerms.find((item) => item.name === name);
                    if (term) setDatesheetSemesterId(term.id);
                  }}
                />
              </div>
              <span className="text-xs text-muted-foreground">
                {datesheetTerm
                  ? datesheetPublished
                    ? "Published to teachers and students"
                    : "Draft — not visible yet"
                  : "No semester loaded"}
              </span>
              <Button
                size="sm"
                variant={datesheetPublished ? "outline" : "default"}
                disabled={datesheetPending || !datesheetTerm}
                onClick={() => void toggleDatesheetPublished()}
              >
                {datesheetPublished ? "Retract datesheet" : "Publish datesheet"}
              </Button>
            </>
          )}
          {activeTab === "timetable" && (
            <Button size="sm" onClick={handleCreateNew} className="gap-1.5">
              <Plus size={15} />
              Schedule Class Slot
            </Button>
          )}
        </div>
      </div>

      <Tabs
        activeTab={activeTab}
        onChange={(next) => {
          setActiveTab(next);
          setDatesheetSearch("");
        }}
        tabs={[
          {
            id: "timetable",
            label: "Weekly Class Timetable",
            content: (
              <div className="flex flex-col gap-4">
                {/* Class Selectors */}
                <div className="flex flex-wrap items-center justify-between gap-3 p-3 bg-muted/30 border rounded-lg text-sm">
                  <div className="flex flex-wrap items-center gap-3">
                    <div className="flex items-center gap-1.5 font-medium">
                      <span className="text-muted-foreground text-xs">Dept:</span>
                      <FilterDropdown
                        filters={departments.map((d) => d.code)}
                        value={dept}
                        onChange={(next) => {
                          setDept(next);
                          const nextP = programs.find((p) => p.departmentCode === next);
                          if (nextP) setProg(nextP.code);
                        }}
                      />
                    </div>

                    <div className="flex items-center gap-1.5 font-medium">
                      <span className="text-muted-foreground text-xs">Program:</span>
                      <FilterDropdown
                        filters={filteredPrograms.map((p) => p.code)}
                        value={prog}
                        onChange={setProg}
                      />
                    </div>

                    <div className="flex items-center gap-1.5 font-medium">
                      <span className="text-muted-foreground text-xs">Semester:</span>
                      <FilterDropdown
                        filters={semesterOptions}
                        value={activeSemester}
                        onChange={setSemester}
                      />
                    </div>

                    <div className="flex items-center gap-1.5 font-medium">
                      <span className="text-muted-foreground text-xs">Section:</span>
                      <FilterDropdown
                        filters={["A", "B", "C"]}
                        value={section}
                        onChange={setSection}
                      />
                    </div>
                  </div>

                  <div className="flex items-center gap-2">
                    <span className="text-xs font-semibold px-2 py-1 rounded bg-primary/10 text-primary border border-primary/20">
                      Active Class: {classCode}
                    </span>
                  </div>
                </div>

                {/* Weekly Schedule Grid */}
                <div className="flex flex-col gap-2">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-semibold text-muted-foreground uppercase tracking-wider">
                      Weekly Schedule Matrix
                    </span>
                    <span className="text-[11px] text-muted-foreground">
                      {slots.length === 0
                        ? `No classes scheduled for ${classCode} yet — click a cell to add one`
                        : "Click on any empty cell or slot card to manage schedules"}
                    </span>
                  </div>

                  <TimetableGrid
                    slots={slots}
                    subjects={store.subjects}
                    onCellClick={handleCellClick}
                    onSlotClick={handleSlotClick}
                  />
                </div>
              </div>
            ),
          },
          {
            id: "datesheet",
            label: "Exam Datesheet",
            content: (
              <div className="flex flex-col gap-4">
                <div className="flex flex-wrap items-center justify-between gap-4">
                  <div className="flex flex-wrap items-center gap-3">
                    <SearchInput value={datesheetSearch} onChange={setDatesheetSearch} />
                    <div className="flex items-center gap-1.5 text-sm font-medium">
                      <span className="text-muted-foreground text-xs">Filter Exam:</span>
                      <FilterDropdown
                        filters={["ALL", "MIDTERM", "FINAL"]}
                        value={examTypeFilter}
                        onChange={setExamTypeFilter}
                      />
                    </div>
                  </div>
                  <Button size="sm" className="gap-1.5" onClick={() => openEntryDialog()}>
                    <Plus size={15} /> Add exam entry
                  </Button>
                </div>

                <div className="flex items-center justify-between">
                  <span className="text-xs text-muted-foreground font-medium">
                    Showing {filteredDatesheet.length} scheduled exam papers
                  </span>
                  <span className="text-[11px] text-muted-foreground">
                    Edits stay in draft until you publish the datesheet.
                  </span>
                </div>

                <SimpleTable
                  columns={[...datesheetCols, entryActionsColumn]}
                  data={filteredDatesheet}
                  paginated={false}
                />
              </div>
            ),
          },
          {
            id: "milestones",
            label: "Semester Milestones",
            content: (
              <div className="flex flex-col gap-4 pt-1">
                <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                  {academicCalendarMilestones.map((m, idx) => (
                    <Card key={m.id} size="sm" className="bg-card shadow-xs">
                      <CardHeader className="p-4">
                        <div className="flex items-center justify-between">
                          <span className="text-[10px] font-bold uppercase tracking-wider text-primary">
                            Phase {idx + 1}
                          </span>
                          <span className="text-xs font-mono font-semibold text-muted-foreground flex items-center gap-1">
                            <CalendarIcon size={12} />
                            {m.startDate} → {m.endDate}
                          </span>
                        </div>
                        <CardTitle className="text-base font-bold mt-1 text-foreground">
                          {m.title}
                        </CardTitle>
                        <CardDescription className="text-xs mt-1 leading-relaxed">
                          {m.description}
                        </CardDescription>
                      </CardHeader>
                    </Card>
                  ))}
                </div>
              </div>
            ),
          },
        ]}
      />

      {mutationError && <div role="alert" className="rounded-md border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">{mutationError}</div>}

      <Dialog open={datesheetDialogOpen} onOpenChange={(open) => { if (!entryPending) setDatesheetDialogOpen(open); }}>
        <DialogContent className="max-w-lg" showCloseButton={!entryPending}>
          <DialogHeader>
            <DialogTitle>{editingEntry ? "Edit exam entry" : "Add exam entry"}</DialogTitle>
            <DialogDescription>
              Set the date and window for a midterm or final paper. Teachers and students see it after the datesheet is published.
            </DialogDescription>
          </DialogHeader>
          <div className="grid gap-3 sm:grid-cols-2">
            <div className="space-y-1">
              <Label>Exam type</Label>
              <Select
                value={entryForm.examType}
                onValueChange={(value) => setEntryForm((prev) => ({ ...prev, examType: value as ExamDatesheetEntry["examType"] }))}
              >
                <SelectTrigger><SelectValue /></SelectTrigger>
                <SelectContent>
                  <SelectItem value="midterm">Midterm</SelectItem>
                  <SelectItem value="final">Final</SelectItem>
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-1">
              <Label>Class section</Label>
              <Select
                value={String(entryForm.sectionId)}
                disabled={entryPending}
                onValueChange={(value) => {
                  const section = store.sections.find((item) => item.id === Number(value));
                  setEntryForm((prev) => ({ ...prev, sectionId: Number(value), subjectCode: section?.subjectCode ?? "",
                    subjectTitle: store.subjects.find((subject) => subject.code === section?.subjectCode)?.title ?? "" }));
                }}
              >
                <SelectTrigger><SelectValue placeholder="Select section" /></SelectTrigger>
                <SelectContent>
                  {store.sections.map((item) => (
                    <SelectItem key={item.id} value={String(item.id)}>
                      {sectionClassLabel(item)} · {item.subjectCode}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-1 sm:col-span-2">
              <Label>Subject (from section)</Label>
              <p className="rounded-md border bg-muted/30 px-3 py-2 text-sm">{entryForm.subjectCode} — {entryForm.subjectTitle}</p>
            </div>
            <div className="space-y-1">
              <Label>Exam date</Label>
              <Input
                type="date"
                disabled={entryPending}
                value={entryForm.examDate}
                onChange={(event) => setEntryForm((prev) => ({ ...prev, examDate: event.target.value }))}
              />
              {entryForm.examDate && dayOfWeekFor(entryForm.examDate) && (
                <p className="text-[11px] text-muted-foreground">{dayOfWeekFor(entryForm.examDate)}</p>
              )}
            </div>
            <div className="space-y-1">
              <Label>Time window</Label>
              <Input
                value={entryForm.timeSlot}
                disabled={entryPending}
                onChange={(event) => setEntryForm((prev) => ({ ...prev, timeSlot: event.target.value }))}
                placeholder="09:00 - 11:00"
              />
            </div>
          </div>
          {entryErr && <p className="text-xs text-red-600">{entryErr}</p>}
          <DialogFooter>
            <Button variant="outline" disabled={entryPending} onClick={() => setDatesheetDialogOpen(false)}>Cancel</Button>
            <Button disabled={entryPending} onClick={() => void saveEntry()}>{entryPending ? "Saving…" : editingEntry ? "Save entry" : "Add entry"}</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <Dialog open={dialogOpen} onOpenChange={(open) => { if (!slotPending) setDialogOpen(open); }}>
        <DialogContent showCloseButton={!slotPending}>
          <DialogHeader>
            <DialogTitle>{editingSlot ? "Edit Class Slot" : "Schedule Class Slot"}</DialogTitle>
            <DialogDescription>Assign a subject, teacher, time and room for {classCode}.</DialogDescription>
          </DialogHeader>
          <div className="grid gap-3">
            <Label>Day<select className="mt-1 h-9 w-full rounded-md border bg-background px-2" disabled={slotPending} value={slotForm.dayOfWeek} onChange={(event) => setSlotForm((prev) => ({ ...prev, dayOfWeek: event.target.value as ScheduleSlot["dayOfWeek"] }))}>{DAYS_OF_WEEK.map((day) => <option key={day}>{day}</option>)}</select></Label>
            <Label>Time slot<select className="mt-1 h-9 w-full rounded-md border bg-background px-2" disabled={slotPending} value={slotForm.timeSlot} onChange={(event) => setSlotForm((prev) => ({ ...prev, timeSlot: event.target.value as ScheduleSlot["timeSlot"] }))}>{TIME_SLOTS.map((time) => <option key={time}>{time}</option>)}</select></Label>
            <Label>Subject<select className="mt-1 h-9 w-full rounded-md border bg-background px-2" disabled={slotPending} value={slotForm.subjectCode} onChange={(event) => setSlotForm((prev) => ({ ...prev, subjectCode: event.target.value }))}>{subjectOptions.map((subject) => <option key={subject.code} value={subject.code}>{subject.code} — {subject.title}</option>)}</select></Label>
            <Label>Teacher<select className="mt-1 h-9 w-full rounded-md border bg-background px-2" disabled={slotPending} value={slotForm.teacherName} onChange={(event) => setSlotForm((prev) => ({ ...prev, teacherName: event.target.value }))}>{store.users.filter((user) => user.role === "teacher").map((teacher) => <option key={teacher.id} value={teacher.name}>{teacher.name} ({teacher.department})</option>)}</select></Label>
            <Label>Room<Input disabled={slotPending} value={slotForm.room} onChange={(event) => setSlotForm((prev) => ({ ...prev, room: event.target.value }))} placeholder="CS-Lab-1 / Room-204" /></Label>
            {slotError && <div role="alert" className="rounded-md border border-destructive/30 bg-destructive/10 p-2.5 text-xs text-destructive">{slotError}</div>}
          </div>
          <DialogFooter>
            {editingSlot && <Button variant="destructive" disabled={slotPending} className="mr-auto" onClick={() => void deleteSlotForm()}>{slotPending ? "Saving…" : "Remove"}</Button>}
            <Button variant="outline" disabled={slotPending} onClick={() => setDialogOpen(false)}>Cancel</Button>
            <Button disabled={slotPending || subjectOptions.length === 0} onClick={() => void saveSlotForm()}>{slotPending ? "Saving…" : editingSlot ? "Save Changes" : "Create Slot"}</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
