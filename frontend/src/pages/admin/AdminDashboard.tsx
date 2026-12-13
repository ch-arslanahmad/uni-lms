// Admin dashboard — composes the generic Dashboard shell with admin-specific data.

import Dashboard from "../../components/Dashboard";
import type { QuickAction, StatCardInfo, DepartmentRow } from "../../models";
import { useAdminStore, departmentRowsWithCounts, teacherRows, studentRows } from "../../lib/adminStore";
import { useAuth } from "../../auth/AuthContext";
import { SimpleTable, type Column } from "../../components/SimpleTable";
import { Building2, BookOpen, Upload, Users } from "lucide-react";

// Icons live here, not in models.ts (models stays icon-free)
const quickActions: QuickAction[] = [
  { label: "Subjects", icon: BookOpen, href: "/admin/academics?tab=courses" },
  { label: "Departments", icon: Building2, href: "/admin/academics?tab=departments" },
  { label: "All Users", icon: Users, href: "/admin/users" },
  { label: "Import & Export", icon: Upload, href: "/admin/data-transfer" },
];

// Department table columns — declared here since only this page uses them
const departmentColumns: Column<DepartmentRow>[] = [
  { key: "code", label: "Department Code" },
  { key: "name", label: "Department" },
  { key: "courses", label: "Total Subjects" },
  { key: "teachers", label: "Teachers" },
  { key: "students", label: "Students" },
];

function AdminDashboard() {
  const store = useAdminStore();
  const { user } = useAuth();
  const departments = departmentRowsWithCounts(store);

  const stats: StatCardInfo[] = [
    { value: departments.length, label: "Departments", href: "/admin/academics?tab=departments" },
    { value: store.subjects.length, label: "Subjects", href: "/admin/academics?tab=courses" },
    { value: teacherRows(store).length, label: "Teachers", href: "/admin/teachers" },
    { value: studentRows(store).length, label: "Students", href: "/admin/students" },
  ];

  return (
    <Dashboard
      name={user?.fullName || user?.username || "Administrator"}
      subtitle="Admin Dashboard"
      stats={stats}
      quickActions={quickActions}
      tableSlot={
        <>
          {store.apiError && <div role="alert" className="mb-4 rounded-md border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">{store.apiError}</div>}
          <h2 className="text-xl font-bold">Departments</h2>
          <SimpleTable
            columns={departmentColumns}
            data={departments.slice(0, 5)}
            searchable={false}
            searchKeys={["name"]}
          />
        </>
      }
    />
  );
}

export default AdminDashboard;
