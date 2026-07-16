"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import type React from "react";
import { useAuth } from "@/lib/auth/auth-context";
import { visibleNavigationItems } from "@/components/navigation/nav-config";
import { getFeatureFlags } from "@/lib/api/features";

type AppShellProps = {
  children: React.ReactNode;
};

export function AppShell({ children }: AppShellProps) {
  const pathname = usePathname();
  const router = useRouter();
  const auth = useAuth();
  const [open, setOpen] = useState(false);
  const [features, setFeatures] = useState<Record<string, boolean>>({});
  const role = auth.session?.user.role;
  const items = visibleNavigationItems(role, features);

  useEffect(() => {
    const controller = new AbortController();
    getFeatureFlags(controller.signal)
      .then((response) => setFeatures(response.features))
      .catch(() => setFeatures({}));
    return () => controller.abort();
  }, []);

  async function handleLogout() {
    await auth.logout();
    setOpen(false);
    router.push("/login");
  }

  return (
    <div className="min-h-screen bg-campushub-bg text-slate-950">
      <header className="sticky top-0 z-40 border-b border-slate-200 bg-white/95 backdrop-blur">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-3 sm:px-6 lg:px-8">
          <Link className="flex items-center gap-3 rounded-md focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-campushub-teal" href="/">
            <span className="grid size-10 place-items-center rounded-lg bg-slate-950 text-sm font-bold text-white">CH</span>
            <span>
              <span className="block text-base font-semibold leading-tight">CampusHub</span>
              <span className="block text-xs text-slate-500">Student platform</span>
            </span>
          </Link>

          <nav aria-label="Primary navigation" className="hidden items-center gap-1 md:flex">
            {items.map((item) => (
              <Link
                aria-current={pathname === item.href ? "page" : undefined}
                className="rounded-md px-3 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-100 hover:text-slate-950 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal aria-[current=page]:bg-campushub-teal/10 aria-[current=page]:text-campushub-teal"
                href={item.href}
                key={item.href}
              >
                {item.label}
              </Link>
            ))}
          </nav>

          <div className="hidden items-center gap-3 md:flex">
            {auth.status === "authenticated" ? (
              <>
                <span className="rounded-full border border-slate-200 px-3 py-1 text-xs font-medium text-slate-600">{role}</span>
                <button
                  className="rounded-md border border-slate-300 px-3 py-2 text-sm font-semibold text-slate-800 hover:bg-slate-100 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
                  onClick={handleLogout}
                  type="button"
                >
                  Logout
                </button>
              </>
            ) : (
              <Link className="rounded-md border border-slate-300 px-3 py-2 text-sm font-semibold text-slate-800 hover:bg-slate-100 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href="/login">
                Sign in
              </Link>
            )}
          </div>

          <button
            aria-expanded={open}
            aria-label="Toggle navigation"
            className="rounded-md border border-slate-300 px-3 py-2 text-sm font-semibold text-slate-800 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal md:hidden"
            onClick={() => setOpen((value) => !value)}
            type="button"
          >
            Menu
          </button>
        </div>

        {open ? (
          <nav aria-label="Mobile navigation" className="border-t border-slate-200 bg-white px-4 py-3 md:hidden">
            <div className="flex flex-col gap-1">
              {items.map((item) => (
                <Link
                  aria-current={pathname === item.href ? "page" : undefined}
                  className="rounded-md px-3 py-2 text-sm font-medium text-slate-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal aria-[current=page]:bg-campushub-teal/10 aria-[current=page]:text-campushub-teal"
                  href={item.href}
                  key={item.href}
                  onClick={() => setOpen(false)}
                >
                  {item.label}
                </Link>
              ))}
              {auth.status === "authenticated" ? (
                <button
                  className="rounded-md px-3 py-2 text-left text-sm font-medium text-slate-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
                  onClick={handleLogout}
                  type="button"
                >
                  Logout
                </button>
              ) : (
                <Link
                  className="rounded-md px-3 py-2 text-sm font-medium text-slate-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
                  href="/login"
                  onClick={() => setOpen(false)}
                >
                  Sign in
                </Link>
              )}
            </div>
          </nav>
        ) : null}
      </header>

      <main id="main-content" className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        {children}
      </main>
    </div>
  );
}
