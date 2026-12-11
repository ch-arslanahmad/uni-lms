import { Menu as MenuPrimitive } from "@base-ui/react/menu";
import { LogOut, UserRound } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";

interface ProfileMenuProps {
  fallbackName?: string;
}

export function ProfileMenu({ fallbackName = "User" }: ProfileMenuProps) {
  const { user, role, logout } = useAuth();
  const navigate = useNavigate();

  const displayName = user?.fullName || fallbackName;

  async function handleLogout() {
    await logout().catch(() => undefined);
    navigate("/login", { replace: true });
  }

  return (
    <MenuPrimitive.Root>
      <MenuPrimitive.Trigger className="flex items-center gap-2 rounded-full border border-slate-200 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 shadow-xs transition-colors hover:bg-slate-50 focus:outline-none">
        <UserRound className="h-4 w-4 text-slate-500" />
        <span className="max-w-36 truncate">{displayName}</span>
      </MenuPrimitive.Trigger>
      <MenuPrimitive.Portal>
        <MenuPrimitive.Positioner align="end" sideOffset={8} className="z-50">
          <MenuPrimitive.Popup className="min-w-48 rounded-2xl border border-slate-200 bg-white p-1.5 shadow-lg outline-none">
            <div className="border-b border-slate-100 px-3 py-2">
              <p className="text-sm font-medium text-slate-900">{displayName}</p>
              {role && (
                <p className="text-xs uppercase tracking-wide text-slate-500">{role}</p>
              )}
            </div>
            <MenuPrimitive.Item
              onClick={handleLogout}
              className="mt-1 flex w-full cursor-pointer items-center gap-2 rounded-xl px-3 py-2 text-sm font-medium text-red-600 outline-none hover:bg-red-50 focus:bg-red-50"
            >
              <LogOut className="h-4 w-4" />
              Sign out
            </MenuPrimitive.Item>
          </MenuPrimitive.Popup>
        </MenuPrimitive.Positioner>
      </MenuPrimitive.Portal>
    </MenuPrimitive.Root>
  );
}
