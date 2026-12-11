import { GraduationCap } from "lucide-react";
import { Link } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { APP_NAVIGATION } from "./navigation";

function Footer() {
  const { user } = useAuth();
  const links = user ? APP_NAVIGATION[user.role].filter((item) => !item.end) : [];

  return (
    <footer className="mt-12 border-t border-slate-200 bg-white">
      <div className="mx-auto flex max-w-7xl flex-col gap-6 px-4 py-8 sm:flex-row sm:items-center sm:justify-between sm:px-6">
        <div>
          <Link to={user ? APP_NAVIGATION[user.role][0].href : "/login"} className="inline-flex items-center gap-2 font-semibold text-slate-900">
            <GraduationCap className="size-5 text-blue-500" />
            Uni LMS
          </Link>
          <p className="mt-1 max-w-sm text-xs text-muted-foreground">
            University learning tools for students, teachers, and administrators.
          </p>
        </div>
        {links.length > 0 && (
          <nav aria-label="Footer navigation" className="flex flex-wrap gap-x-5 gap-y-2">
            {links.map((link) => (
              <Link key={link.href} to={link.href} className="text-sm text-slate-600 hover:text-slate-900">
                {link.label}
              </Link>
            ))}
          </nav>
        )}
        <p className="text-xs text-muted-foreground">© {new Date().getFullYear()} University of Lahore</p>
      </div>
    </footer>
  );
}

export default Footer;
