import { useState, type FormEvent } from "react";
import { UsersRound } from "lucide-react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { ApiError } from "../api/http";
import { Button } from "../components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "../components/ui/card";
import { Input } from "../components/ui/input";
import { Label } from "../components/ui/label";
import { Role } from "../models";

const DEMO_ACCOUNTS = [
  { label: "Admin", username: "admin001" },
  { label: "Teacher", username: "teacher001" },
  { label: "Student", username: "student001" },
  { label: "Student · full demo data", username: "student026" },
];

function LoginPage() {
  const { role, user, login, logout } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const next = params.get("next");

  const [loginId, setLoginId] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      const signedIn = await login(loginId.trim(), password);
      const roleHome = signedIn.role === Role.admin ? "/" : `/${signedIn.role}`;
      const canUseNext =
        next &&
        next !== "/" &&
        (signedIn.role === Role.admin
          ? !next.startsWith("/student") && !next.startsWith("/teacher")
          : next.startsWith(`/${signedIn.role}`));
      navigate(canUseNext ? next : roleHome, { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to sign in.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="flex min-h-screen flex-col items-center justify-center gap-6 bg-slate-50 px-4 py-12">
      <div className="flex items-center gap-2 text-xl font-bold">
        <UsersRound className="size-6 text-blue-500" aria-hidden="true" />
        Uni LMS
      </div>

      <Card className="w-full max-w-md">
        <CardHeader>
          <CardTitle>Sign in</CardTitle>
          <CardDescription>Enter your university username or email and password.</CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit} className="space-y-4">
            <div className="space-y-1.5">
              <Label htmlFor="login">Username or Email</Label>
              <Input
                id="login"
                type="text"
                autoComplete="username"
                placeholder="e.g. admin001"
                value={loginId}
                onChange={(e) => setLoginId(e.target.value)}
                required
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="password">Password</Label>
              <Input
                id="password"
                type="password"
                autoComplete="current-password"
                placeholder="••••••••"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
            </div>
            {error && <p className="text-sm text-red-600">{error}</p>}
            <Button type="submit" className="w-full" disabled={submitting}>
              {submitting ? "Signing in..." : "Sign in"}
            </Button>
          </form>

          <div className="mt-5 border-t pt-4">
            <p className="mb-2 text-xs text-slate-500">Demo accounts (password: Pass@123):</p>
            <div className="flex flex-wrap gap-2">
              {DEMO_ACCOUNTS.map((acc) => (
                <Button
                  key={acc.username}
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={() => {
                    setLoginId(acc.username);
                    setPassword("Pass@123");
                  }}
                >
                  {acc.label} ({acc.username})
                </Button>
              ))}
            </div>
          </div>
        </CardContent>
      </Card>

      {role && user && (
        <Button variant="ghost" size="sm" onClick={() => void logout().catch(() => undefined)}>
          Sign out ({user.username} · {role})
        </Button>
      )}
    </div>
  );
}

export default LoginPage;
