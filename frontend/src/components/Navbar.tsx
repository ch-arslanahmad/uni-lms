import { useState } from "react";
import { GraduationCap, Menu, X } from "lucide-react";
import { Link, NavLink } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { APP_NAVIGATION } from "./navigation";
import { ProfileMenu } from "./ProfileMenu";

function Navbar({ pendingQuestionsCount = 0 }: { pendingQuestionsCount?: number }) {
  const [open, setOpen] = useState(false);
  const { user } = useAuth();

  const navlinks = user ? APP_NAVIGATION[user.role] : [];
  const home = user ? (navlinks[0]?.href ?? "/login") : "/login";

  return (
    <header className="sticky top-0 z-50 border-b border-slate-200 bg-white/85 backdrop-blur">
      <nav className="mx-auto flex min-h-16 max-w-7xl items-center justify-between gap-4 px-4 sm:px-6">
        <div className="flex min-w-0 items-center gap-4">
          <Link to={home} className="flex shrink-0 items-center gap-2 font-bold">
            <GraduationCap className="size-5 text-blue-500" />
            <span>Uni LMS</span>
            {user && <span className="hidden rounded-full bg-slate-100 px-2 py-0.5 text-xs font-semibold uppercase text-slate-500 sm:inline">{user.role}</span>}
          </Link>
          <ul className="hidden items-center gap-1 lg:flex">
            {navlinks.map((link) => (
              <li key={link.href}>
                <NavLink
                  to={link.href}
                  end={link.end}
                  className={({ isActive }) =>
                    `rounded-lg px-3 py-2 text-sm font-medium transition-colors ${isActive ? "bg-blue-500/10 text-blue-600" : "text-slate-600 hover:bg-slate-100 hover:text-slate-900"}`
                  }
                >
                  {link.label}
                  {link.href.endsWith("/questions") && pendingQuestionsCount > 0 && (
                    <span
                      aria-label={`${pendingQuestionsCount} unread questions`}
                      className="ml-1 inline-flex min-w-5 items-center justify-center rounded-full bg-blue-500 px-1.5 py-0.5 text-[10px] font-semibold leading-none text-white"
                    >
                      {pendingQuestionsCount > 99 ? "99+" : pendingQuestionsCount}
                    </span>
                  )}
                </NavLink>
              </li>
            ))}
          </ul>
        </div>

        {user ? <div className="hidden items-center gap-3 lg:flex"><span className="max-w-48 truncate text-sm text-muted-foreground">{user.fullName}</span><ProfileMenu /></div> : <Link to="/login" className="text-sm text-blue-600 hover:underline">Sign in</Link>}

        {user && <button
          type="button"
          aria-label={open ? "Close navigation menu" : "Open navigation menu"}
          aria-expanded={open}
          className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 lg:hidden"
          onClick={() => setOpen((current) => !current)}
        >
          {open ? <X className="size-5" /> : <Menu className="size-5" />}
        </button>}
      </nav>

      {open && user && (
        <div className="border-t border-slate-200 bg-white px-4 py-3 lg:hidden">
          <ul className="mx-auto flex max-w-7xl flex-col gap-1">
            {navlinks.map((link) => (
              <li key={link.href}>
                <NavLink
                  to={link.href}
                  end={link.end}
                  onClick={() => setOpen(false)}
                  className={({ isActive }) =>
                    `block rounded-lg px-3 py-2 text-sm font-medium ${isActive ? "bg-blue-500/10 text-blue-600" : "text-slate-600 hover:bg-slate-100"}`
                  }
                >
                  {link.label}
                  {link.href.endsWith("/questions") && pendingQuestionsCount > 0 && (
                    <span
                      aria-label={`${pendingQuestionsCount} unread questions`}
                      className="ml-1 inline-flex min-w-5 items-center justify-center rounded-full bg-blue-500 px-1.5 py-0.5 text-[10px] font-semibold leading-none text-white"
                    >
                      {pendingQuestionsCount > 99 ? "99+" : pendingQuestionsCount}
                    </span>
                  )}
                </NavLink>
              </li>
            ))}
            <li className="flex items-center justify-between border-t pt-3">
              <span className="truncate text-sm text-muted-foreground">{user.fullName}</span>
              <ProfileMenu />
            </li>
          </ul>
        </div>
      )}
    </header>
  );
}

export default Navbar;
