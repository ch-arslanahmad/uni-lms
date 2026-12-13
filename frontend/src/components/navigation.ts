import { Role } from "../models";

export interface AppNavigationLink {
  label: string;
  href: string;
  end?: boolean;
}

export const APP_NAVIGATION: Record<Role, AppNavigationLink[]> = {
  [Role.admin]: [
    { label: "Dashboard", href: "/", end: true },
    { label: "Users", href: "/admin/users" },
    { label: "Academics", href: "/admin/academics" },
    { label: "Timetable & Datesheet", href: "/admin/timetable" },
    { label: "Import/Export", href: "/admin/data-transfer" },
  ],
  [Role.teacher]: [
    { label: "Dashboard", href: "/teacher", end: true },
    { label: "My Classes", href: "/teacher/classes" },
    { label: "Grading", href: "/teacher/grading" },
    { label: "Questions", href: "/teacher/questions" },
    { label: "Timetable", href: "/teacher/timetable" },
  ],
  [Role.student]: [
    { label: "Dashboard", href: "/student", end: true },
    { label: "My Subjects", href: "/student/courses" },
    { label: "Results", href: "/student/results" },
    { label: "Questions", href: "/student/questions" },
    { label: "Timetable", href: "/student/timetable" },
    { label: "Datesheet", href: "/student/datesheet" },
  ],
};
