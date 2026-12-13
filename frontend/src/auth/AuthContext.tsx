import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { Navigate, useLocation } from "react-router-dom";
import { http, setToken } from "../api/http";
import { Skeleton } from "../components/ui/skeleton";
import { hydrateAdminStore } from "../lib/adminStore";
import { Role } from "../models";

export interface AuthUser {
  id: number;
  username: string;
  email: string;
  fullName: string;
  role: Role;
  departmentId?: number | null;
  programId?: number | null;
  active?: boolean;
}

interface BackendUser {
  id?: number;
  userId?: number;
  username: string;
  email: string;
  fullName: string;
  role?: string;
  globalRole?: string;
  departmentId?: number | null;
  programId?: number | null;
  active?: boolean;
}

interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: BackendUser;
}

interface AuthValue {
  role: Role | null;
  user: AuthUser | null;
  loading: boolean;
  login: (login: string, password: string) => Promise<AuthUser>;
  logout: () => Promise<void>;
}

const AUTH_SESSION_KEY = "uni-lms.authenticated";
const AuthContext = createContext<AuthValue | null>(null);

function normalizeUser(raw: BackendUser): AuthUser {
  const roleLower = (raw.globalRole || raw.role || "").toLowerCase() as Role;
  return {
    id: raw.id ?? raw.userId ?? 0,
    username: raw.username,
    email: raw.email,
    fullName: raw.fullName,
    role: Object.values(Role).includes(roleLower) ? roleLower : Role.student,
    departmentId: raw.departmentId,
    programId: raw.programId,
    active: raw.active,
  };
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [loading, setLoading] = useState<boolean>(() => localStorage.getItem(AUTH_SESSION_KEY) === "1");

  useEffect(() => {
    if (localStorage.getItem(AUTH_SESSION_KEY) !== "1") return;

    // The HttpOnly cookie is the session source of truth. Drop any token left
    // by an older login before /me so a stale Authorization header cannot win.
    setToken(null);
    http
      .get<BackendUser>("/api/auth/me")
      .then((me) => {
        const signedIn = normalizeUser(me);
        setUser(signedIn);
        if (signedIn.role === Role.admin) void hydrateAdminStore();
      })
      .catch(() => {
        localStorage.removeItem(AUTH_SESSION_KEY);
        setUser(null);
      })
      .finally(() => setLoading(false));
  }, []);

  const value = useMemo<AuthValue>(
    () => ({
      role: user?.role ?? null,
      user,
      loading,
      login: async (loginId: string, password: string) => {
        setToken(null);
        const res = await http.post<AuthResponse>("/api/auth/login", { login: loginId, password });
        const normalized = normalizeUser(res.user);
        setToken(res.accessToken);
        localStorage.setItem(AUTH_SESSION_KEY, "1");
        setUser(normalized);
        if (normalized.role === Role.admin) void hydrateAdminStore();
        return normalized;
      },
      logout: async () => {
        try {
          await http.post<void>("/api/auth/logout");
        } finally {
          setUser(null);
          localStorage.removeItem(AUTH_SESSION_KEY);
          setToken(null);
        }
      },
    }),
    [user, loading],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthValue {
  const value = useContext(AuthContext);
  if (!value) throw new Error("useAuth must be used inside AuthProvider");
  return value;
}

// Returns a redirect element when the signed-in role cannot open this area.
export function useRequireRole(role: Role): ReactNode {
  const { role: currentRole, loading } = useAuth();
  const location = useLocation();
  if (loading) {
    return (
      <div className="mx-auto max-w-6xl space-y-6 px-4 py-10 sm:px-6">
        <div className="flex items-center justify-between">
          <Skeleton className="h-8 w-48" />
          <Skeleton className="h-9 w-28 rounded-full" />
        </div>
        <div className="grid gap-4 sm:grid-cols-4">
          <Skeleton className="h-24 rounded-2xl" />
          <Skeleton className="h-24 rounded-2xl" />
          <Skeleton className="h-24 rounded-2xl" />
          <Skeleton className="h-24 rounded-2xl" />
        </div>
        <Skeleton className="h-64 w-full rounded-2xl" />
      </div>
    );
  }
  if (currentRole === role) return null;
  const next = encodeURIComponent(`${location.pathname}${location.search}`);
  return <Navigate to={`/login?next=${next}`} replace />;
}
