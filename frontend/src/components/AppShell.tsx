import type { ReactNode } from "react";
import Footer from "./Footer";
import Navbar from "./Navbar";

export function AppShell({
  children,
  className = "",
  pendingQuestionsCount = 0,
}: {
  children: ReactNode;
  className?: string;
  pendingQuestionsCount?: number;
}) {
  return (
    <div className={`flex min-h-screen flex-col ${className}`}>
      <Navbar pendingQuestionsCount={pendingQuestionsCount} />
      <main className="flex-1">{children}</main>
      <Footer />
    </div>
  );
}
