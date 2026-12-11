import { Outlet } from "react-router-dom";
import { AppShell } from "./AppShell";
import { Role } from "../models";
import { useRequireRole } from "../auth/AuthContext";

// Preserves the original admin shell while App moves to createBrowserRouter.
function AdminLayout() {
  const guard = useRequireRole(Role.admin);
  if (guard) return <>{guard}</>;
  return <AppShell><Outlet /></AppShell>;
}

export default AdminLayout;
