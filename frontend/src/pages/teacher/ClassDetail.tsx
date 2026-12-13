import { AlertCircle, CalendarDays, ExternalLink, FileText, HelpCircle, Pencil, Plus, Trash2, Users } from "lucide-react";
import { useMemo, useRef, useState } from "react";
import { Link, useOutletContext, useParams, useSearchParams } from "react-router-dom";
import Breadcrumbs from "../../components/student/Breadcrumbs";
import { Badge } from "../../components/ui/badge";
import { Button } from "../../components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "../../components/ui/card";
import { Checkbox } from "../../components/ui/checkbox";
import { Input } from "../../components/ui/input";
import { Label } from "../../components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "../../components/ui/select";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "../../components/ui/table";
import { Textarea } from "../../components/ui/textarea";
import { Tooltip, TooltipContent, TooltipTrigger } from "../../components/ui/tooltip";
import { SimpleTable } from "../../components/SimpleTable";
import { SubmissionFileUpload } from "../../components/student/SubmissionFileUpload";
import type { TeacherContext } from "../../components/teacher/TeacherLayout";
import { useAdminStore } from "../../lib/adminStore";
import { examTypeLabel } from "../../mock/calendar";
import {
  calculateCourseResults,
  getSectionStudents,
  getTeacherSection,
  requiresViva,
  type AssessmentKind,
  type AssessmentMode,
  type AssessmentQuestion,
  type AssessmentItemType,
  type RequirementType,
  type SubmissionFile,
  type SubmissionMode,
  type TeacherAssessment,
} from "../../api";
import { teacherApi } from "../../api/teacher";

const CATEGORY_OPTIONS = ["Assignments", "Quizzes", "Project", "Midterm", "Final", "Lab"] as const;
const KIND_OPTIONS: { value: AssessmentKind; label: string }[] = [
  { value: "quiz", label: "Quiz" },
  { value: "midterm", label: "Midterm" },
  { value: "final", label: "Final" },
  { value: "project", label: "Project" },
];

function kindForCategory(category: string): AssessmentKind | undefined {
  if (category === "Quizzes") return "quiz";
  if (category === "Midterm") return "midterm";
  if (category === "Final") return "final";
  if (category === "Project") return "project";
  return undefined;
}

function categoryForKind(kind: AssessmentKind): string {
  if (kind === "quiz") return "Quizzes";
  if (kind === "project") return "Project";
  return kind === "midterm" ? "Midterm" : "Final";
}

function assessmentLabel(assessment: TeacherAssessment): string {
  if (assessment.itemType === "assignment") return "Assignment";
  return assessment.kind ?? "Assessment";
}

function defaultModeForKind(kind: AssessmentKind, current?: AssessmentMode): AssessmentMode {
  if (kind === "midterm" || kind === "final") return "paper";
  if (kind === "project") return "online_attachment";
  return current === "online_attachment" ? current : "online_mcq";
}

function submissionModeFor(mode: AssessmentMode | undefined, fallback: SubmissionMode): SubmissionMode {
  return mode === "paper" ? "physical" : fallback;
}
const WEEK_RANGES = [
  "25 August - 31 August", "1 September - 7 September", "8 September - 14 September", "15 September - 21 September",
  "22 September - 28 September", "29 September - 5 October", "6 October - 12 October", "13 October - 19 October",
  "20 October - 26 October", "27 October - 2 November", "3 November - 9 November", "10 November - 16 November", "17 November - 23 November",
];
const WEEK_STARTS = ["2026-08-25","2026-09-01","2026-09-08","2026-09-15","2026-09-22","2026-09-29","2026-10-06","2026-10-13","2026-10-20","2026-10-27","2026-11-03","2026-11-10","2026-11-17"];
const WEEK_ENDS   = ["2026-08-31","2026-09-07","2026-09-14","2026-09-21","2026-09-28","2026-10-05","2026-10-12","2026-10-19","2026-10-26","2026-11-02","2026-11-09","2026-11-16","2026-11-23"];
function weekIndexFor(date: string) { const d = date.slice(0, 10); const i = WEEK_STARTS.findIndex((s, idx) => d >= s && d <= WEEK_ENDS[idx]); return i === -1 ? WEEK_RANGES.length - 1 : i; }

function err(v: string, msg: string) { return v.trim() ? "" : msg; }
function toLocalInput(value?: string) {
  if (!value) return "";
  const normalized = value.replace(" ", "T");
  return normalized.length === 10 ? `${normalized}T09:00` : normalized.slice(0, 16);
}
function IconBtn({ title, onClick, children, danger }: { title: string; onClick: () => void; children: React.ReactNode; danger?: boolean }) {
  return (
    <Tooltip>
      <TooltipTrigger
        render={
          <Button
            variant="ghost"
            size="icon"
            className={danger ? "text-red-600 hover:text-red-700" : "text-muted-foreground hover:text-foreground"}
            aria-label={title}
            onClick={onClick}
          >
            {children}
          </Button>
        }
      />
      <TooltipContent>{title}</TooltipContent>
    </Tooltip>
  );
}

type AssessmentDraft = {
  itemType: AssessmentItemType;
  kind: AssessmentKind;
  mode: AssessmentMode;
  category: string;
  maxMarks: string;
  openAt: string;
  dueAt: string;
  closeAt: string;
  instructions: string;
  submissionMode: SubmissionMode;
  requirements: { type: RequirementType; isRequired: boolean }[];
  documentName: string;
  physicalRoom: string;
};

function draftForKind(current: AssessmentDraft, kind: AssessmentKind): AssessmentDraft {
  const mode = defaultModeForKind(kind, current.mode);
  return {
    ...current,
    itemType: "assessment",
    kind,
    mode,
    category: categoryForKind(kind),
    submissionMode: submissionModeFor(mode, current.submissionMode),
    physicalRoom: mode === "paper" ? current.physicalRoom : "",
    requirements: kind === "project"
      ? [
          { type: "attachment", isRequired: true },
          { type: "written_work", isRequired: true },
        ]
      : current.requirements,
  };
}

function draftForItemType(current: AssessmentDraft, itemType: AssessmentItemType): AssessmentDraft {
  if (itemType === "assessment") return draftForKind(current, current.kind);
  return {
    ...current,
    itemType: "assignment",
    category: "Assignments",
    mode: "online_mcq",
    submissionMode: "upload",
    physicalRoom: "",
  };
}

function draftFromAssessment(assessment: TeacherAssessment): AssessmentDraft {
  const legacy = assessment as TeacherAssessment & { hasMcq?: boolean; submissionModes?: SubmissionMode[] };
  const rawItemType = String(assessment.itemType ?? "");
  const itemType: AssessmentItemType = rawItemType === "assignment" || rawItemType === "assessment"
    ? rawItemType
    : (String(assessment.kind ?? "") === "assignment" || assessment.category === "Assignments" || assessment.category === "Lab")
      ? "assignment"
      : "assessment";
  const rawKind = String(assessment.kind ?? "");
  const kind: AssessmentKind = rawKind === "quiz" || rawKind === "midterm" || rawKind === "final" || rawKind === "project"
    ? rawKind
    : kindForCategory(assessment.category) ?? "quiz";
  const rawMode = String(assessment.mode ?? "");
  const mode: AssessmentMode = rawMode === "online_mcq" || rawMode === "online_attachment" || rawMode === "paper"
    ? rawMode
    : (legacy.submissionModes as string[] | undefined)?.includes("online") || legacy.hasMcq
      ? "online_mcq"
      : defaultModeForKind(kind);
  const rawSubmissionMode = String(assessment.submissionMode ?? "");
  const submissionMode: SubmissionMode = rawSubmissionMode === "upload" || rawSubmissionMode === "physical"
    ? rawSubmissionMode
    : legacy.submissionModes?.includes("physical") ? "physical" : "upload";

  return {
    itemType,
    kind,
    mode,
    category: assessment.category,
    maxMarks: String(assessment.maxMarks),
    openAt: toLocalInput(assessment.openAt),
    dueAt: toLocalInput(assessment.dueAt),
    closeAt: toLocalInput(assessment.closeAt),
    instructions: assessment.instructions,
    submissionMode: itemType === "assessment" ? submissionModeFor(mode, submissionMode) : submissionMode,
    requirements: assessment.requirements?.length
      ? assessment.requirements
      : [{ type: "attachment" as RequirementType, isRequired: true }],
    documentName: assessment.documentName ?? "",
    physicalRoom: assessment.physicalRoom ?? "",
  };
}

function ClassDetail() {
  const { sectionId } = useParams();
  const [params] = useSearchParams();
  const section = getTeacherSection(sectionId);
  const ctx = useOutletContext<TeacherContext>();
  const admin = useAdminStore();
  const view = params.get("view") ?? "course";

  const sid = section?.id;
  const assessments = useMemo(() => ctx.assessments.filter((a) => a.sectionId === sid), [ctx.assessments, sid]);
  const materials = useMemo(() => ctx.materials.filter((m) => m.sectionId === sid), [ctx.materials, sid]);
  const announcements = useMemo(() => ctx.announcements.filter((a) => a.sectionId === sid), [ctx.announcements, sid]);
  const events = useMemo(() => ctx.events.filter((e) => e.sectionId === sid).sort((a, b) => a.startAt.localeCompare(b.startAt)), [ctx.events, sid]);

  const categories = useMemo(() => ctx.categories.filter((c) => c.sectionId === sid), [ctx.categories, sid]);
  const resultState = ctx.resultStates.find((r) => r.sectionId === sid);
  const roster = sid ? getSectionStudents(sid) : [];
  const results = useMemo(() => sid ? calculateCourseResults({
    sectionId: sid,
    categories,
    assessments,
    submissions: ctx.submissions,
    questions: ctx.assessmentQuestions,
    attempts: ctx.assessmentAttempts,
    answers: ctx.assessmentAnswers,
  }) : [], [sid, categories, assessments, ctx.submissions, ctx.assessmentQuestions, ctx.assessmentAttempts, ctx.assessmentAnswers]);

  const [annTitle, setAnnTitle] = useState(""); const [annBody, setAnnBody] = useState(""); const [annErr, setAnnErr] = useState("");
  const [editAnnId, setEditAnnId] = useState<string | null>(null);
  const [matName, setMatName] = useState(""); const [matUrl, setMatUrl] = useState(""); const [matErr, setMatErr] = useState("");
  const [matFile, setMatFile] = useState<SubmissionFile | null>(null);
  const [actFile, setActFile] = useState<SubmissionFile | null>(null);
  const emptyAct = (): AssessmentDraft => ({
    itemType: "assignment", kind: "quiz", mode: "online_mcq",
    category: "Assignments", maxMarks: "100", openAt: "", dueAt: "", closeAt: "",
    instructions: "",
    submissionMode: "upload",
    requirements: [{ type: "attachment" as RequirementType, isRequired: true }],
    documentName: "", physicalRoom: "",
  });
  const [act, setAct] = useState(emptyAct);
  const paperOnly = act.itemType === "assessment" && act.mode === "paper";
  const vivaRequired = requiresViva({
    itemType: act.itemType,
    kind: act.itemType === "assessment" ? act.kind : undefined,
    submissionMode: act.submissionMode,
  });
  const [actErr, setActErr] = useState(""); const [showAddForm, setShowAddForm] = useState(false);
  const [editActId, setEditActId] = useState<string | null>(null);
  const [addType, setAddType] = useState<"assessment" | "class">("assessment");
  const addFormRef = useRef<HTMLDivElement>(null);
  function openAddForm(type: "assessment" | "class") { setAddType(type); setShowAddForm(true); setEditEvtId(null); setEvtErr(""); setActErr(""); if (type === "class") setEvt({ title: "", startAt: "", endAt: "", room: "" }); requestAnimationFrame(() => addFormRef.current?.scrollIntoView({ behavior: "smooth", block: "start" })); }
  function openEditAssessment(assessment: TeacherAssessment) {
    setAddType("assessment"); setEditEvtId(null); setEditActId(assessment.id); setShowAddForm(true);
    setActErr(""); setAct(draftFromAssessment(assessment)); setActFile(null);
    requestAnimationFrame(() => addFormRef.current?.scrollIntoView({ behavior: "smooth", block: "start" }));
  }
  function closeAssessmentForm() {
    setShowAddForm(false); setEditActId(null); setAct(emptyAct()); setActFile(null); setActErr("");
  }
  const [catName, setCatName] = useState("Assignments"); const [catWeight, setCatWeight] = useState(""); const [catCount, setCatCount] = useState("1"); const [catErr, setCatErr] = useState("");
  const [editCatId, setEditCatId] = useState<string | null>(null);
  // One-off makeup/extra class sessions. Recurring schedule is admin-owned (FR19); exam dates come from assessments.
  const [evt, setEvt] = useState({ title: "", startAt: "", endAt: "", room: "" });
  const [evtErr, setEvtErr] = useState(""); const [editEvtId, setEditEvtId] = useState<string | null>(null);
  const [publishErr, setPublishErr] = useState("");
  const [apiError, setApiError] = useState("");
  const [saving, setSaving] = useState(false);

  function numericId(value: string): number | null {
    const parsed = Number(value);
    return Number.isSafeInteger(parsed) && parsed > 0 ? parsed : null;
  }

  function weightCategoryName(name: string): "assignments" | "lab" | "quiz" | "project" | "midterm" | "final" | null {
    const normalized = name.trim().toLowerCase();
    const aliases: Record<string, "assignments" | "lab" | "quiz" | "project" | "midterm" | "final"> = {
      assignment: "assignments", assignments: "assignments", lab: "lab", quiz: "quiz", quizzes: "quiz",
      project: "project", midterm: "midterm", final: "final",
    };
    return aliases[normalized] ?? null;
  }

  function gradingWeightId(categoryName: string): number | null {
    const key = weightCategoryName(categoryName);
    const category = key && categories.find((item) => weightCategoryName(item.name) === key);
    return category ? numericId(category.id) : null;
  }

  function showApiFailure(error: unknown, fallback: string) {
    setApiError(error instanceof Error ? error.message : fallback);
  }

  function suggestTitle(category: string) {
    const sameCat = assessments.filter((a) => a.category === category);
    const n = sameCat.length + 1;
    if (category === "Midterm") return "Midterm";
    if (category === "Final") return "Final";
    if (category === "Project") return (categories.find((c) => c.name === "Project")?.count === 1 ? "Final Project" : `Project ${n}`);
    return `${category} ${n}`;
  }


  const [qActId, setQActId] = useState<string>("");
  const [aq, setAq] = useState({ type: "mcq" as AssessmentQuestion["type"], text: "", options: "A,B,C,D", correctOption: "0", marks: "5" });
  const [aqErr, setAqErr] = useState("");


  if (!section || !sid) return <div className="mx-auto max-w-5xl px-4 py-8">Class not found.</div>;

  const base = `/teacher/classes/${sectionId}`;

  async function saveAnnouncement() {
    const e = err(annTitle, "Title is required.") || err(annBody, "Body is required."); if (e) { setAnnErr(e); return; }
    setSaving(true); setApiError("");
    try {
      const saved = editAnnId
        ? await teacherApi.updateAnnouncement(numericId(editAnnId)!, { title: annTitle.trim(), body: annBody.trim() })
        : await teacherApi.createAnnouncement(Number(sid), { title: annTitle.trim(), body: annBody.trim() });
      const mapped = { id: String(saved.announcementId), sectionId: saved.sectionId, title: saved.title, body: saved.body, date: saved.createdAt };
      ctx.setAnnouncements((prev) => [mapped, ...prev.filter((item) => item.id !== mapped.id)]);
      setAnnTitle(""); setAnnBody(""); setAnnErr(""); setEditAnnId(null);
    } catch (error) {
      setAnnErr(error instanceof Error ? error.message : "Announcement could not be saved.");
    } finally {
      setSaving(false);
    }
  }
  async function removeAnnouncement(announcementId: string) {
    const id = numericId(announcementId); if (!id) return;
    setApiError("");
    try { await teacherApi.deleteAnnouncement(id); ctx.setAnnouncements((prev) => prev.filter((item) => item.id !== announcementId)); }
    catch (error) { showApiFailure(error, "Announcement could not be deleted."); }
  }
  async function addMaterial() {
    const e = err(matName, "Material name is required."); if (e) { setMatErr(e); return; }
    if (!matUrl && !matFile) { setMatErr("Choose a file or provide a link."); return; }
    if (!matUrl.trim()) { setMatErr("File material upload is not available yet: the backend has no material-file attachment operation. Choose a link instead."); return; }
    setSaving(true); setApiError("");
    try {
      const saved = await teacherApi.createMaterial(Number(sid), { name: matName.trim(), materialType: "link", externalUrl: matUrl.trim() });
      ctx.setMaterials((prev) => [{ id: String(saved.materialId), sectionId: saved.sectionId, name: saved.name, type: saved.materialType, url: saved.externalUrl ?? undefined, uploadedAt: saved.createdAt }, ...prev]);
      setMatName(""); setMatUrl(""); setMatErr(""); setMatFile(null);
    } catch (error) { setMatErr(error instanceof Error ? error.message : "Material could not be saved."); }
    finally { setSaving(false); }
  }
  async function removeMaterial(materialId: string) {
    const id = numericId(materialId); if (!id) return;
    setApiError("");
    try { await teacherApi.deleteMaterial(id); ctx.setMaterials((prev) => prev.filter((item) => item.id !== materialId)); }
    catch (error) { showApiFailure(error, "Material could not be deleted."); }
  }
  async function saveEvent() {
    const e = err(evt.title, "Title is required.") || err(evt.startAt, "Start is required.") || err(evt.endAt, "End is required.");
    if (e) { setEvtErr(e); return; }
    if (evt.endAt < evt.startAt) { setEvtErr("End must be after or equal to start."); return; }
    const day = evt.startAt.slice(0, 10);
    const examConflict = assessments.find((a) => a.sectionId === section!.id && (a.kind === "midterm" || a.kind === "final") && (a.dueAt || a.openAt).slice(0, 10) === day);
    if (examConflict) { setEvtErr(`Cannot schedule a class session on exam day (${examConflict.title}, ${examConflict.dueAt || examConflict.openAt}).`); return; }
    const norm = (v: string) => v.replace("T", " ");
    const payload = { title: evt.title.trim(), startAt: norm(evt.startAt), endAt: norm(evt.endAt), room: evt.room.trim() || undefined };
    setSaving(true); setApiError("");
    try {
      const saved = editEvtId
        ? await teacherApi.updateEvent(numericId(editEvtId)!, payload)
        : await teacherApi.createEvent(Number(sid), payload);
      const mapped = { id: String(saved.eventId), sectionId: saved.sectionId, title: saved.title, startAt: saved.startAt, endAt: saved.endAt, room: saved.room ?? undefined };
      ctx.setEvents((prev) => [mapped, ...prev.filter((item) => item.id !== mapped.id)]);
      setEvt({ title: "", startAt: "", endAt: "", room: "" }); setEditEvtId(null); setEvtErr(""); setShowAddForm(false);
    } catch (error) { setEvtErr(error instanceof Error ? error.message : "Class session could not be saved."); }
    finally { setSaving(false); }
  }
  async function removeEvent(eventId: string) {
    const id = numericId(eventId); if (!id) return;
    setApiError("");
    try { await teacherApi.deleteEvent(id); ctx.setEvents((prev) => prev.filter((item) => item.id !== eventId)); }
    catch (error) { showApiFailure(error, "Event could not be deleted."); }
  }
  function payloadForAssessment(category: string, kind: AssessmentKind | undefined, mode: AssessmentMode | undefined, submissionMode: SubmissionMode, title: string) {
    const weightName = kind ?? (category === "Lab" ? "lab" : "assignments");
    const weightId = gradingWeightId(weightName);
    if (!weightId) throw new Error(`No configured grading weight was found for ${weightName}. Set the section's six grading weights first.`);
    return {
      gradingWeightId: weightId,
      title,
      instructions: act.instructions.trim(),
      maxMarks: Number(act.maxMarks),
      opensAt: act.openAt.replace("T", " "),
      deadline: act.dueAt.replace("T", " "),
      ...(act.itemType === "assessment" ? { kind, mode: mode === "online_mcq" ? "mcq" : mode === "paper" ? "paper" : "upload", physicalRoom: submissionMode === "physical" ? act.physicalRoom.trim() : undefined } : {}),
    };
  }
  async function saveAssessment() {
    const itemType = act.itemType;
    const kind = itemType === "assessment" ? act.kind : undefined;
    const mode = itemType === "assessment" ? act.mode : undefined;
    const submissionMode = mode === "paper" ? "physical" : act.submissionMode;
    const category = itemType === "assessment" && kind ? categoryForKind(kind) : act.category;
    const e = err(act.openAt, "Open date/time is required.") || err(act.dueAt, "Due date/time is required.")
      || err(act.instructions, "Instructions are required.")
      || ((!Number(act.maxMarks) || Number(act.maxMarks) <= 0) ? "Max marks must be > 0." : "")
      || (submissionMode === "physical" ? err(act.physicalRoom, "Room/location is required for physical items.") : "")
      || (act.dueAt && act.openAt && act.dueAt < act.openAt ? "Due time must be after the open time." : "");
    if (e) { setActErr(e); return; }

    const title = editActId ? assessments.find((item) => item.id === editActId)?.title ?? suggestTitle(category) : suggestTitle(category);
    setSaving(true); setActErr(""); setApiError("");
    try {
      if (itemType === "assignment") {
        if (editActId) throw new Error("Assignment editing is not available: the existing API wrapper exposes create only.");
        const payload = payloadForAssessment(category, undefined, undefined, submissionMode, title);
        const saved = await teacherApi.createAssignment(Number(sid), payload);
        ctx.setAssessments((prev) => [{ id: String(saved.assignmentId), sectionId: saved.sectionId, itemType: "assignment", title: saved.title, instructions: saved.instructions ?? "", category, maxMarks: saved.maxMarks, openAt: saved.opensAt, dueAt: saved.deadline, submissionMode: "upload", requirements: [], published: true }, ...prev]);
      } else {
        const payload = payloadForAssessment(category, kind, mode, submissionMode, title);
        const saved = editActId
          ? await teacherApi.updateAssessment(numericId(editActId)!, payload)
          : await teacherApi.createAssessment(Number(sid), payload);
        const mapped: TeacherAssessment = { id: String(saved.assessmentId), sectionId: saved.sectionId, itemType: "assessment", kind: saved.kind, mode: saved.mode === "mcq" ? "online_mcq" : saved.mode === "paper" ? "paper" : "online_attachment", title: saved.title, instructions: saved.instructions ?? "", category, maxMarks: saved.maxMarks, openAt: saved.opensAt, dueAt: saved.deadline, submissionMode: saved.mode === "paper" ? "physical" : "upload", requirements: [], physicalRoom: saved.physicalRoom ?? undefined, published: Boolean(saved.publishedAt) };
        ctx.setAssessments((prev) => [mapped, ...prev.filter((item) => item.id !== mapped.id)]);
        setQActId(mapped.id);
      }
      closeAssessmentForm();
    } catch (error) { setActErr(error instanceof Error ? error.message : "Assessment could not be saved."); }
    finally { setSaving(false); }
  }
  async function removeAssessment(assessment: TeacherAssessment) {
    const id = numericId(assessment.id); if (!id) return;
    setApiError("");
    try {
      if (assessment.itemType === "assignment") throw new Error("Assignment deletion is not available: the existing API wrapper exposes no delete operation.");
      await teacherApi.deleteAssessment(id);
      ctx.setAssessments((prev) => prev.filter((item) => item.id !== assessment.id));
    } catch (error) { showApiFailure(error, "Assessment could not be deleted."); }
  }
  async function saveCategory() {
    if (resultState?.frozenWeights) { setCatErr("Weights are frozen after publishing results."); return; }
    const w = Number(catWeight);
    const count = (catName === "Midterm" || catName === "Final") ? 1 : Number(catCount);
    if (!catName.trim() || !w || w <= 0 || w > 100) { setCatErr("Pick a category and weight 1-100."); return; }
    if (!Number.isInteger(count) || count < 1) { setCatErr("Count must be at least 1."); return; }
    const key = weightCategoryName(catName);
    if (!key) { setCatErr("Choose one of the six backend grading categories."); return; }
    const weights: Record<string, number> = { assignments: 0, lab: 0, quiz: 0, project: 0, midterm: 0, final: 0 };
    categories.forEach((category) => { const categoryKey = weightCategoryName(category.name); if (categoryKey) weights[categoryKey] = category.weight; });
    weights[key] = w;
    if (Object.values(weights).reduce((sum, value) => sum + value, 0) !== 100) { setCatErr("All six backend category weights must total 100% before saving."); return; }
    setSaving(true); setCatErr(""); setApiError("");
    try {
      const saved = await teacherApi.replaceGradingWeights(Number(sid), weights as { assignments: number; lab: number; quiz: number; project: number; midterm: number; final: number });
      ctx.setCategories(saved.map((item) => ({ id: String(item.gradingWeightId), sectionId: item.sectionId, name: item.categoryName, weight: item.weightPercent, count: categories.find((old) => weightCategoryName(old.name) === weightCategoryName(item.categoryName))?.count ?? 0 })));
      setEditCatId(null); setCatName("Assignments"); setCatWeight(""); setCatCount("1");
    } catch (error) { setCatErr(error instanceof Error ? error.message : "Grading weights could not be saved."); }
    finally { setSaving(false); }
  }
  async function publishResults() {
    setPublishErr(""); setApiError(""); setSaving(true);
    try {
      await teacherApi.publishResults(Number(sid));
      ctx.setResultStates((prev) => prev.map((item) => item.sectionId === sid ? { ...item, published: true, frozenWeights: true } : item));
    } catch (error) { setPublishErr(error instanceof Error ? error.message : "Results could not be published."); }
    finally { setSaving(false); }
  }
  function addAssessmentQuestion() {
    setAqErr("Assessment question creation is not wired: the existing teacher API wrapper has no create-question or create-option method.");
  }

  const totalWeight = categories.reduce((s, c) => s + c.weight, 0);
  const tabs = [
    { label: "Subject", value: "course", to: base },
    { label: "Participants", value: "participants", to: `${base}?view=participants` },
    { label: "Grades", value: "grades", to: `${base}?view=grades` },
  ];

  return (
    <div className="mx-auto max-w-7xl space-y-6 px-4 py-8 sm:px-6">
      <Breadcrumbs items={[{ label: "My classes", to: "/teacher/classes" }, { label: `${section.section.subjectCode} - ${section.section.code}` }]} />
      <div>
        <h1 className="text-2xl font-bold">{section.section.subjectCode} - {section.subjectTitle}</h1>
        <p className="text-sm text-muted-foreground">{section.section.programCode}-{section.section.code} - {section.term}</p>
      </div>

      <nav className="flex flex-wrap gap-1 border-b">
        {tabs.map((tab) => (
          <Link key={tab.value} to={tab.to}>
            <Button variant={view === tab.value ? "default" : "ghost"} size="sm">{tab.label}</Button>
          </Link>
        ))}
      </nav>

      {apiError && <p role="alert" className="rounded border border-red-300 bg-red-50 p-3 text-sm text-red-700">{apiError}</p>}

      {view === "participants" ? (
        <Card>
          <CardHeader><CardTitle>Participants</CardTitle></CardHeader>
          <CardContent className="space-y-3">
            <p className="text-sm text-muted-foreground">Roster is read-only. Enrolment is managed by admin.</p>
            <SimpleTable
              columns={[
                { key: "name", label: "Name", render: (s) => <span className="inline-flex items-center gap-2"><Users className="size-4 text-muted-foreground" />{s.name}</span> },
                { key: "email", label: "Email" },
                { key: "department", label: "Department" },
              ]}
              data={roster}
              searchable
              searchKeys={["name", "email"]}
            />
          </CardContent>
        </Card>
      ) : view === "grades" ? (
        <div className="space-y-6">
          <div className="grid gap-4 sm:grid-cols-3">
            <Card><CardHeader><CardTitle className="text-sm">Weight total</CardTitle></CardHeader><CardContent><p className={`text-2xl font-bold ${totalWeight === 100 ? "text-emerald-600" : "text-amber-600"}`}>{totalWeight}%</p><p className="text-xs text-muted-foreground">Must total 100% before publish.</p></CardContent></Card>
            <Card><CardHeader><CardTitle className="text-sm">Weights</CardTitle></CardHeader><CardContent className="text-sm">{resultState?.frozenWeights ? "Frozen after publish" : "Editable"}</CardContent></Card>
            <Card><CardHeader><CardTitle className="text-sm">Results</CardTitle></CardHeader><CardContent className="space-y-2"><p className="text-sm">{resultState?.published ? "Published" : "Not published"}</p><Button size="sm" onClick={publishResults} disabled={resultState?.published || saving}>{saving ? "Saving…" : "Publish results"}</Button>{publishErr && <p role="alert" className="text-xs text-red-600">{publishErr}</p>}</CardContent></Card>
          </div>
          <Card><CardHeader><CardTitle>Category weights</CardTitle></CardHeader><CardContent className="space-y-3">
            {categories.map(c => (
              <div key={c.id} className={`flex items-center justify-between rounded border px-3 py-2 text-sm ${editCatId === c.id ? "border-blue-300 bg-blue-500/5" : ""}`}>
                <span>{c.name} <span className="text-muted-foreground">({c.count} {c.count === 1 ? "item" : "items"})</span></span>
                <span className="flex items-center gap-2">
                  <span className="font-medium">{c.weight}%</span>
                  {!resultState?.frozenWeights && <IconBtn title="Edit category" onClick={() => { setEditCatId(c.id); setCatName(c.name); setCatWeight(String(c.weight)); setCatCount(String(c.count)); setCatErr(""); }}><Pencil className="size-4" /></IconBtn>}
                </span>
              </div>
            ))}
            {!resultState?.frozenWeights && <div className="grid gap-2 md:grid-cols-4 rounded border p-3">
              <div className="space-y-1"><Label>Category</Label><Select value={catName} onValueChange={(v) => { if (!v) return; setCatName(v); if (v === "Midterm" || v === "Final") setCatCount("1"); }}><SelectTrigger><SelectValue /></SelectTrigger><SelectContent>{CATEGORY_OPTIONS.map(c => <SelectItem key={c} value={c}>{c}</SelectItem>)}</SelectContent></Select></div>
              <div className="space-y-1"><Label>Weight %</Label><Input type="number" value={catWeight} onChange={e => setCatWeight(e.target.value)} /></div>
              <div className="space-y-1"><Label>Count (display only)</Label><Input type="number" min={1} value={catName === "Midterm" || catName === "Final" ? "1" : catCount} disabled={catName === "Midterm" || catName === "Final"} onChange={e => setCatCount(e.target.value)} /></div>
              <div className="flex items-end gap-2">
                <Button size="sm" onClick={saveCategory}>{editCatId ? "Save category" : "Add category"}</Button>
                {editCatId && <Button size="sm" variant="ghost" onClick={() => { setEditCatId(null); setCatName("Assignments"); setCatWeight(""); setCatCount("1"); setCatErr(""); }}>Cancel</Button>}
              </div>
              {catErr && <p className="text-xs text-red-600 md:col-span-4">{catErr}</p>}
            </div>}
            <p className="text-xs text-muted-foreground">Weights are saved to the backend as all six fixed categories and must total 100%. The backend has no category item-count field, so Count is display-only. Weights freeze after results are published.</p>
          </CardContent></Card>
          <Card>
            <CardHeader><CardTitle>Subject results preview</CardTitle><p className="text-sm font-normal text-muted-foreground">Calculated from category weights. Missing items count as zero; Midterm and Final must be graded before publishing.</p></CardHeader>
            <CardContent>
              <Table>
                <TableHeader><TableRow><TableHead>Student</TableHead>{categories.map((c) => <TableHead key={c.id}>{c.name} ({c.weight}%)</TableHead>)}<TableHead>Subject %</TableHead><TableHead>Grade</TableHead><TableHead>Complete</TableHead></TableRow></TableHeader>
                <TableBody>
                  {results.map((r) => (
                    <TableRow key={r.studentId}>
                      <TableCell className="font-medium">{r.studentName}</TableCell>
                      {categories.map((c) => <TableCell key={c.id}>{r.categoryPercents[c.name]?.toFixed(1) ?? "0.0"}%</TableCell>)}
                      <TableCell className="tabular-nums">{r.coursePercent.toFixed(1)}%</TableCell>
                      <TableCell>{r.complete ? <><span className="font-medium">{r.letter}</span> <span className="text-muted-foreground">({r.gradePoints})</span></> : "—"}</TableCell>
                      <TableCell>{r.complete ? <Badge className="bg-emerald-600 hover:bg-emerald-600">Ready</Badge> : <Badge variant="secondary">Missing marks</Badge>}</TableCell>
                    </TableRow>
                  ))}
                  {results.length === 0 && <TableRow><TableCell colSpan={categories.length + 4} className="text-muted-foreground">No students enrolled.</TableCell></TableRow>}
                </TableBody>
              </Table>
            </CardContent>
          </Card>
          <Card><CardHeader className="flex-row items-center justify-between space-y-0"><CardTitle>Assessment summary</CardTitle><Button variant="outline" size="sm" nativeButton={false} render={<Link to="/teacher/grading" />}>Open grading</Button></CardHeader><CardContent>
            <Table>
              <TableHeader><TableRow><TableHead>Assessment</TableHead><TableHead>Category</TableHead><TableHead>Submitted</TableHead><TableHead>Graded</TableHead><TableHead></TableHead></TableRow></TableHeader>
              <TableBody>
                {assessments.map((a) => {
                  const subs = ctx.submissions.filter((s) => s.assessmentId === a.id);
                  const submitted = subs.filter((s) => s.status !== "not-submitted").length;
                  const graded = subs.filter((s) => s.marks != null).length;
                  return <TableRow key={a.id}><TableCell className="font-medium">{a.title}</TableCell><TableCell>{a.category}</TableCell><TableCell>{submitted}/{roster.length}</TableCell><TableCell>{graded}/{roster.length}</TableCell><TableCell><Link to={`/teacher/grading?assessment=${a.id}`} className="text-blue-600 hover:underline">Grade</Link></TableCell></TableRow>;
                })}
                {assessments.length === 0 && <TableRow><TableCell colSpan={5} className="text-muted-foreground">No assessments yet.</TableCell></TableRow>}
              </TableBody>
            </Table>
          </CardContent></Card>
        </div>
      ) : (
        <>
          <div className="grid gap-4 lg:grid-cols-2">
            <Card>
              <CardHeader><CardTitle>Announcements</CardTitle></CardHeader>
              <CardContent className="space-y-3">
                {announcements.length === 0 ? <p className="text-sm text-muted-foreground">No announcements yet.</p> : announcements.map((a) => (
                  <div key={a.id} className="border-b pb-2 last:border-0">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <p className="text-sm font-medium">{a.title}</p>
                        <p className="text-xs text-muted-foreground">{a.date}</p>
                      </div>
                      <div className="flex items-center">
                        <IconBtn title="Edit announcement" onClick={() => { setApiError(""); setEditAnnId(a.id); setAnnTitle(a.title); setAnnBody(a.body); }}><Pencil className="size-4" /></IconBtn>
                        <IconBtn title="Remove announcement" danger onClick={() => void removeAnnouncement(a.id)}><Trash2 className="size-4" /></IconBtn>
                      </div>
                    </div>
                    <p className="text-sm">{a.body}</p>
                  </div>
                ))}
                <div className="space-y-2 border-t pt-3">
                  <p className="text-sm font-medium">{editAnnId ? "Edit announcement" : "Post announcement"}</p>
                  <Label htmlFor="ann-title">Title</Label><Input id="ann-title" value={annTitle} onChange={e => setAnnTitle(e.target.value)} />
                  <Label htmlFor="ann-body">Body</Label><Textarea id="ann-body" value={annBody} onChange={e => setAnnBody(e.target.value)} />
                  {annErr && <p className="text-xs text-red-600">{annErr}</p>}
                  <div className="flex gap-2">
                    <Button size="sm" disabled={saving} onClick={() => void saveAnnouncement()}>{saving ? "Saving…" : editAnnId ? "Save" : "Post"}</Button>
                    {editAnnId && <Button size="sm" variant="ghost" onClick={() => { setEditAnnId(null); setAnnTitle(""); setAnnBody(""); setAnnErr(""); }}>Cancel</Button>}
                  </div>
                </div>
              </CardContent>
            </Card>
            <div className="space-y-4">
              <Card>
                <CardHeader><CardTitle>Subject Objective</CardTitle></CardHeader>
                <CardContent className="text-sm">Build practical database-backed web application skills through the Uni-LMS project, covering requirements, design, implementation, and assessment workflows.</CardContent>
              </Card>
              <Card>
                <CardHeader><CardTitle>Time Table</CardTitle></CardHeader>
                <CardContent className="text-sm">{section.schedule}</CardContent>
              </Card>
              <Card>
                <CardHeader><CardTitle className="flex items-center gap-2"><CalendarDays className="size-4" /> Section events</CardTitle></CardHeader>
                <CardContent className="space-y-3">
                  <div className="space-y-2">
                    <p className="text-xs font-medium text-muted-foreground">Admin datesheet for your section</p>
                    {!admin.academicTerms.some((s) => s.datesheetPublished) ? (
                      <p className="rounded border p-2 text-sm text-muted-foreground">Not published yet.</p>
                    ) : admin.examDatesheet.filter((e) => e.sectionId === section.section.id).length === 0 ? (
                      <p className="rounded border p-2 text-sm text-muted-foreground">No midterm or final papers scheduled for this section.</p>
                    ) : admin.examDatesheet
                        .filter((e) => e.sectionId === section.section.id)
                        .map((entry) => (
                          <div key={entry.id} className="rounded border border-amber-200 bg-amber-50/50 p-2 text-sm">
                            <p className="font-medium">{examTypeLabel(entry.examType)} · {entry.subjectCode} {entry.subjectTitle}</p>
                            <p className="text-xs text-muted-foreground">
                              {entry.examDate} ({entry.dayOfWeek}) · {entry.timeSlot}
                            </p>
                          </div>
                        ))}
                  </div>
                  {(() => {
                    const mandatory = assessments.filter((a) => a.kind === "midterm" || a.kind === "final");
                    return mandatory.length > 0 ? (
                      <div className="space-y-2">
                        <p className="text-xs font-medium text-muted-foreground">Mandatory assessments (dates set by admin)</p>
                        {mandatory.map((a) => (
                          <div key={a.id} className="rounded border border-amber-200 bg-amber-50/50 p-2 text-sm">
                            <p className="font-medium">{a.title} <Badge variant="secondary">Required</Badge></p>
                            <p className="text-xs text-muted-foreground">{a.dueAt}{a.physicalRoom ? ` · ${a.physicalRoom}` : ""}</p>
                            <p className="text-xs text-muted-foreground">Posting deadline for teacher: prepare and post required document before this date.</p>
                          </div>
                        ))}
                      </div>
                    ) : null;
                  })()}
                  {events.length === 0 ? <p className="text-sm text-muted-foreground">No makeup/extra class sessions scheduled.</p> : events.map((ev) => (
                    <div key={ev.id} className="rounded border p-2 text-sm">
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <p className="font-medium">{ev.title} <Badge variant="outline" className="ml-1">Makeup / extra class</Badge></p>
                          <p className="text-xs text-muted-foreground">{ev.startAt} - {ev.endAt}{ev.room ? ` · ${ev.room}` : ""}</p>
                        </div>
                        <div className="flex items-center">
                          <IconBtn title="Edit event" onClick={() => { setApiError(""); setEditEvtId(ev.id); setAddType("class"); setShowAddForm(true); setEvt({ title: ev.title, startAt: ev.startAt.slice(0,16), endAt: ev.endAt.slice(0,16), room: ev.room ?? "" }); setEvtErr(""); requestAnimationFrame(() => addFormRef.current?.scrollIntoView({ behavior: "smooth", block: "start" })); }}><Pencil className="size-4" /></IconBtn>
                          <IconBtn title="Delete event" danger onClick={() => void removeEvent(ev.id)}><Trash2 className="size-4" /></IconBtn>
                        </div>
                      </div>
                    </div>
                  ))}
                  <div className="border-t pt-3">
                    <Button size="sm" variant="outline" onClick={() => openAddForm("class")}><Plus className="size-4" /> Add makeup class</Button>
                  </div>
                </CardContent>
              </Card>
            </div>
          </div>

          <Card>
            <CardHeader><CardTitle>Course Outline &amp; Material</CardTitle></CardHeader>
            <CardContent className="space-y-3">
              <p className="text-sm text-muted-foreground">Subject outline is usually a document or text. Add supporting materials as files or links.</p>
              <div className="flex flex-wrap gap-3">
                {materials.map((m) => (
                  <div key={m.id} className="inline-flex items-center gap-2 rounded-lg border px-3 py-2 text-sm hover:bg-muted">
                    <FileText className="size-4 text-muted-foreground" />
                    <span>{m.name}{m.size ? <span className="text-muted-foreground"> ({m.size})</span> : null}</span>
                    <IconBtn title="Remove material" danger onClick={() => void removeMaterial(m.id)}><Trash2 className="size-4" /></IconBtn>
                  </div>
                ))}
              </div>
              <div className="grid gap-2 rounded border p-3 md:grid-cols-[1fr_1fr_auto] items-end">
                <div className="md:col-span-3">
                  <SubmissionFileUpload
                    id="mat-file"
                    label="Upload attachment"
                    fileName={matName && !matUrl ? matName : ""}
                    onFileChange={(name) => { setMatName(name); setMatUrl(""); setMatErr("File attachment is not supported by the current material API. Use a link or clear the selected file."); }}
                    onFileSelected={(file) => {
                      if (!file) { setMatFile(null); return; }
                      setMatFile({ name: file.name, mimeType: file.type || "application/octet-stream", size: file.size, url: URL.createObjectURL(file) });
                    }}
                    hint="Upload subject outline or supporting material file"
                  />
                  {matFile && <p className="text-xs text-amber-700">Selected locally only: {matFile.name}. The existing backend API cannot attach a file to a material, so this file will not be stored.</p>}
                </div>
                <div className="space-y-1"><Label htmlFor="mat-name">Name</Label><Input id="mat-name" value={matName} onChange={e => setMatName(e.target.value)} placeholder="Subject outline / material name" /></div>
                <div className="space-y-1"><Label htmlFor="mat-url">Link URL (optional)</Label><Input id="mat-url" value={matUrl} onChange={e => { setMatUrl(e.target.value); if (e.target.value) setMatErr(""); }} placeholder="https://..." /></div>
                <Button size="sm" disabled={saving} onClick={() => void addMaterial()}>{saving ? "Saving…" : "Add"}</Button>
                {matErr && <p className="text-xs text-red-600 md:col-span-3">{matErr}</p>}
              </div>
            </CardContent>
          </Card>

          <div>
            <div className="mb-3 flex items-center justify-between gap-2">
              <h2 className="text-lg font-bold">Weekly sections</h2>
              <Button variant="outline" size="sm" onClick={() => { setAddType("assessment"); setEditEvtId(null); setEditActId(null); setAct(emptyAct()); setActErr(""); setShowAddForm((v) => !v); }}><Plus className="size-4" /> Assessment</Button>
            </div>

            {showAddForm && (
              <div ref={addFormRef} className="scroll-mt-4">
              <Card className="mb-3">
                <CardHeader>
                  <CardTitle>{addType === "assessment" ? (editActId ? "Edit assessment" : "Create assessment") : (editEvtId ? "Edit makeup/extra class" : "Add makeup/extra class")}</CardTitle>
                  <p className="text-sm font-normal text-muted-foreground">{addType === "assessment" ? "Assessments are graded or required classwork items such as assignments, quizzes, projects, labs, or exams." : "One-off makeup/extra class session. Exam schedule comes from assessments."}</p>
                </CardHeader>
                <CardContent>
                  <div className="grid gap-3 md:grid-cols-2">
                    <div className="space-y-2 md:col-span-2">
                      <Label>Type</Label>
                      <Select value={addType} onValueChange={(v) => { if (v === "assessment" || v === "class") { setAddType(v); setActErr(""); setEvtErr(""); if (v === "assessment") setEditEvtId(null); } }} disabled={!!editEvtId}><SelectTrigger><SelectValue>{addType === "assessment" ? "Assessment" : "Makeup / extra class"}</SelectValue></SelectTrigger><SelectContent><SelectItem value="assessment">Assessment</SelectItem><SelectItem value="class">Makeup / extra class</SelectItem></SelectContent></Select>
                    </div>
                    {addType === "assessment" ? (
                      <>
                        <div className="space-y-2">
                          <Label>Item type</Label>
                          <Select
                            value={act.itemType}
                            onValueChange={(v) => {
                              if (v === "assignment" || v === "assessment") setAct((prev) => draftForItemType(prev, v));
                            }}
                          >
                            <SelectTrigger><SelectValue /></SelectTrigger>
                            <SelectContent>
                              <SelectItem value="assignment">Assignment</SelectItem>
                              <SelectItem value="assessment">Assessment</SelectItem>
                            </SelectContent>
                          </Select>
                        </div>
                        {act.itemType === "assessment" ? (
                          <>
                            <div className="space-y-2">
                              <Label>Assessment kind</Label>
                              <Select
                                value={act.kind}
                                onValueChange={(v) => {
                                  const kind = KIND_OPTIONS.find((option) => option.value === v)?.value;
                                  if (kind) setAct((prev) => draftForKind(prev, kind));
                                }}
                              >
                                <SelectTrigger><SelectValue /></SelectTrigger>
                                <SelectContent>
                                  {KIND_OPTIONS.map((option) => <SelectItem key={option.value} value={option.value}>{option.label}</SelectItem>)}
                                </SelectContent>
                              </Select>
                            </div>
                            <div className="space-y-2">
                              <Label>Mode</Label>
                              <Select
                                value={act.mode}
                                disabled={act.kind !== "quiz"}
                                onValueChange={(v) => {
                                  if (v === "online_mcq" || v === "online_attachment") setAct((prev) => ({ ...prev, mode: v }));
                                }}
                              >
                                <SelectTrigger><SelectValue /></SelectTrigger>
                                <SelectContent>
                                  <SelectItem value="online_mcq">Online MCQ</SelectItem>
                                  <SelectItem value="online_attachment">Online attachment</SelectItem>
                                  <SelectItem value="paper">Paper</SelectItem>
                                </SelectContent>
                              </Select>
                              <p className="text-xs text-muted-foreground">
                                {paperOnly
                                  ? "Midterm and Final are paper-based and submitted physically."
                                  : act.mode === "online_mcq"
                                    ? "Students answer MCQs in the app; no upload is required."
                                    : "Students upload an attachment for grading."}
                              </p>
                            </div>
                          </>
                        ) : (
                          <>
                            <div className="space-y-2">
                              <Label>Category</Label>
                              <Select value={act.category} onValueChange={(v) => { if (v === "Assignments" || v === "Lab") setAct((prev) => ({ ...prev, category: v })); }}>
                                <SelectTrigger><SelectValue /></SelectTrigger>
                                <SelectContent>
                                  <SelectItem value="Assignments">Assignments</SelectItem>
                                  <SelectItem value="Lab">Lab</SelectItem>
                                </SelectContent>
                              </Select>
                            </div>
                            <div className="space-y-2">
                              <Label>Submission mode</Label>
                              <Select value={act.submissionMode} onValueChange={(v) => {
                                if (v === "upload" || v === "physical") setAct((prev) => ({ ...prev, submissionMode: v, physicalRoom: v === "physical" ? prev.physicalRoom : "" }));
                              }}>
                                <SelectTrigger><SelectValue /></SelectTrigger>
                                <SelectContent>
                                  <SelectItem value="upload">Upload (attachment)</SelectItem>
                                  <SelectItem value="physical">Physical</SelectItem>
                                </SelectContent>
                              </Select>
                            </div>
                          </>
                        )}
                        <div className="space-y-2"><Label>Max marks</Label><Input type="number" value={act.maxMarks} onChange={e => setAct({ ...act, maxMarks: e.target.value })} /></div>
                        <div className="space-y-2"><Label>Open at</Label><Input type="datetime-local" value={act.openAt} onChange={e => setAct({ ...act, openAt: e.target.value })} /></div>
                        <div className="space-y-2"><Label>Due at</Label><Input type="datetime-local" value={act.dueAt} onChange={e => setAct({ ...act, dueAt: e.target.value })} /></div>
                        <div className="space-y-2"><Label>Close at</Label><Input type="datetime-local" value={act.closeAt} onChange={e => setAct({ ...act, closeAt: e.target.value })} /></div>
                        <p className="text-xs text-muted-foreground md:col-span-3 -mt-1">
                          Students see the title and schedule right away. The attachment and quiz questions unlock at Open at; attempts and uploads close at Close at. MCQ scores appear after submission; other grades stay hidden until results are published.
                        </p>
                        {act.submissionMode === "physical" && <>
                          <div className="space-y-2"><Label>Room / location</Label><Input value={act.physicalRoom} onChange={e => setAct({ ...act, physicalRoom: e.target.value })} placeholder="e.g. Exam Hall A" /></div>
                        </>}
                        <p className="text-xs text-muted-foreground md:col-span-2">
                          {vivaRequired ? "Viva is required for physical assignments and projects." : "No viva for this item."}
                        </p>
                        <div className="md:col-span-2 space-y-2">
                          <p className="text-xs text-amber-700">The current assignment/assessment APIs do not store close time, submission requirements, submission mode for assignments, or the selected document. Those form values are not submitted.</p>
                          <div className="flex items-center justify-between"><Label>Submission requirements</Label><Button size="sm" variant="outline" onClick={() => setAct((prev) => ({ ...prev, requirements: [...prev.requirements, { type: "written_work", isRequired: false }] }))}><Plus className="size-4" /> Add requirement</Button></div>
                          {act.requirements.map((r, index) => (
                            <div key={index} className="grid items-end gap-2 sm:grid-cols-[1fr_auto_auto]">
                              <div className="space-y-1">
                                <Label>Type</Label>
                                <Select value={r.type} onValueChange={v => v && setAct((prev) => ({ ...prev, requirements: prev.requirements.map((item, i) => i === index ? { ...item, type: v as RequirementType } : item) }))}>
                                  <SelectTrigger><SelectValue /></SelectTrigger>
                                  <SelectContent><SelectItem value="written_work">Written work</SelectItem><SelectItem value="attachment">Attachment</SelectItem></SelectContent>
                                </Select>
                              </div>
                              <label className="flex items-center gap-2 pb-2 text-sm">
                                <Checkbox checked={r.isRequired} onCheckedChange={(checked) => setAct((prev) => ({ ...prev, requirements: prev.requirements.map((item, i) => i === index ? { ...item, isRequired: checked } : item) }))} />
                                Required
                              </label>
                              <IconBtn title="Remove requirement" danger onClick={() => setAct((prev) => ({ ...prev, requirements: prev.requirements.filter((_, i) => i !== index) }))}><Trash2 className="size-4" /></IconBtn>
                            </div>
                          ))}
                          <p className="text-xs text-muted-foreground">At least one requirement, and at least one must be required.</p>
                        </div>
                        <div className="md:col-span-2">
                          <SubmissionFileUpload
                            id="act-doc"
                            label="Relevant document (required)"
                            fileName={act.documentName}
                            onFileChange={(name) => setAct({ ...act, documentName: name })}
                            onFileSelected={(file) => {
                              if (!file) { setActFile(null); return; }
                              setActFile({ name: file.name, mimeType: file.type || "application/octet-stream", size: file.size, url: URL.createObjectURL(file) });
                            }}
                            hint="Upload question paper, brief, or instructions file. Required for assignments, quizzes, projects, and exams."
                          />
                          {actFile && <p className="text-xs text-amber-700">Selected locally only: {actFile.name}. This API does not upload or associate the document.</p>}
                        </div>
                        <div className="space-y-2 md:col-span-2"><Label>Instructions</Label><Textarea value={act.instructions} onChange={e => setAct({ ...act, instructions: e.target.value })} /></div>
                        {actErr && <p className="text-xs text-red-600 md:col-span-2">{actErr}</p>}
                        <div className="md:col-span-2 flex gap-2"><Button size="sm" disabled={saving} onClick={() => void saveAssessment()}>{saving ? "Saving…" : editActId ? "Save assessment" : "Create assessment"}</Button><Button size="sm" variant="ghost" onClick={closeAssessmentForm}>Cancel</Button></div>
                      </>
                    ) : (
                      <>
                        <div className="space-y-2 md:col-span-2"><Label>Title</Label><Input value={evt.title} onChange={(e) => setEvt({ ...evt, title: e.target.value })} /></div>
                        <div className="space-y-2"><Label>Start</Label><Input type="datetime-local" value={evt.startAt} onChange={(e) => setEvt({ ...evt, startAt: e.target.value })} /></div>
                        <div className="space-y-2"><Label>End</Label><Input type="datetime-local" value={evt.endAt} onChange={(e) => setEvt({ ...evt, endAt: e.target.value })} /></div>
                        <div className="space-y-2 md:col-span-2"><Label>Room (optional)</Label><Input value={evt.room} onChange={(e) => setEvt({ ...evt, room: e.target.value })} /></div>
                        {evtErr && <p className="text-xs text-red-600 md:col-span-2">{evtErr}</p>}
                        <div className="md:col-span-2 flex gap-2"><Button size="sm" disabled={saving} onClick={() => void saveEvent()}>{saving ? "Saving…" : editEvtId ? "Save class session" : "Add class session"}</Button><Button size="sm" variant="ghost" onClick={() => { setShowAddForm(false); setEditEvtId(null); setEvt({ title: "", startAt: "", endAt: "", room: "" }); setEvtErr(""); }}>Cancel</Button></div>
                      </>
                    )}
                  </div>
                </CardContent>
              </Card>
              </div>
            )}

            <div className="space-y-2">
              {WEEK_RANGES.map((range, idx) => {
                const weekActs = assessments.filter(a => weekIndexFor(a.dueAt || a.openAt) === idx);
                const current = idx === 1;
                return (
                  <details key={range} open={current} className={`group rounded-lg border px-4 py-3 ${current ? "border-blue-300 bg-blue-500/5" : ""}`}>
                    <summary className="cursor-pointer font-medium">
                      {range} {current && <span className="ml-2 rounded bg-blue-500 px-2 py-0.5 text-xs text-white">Current week</span>}
                    </summary>
                    <div className="mt-3 space-y-2">
                      {weekActs.length === 0 && WEEK_ENDS[idx] < "2026-09-03" && (
                        <p className="text-sm text-muted-foreground">No assessments this week.</p>
                      )}
                      {weekActs.map((a) => {
                        const supportsQuestions = a.itemType === "assessment";
                        const actQuestions = ctx.assessmentQuestions.filter(q => q.assessmentId === a.id);
                        return (
                          <div key={a.id} className="space-y-2">
                            <div className="flex flex-wrap items-center justify-between gap-2 rounded border px-3 py-2 text-sm hover:bg-muted/50">
                              <div>
                                <p className="font-medium flex items-center gap-2">{a.title}{a.required && <Badge variant="secondary">Required</Badge>}{a.required && !a.documentName && <Badge variant="secondary" className="gap-1"><AlertCircle className="size-3" />Pending document</Badge>}</p>
                                <p className="text-xs text-muted-foreground">
                                  {assessmentLabel(a)} - Opened {a.openAt} - Due {a.dueAt}{a.closeAt ? ` - Closes ${a.closeAt}` : ""}{a.mode ? ` - Mode: ${a.mode}` : ""} - Submission: {a.submissionMode}{a.requirements?.length ? ` - Requires: ${a.requirements.map((r) => `${r.type}${r.isRequired ? "*" : ""}`).join(", ")}` : ""}{a.documentName ? ` - ${a.documentName}` : ""}{a.physicalRoom ? ` - ${a.physicalRoom}` : ""}{requiresViva(a) ? " - Viva required" : ""}
                                </p>
                              </div>
                              <div className="flex items-center gap-1">
                                <Link to={`/teacher/grading?assessment=${a.id}`} title="Open grading queue" aria-label="Open grading queue" className="inline-flex size-8 items-center justify-center rounded-md text-muted-foreground hover:bg-muted hover:text-foreground"><ExternalLink className="size-4" /></Link>
                                {supportsQuestions && <IconBtn title="Manage assessment questions" onClick={() => setQActId(qActId === a.id ? "" : a.id)}><HelpCircle className="size-4" /></IconBtn>}
                                <IconBtn title={a.itemType === "assignment" ? "Assignment editing is not supported by the existing wrapper" : "Edit assessment"} onClick={() => { setApiError(""); if (a.itemType === "assignment") setApiError("Assignment editing is not available: the existing teacher API wrapper has no update operation."); else openEditAssessment(a); }}><Pencil className="size-4" /></IconBtn>
                                <IconBtn title={a.itemType === "assignment" ? "Assignment deletion is not supported by the existing wrapper" : "Delete assessment"} danger onClick={() => void removeAssessment(a)}><Trash2 className="size-4" /></IconBtn>
                              </div>
                            </div>
                            {qActId === a.id && supportsQuestions && (
                              <div className="space-y-3 rounded border p-3 text-sm">
                                <p className="font-medium">Assessment questions</p>
                                <div className="space-y-2">{actQuestions.map(q => (
                                  <div key={q.id} className="rounded border px-3 py-2"><p className="font-medium">{q.text}</p><p className="text-xs text-muted-foreground capitalize">{q.type} · {q.marks} marks{q.options ? ` · Options: ${q.options.join(", ")} · Correct: ${q.correctOption}` : ""}</p></div>
                                ))}</div>
                                <div className="grid gap-2 md:grid-cols-2">
                                  <div className="space-y-1"><Label>Type</Label><Select value={aq.type} onValueChange={(v) => v && setAq({ ...aq, type: v as AssessmentQuestion["type"] })}><SelectTrigger><SelectValue /></SelectTrigger><SelectContent><SelectItem value="mcq">MCQ</SelectItem><SelectItem value="written">Written</SelectItem></SelectContent></Select></div>
                                  <div className="space-y-1"><Label>Marks</Label><Input type="number" value={aq.marks} onChange={e => setAq({ ...aq, marks: e.target.value })} /></div>
                                  <div className="space-y-1 md:col-span-2"><Label>Question text</Label><Textarea value={aq.text} onChange={e => setAq({ ...aq, text: e.target.value })} /></div>
                                  {aq.type === "mcq" && <><div className="space-y-1"><Label>Options (comma-separated)</Label><Input value={aq.options} onChange={e => setAq({ ...aq, options: e.target.value })} /></div><div className="space-y-1"><Label>Correct option index (0-based)</Label><Input type="number" value={aq.correctOption} onChange={e => setAq({ ...aq, correctOption: e.target.value })} /></div></>}
                                  {aqErr && <p className="text-xs text-red-600 md:col-span-2">{aqErr}</p>}
                                  <div className="md:col-span-2 space-y-1"><Button size="sm" variant="outline" onClick={addAssessmentQuestion}>Add question</Button>{aqErr && <p role="alert" className="text-xs text-amber-700">{aqErr}</p>}</div>
                                </div>
                              </div>
                            )}
                          </div>
                        );
                      })}
                      {WEEK_ENDS[idx] >= "2026-09-03" && (
                        <button
                          type="button"
                          title="Add assessment"
                          aria-label="Add assessment"
                          onClick={() => { setAddType("assessment"); setEditEvtId(null); setEditActId(null); setAct({ ...emptyAct(), openAt: `${WEEK_STARTS[idx]}T09:00`, dueAt: `${WEEK_ENDS[idx]}T23:59`, closeAt: `${WEEK_ENDS[idx]}T23:59` }); setActErr(""); setShowAddForm(true); }}
                          className="flex w-full items-center justify-center rounded border border-dashed px-3 py-2 text-muted-foreground/70 transition-colors hover:bg-muted/50 hover:text-foreground focus-visible:text-foreground focus-visible:bg-muted/50"
                        >
                          <Plus className="size-4" />
                        </button>
                      )}
                    </div>
                  </details>
                );
              })}
            </div>
          </div>
        </>
      )}
    </div>
  );
}

export default ClassDetail;
