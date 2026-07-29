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
  const [userMenuOpen, setUserMenuOpen] = useState(false);
  const [features, setFeatures] = useState<Record<string, boolean>>({});
  const role = auth.session?.user.role;
  const items = visibleNavigationItems(role, features);
  const primaryItems = items.filter((item) => !["Profile", "My Events", "My Listings", "Favorites", "Moderation", "Admin", "Analytics"].includes(item.label));
  const userItems = items.filter((item) => ["Profile", "My Events", "My Listings", "Favorites"].includes(item.label));
  const adminItems = items.filter((item) => ["Moderation", "Admin", "Analytics"].includes(item.label));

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
    setUserMenuOpen(false);
    router.push("/login");
  }

  return (
    <div className="min-h-screen bg-campushub-bg text-slate-950">
      <header className="sticky top-0 z-40 border-b-2 border-slate-950 bg-white">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-3 sm:px-6 lg:px-8">
          <Link className="flex items-center gap-3 rounded-none focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-campushub-teal" href="/">
            <span className="grid size-11 place-items-center border-2 border-slate-950 bg-slate-950 text-sm font-black text-white shadow-[3px_3px_0_#facc15]">CH</span>
            <span>
              <span className="block text-base font-black leading-tight">CampusHub</span>
              <span className="block text-xs font-bold uppercase text-slate-500">Student OS</span>
            </span>
          </Link>

          <nav aria-label="Primary navigation" className="hidden items-center gap-1 lg:flex">
            {primaryItems.map((item) => (
              <Link
                aria-current={pathname === item.href ? "page" : undefined}
                className="rounded-none border-2 border-transparent px-3 py-2 text-sm font-black text-slate-700 transition hover:border-slate-950 hover:bg-yellow-300 hover:text-slate-950 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal aria-[current=page]:border-slate-950 aria-[current=page]:bg-campushub-teal aria-[current=page]:text-white"
                href={item.href}
                key={item.href}
              >
                {item.label}
              </Link>
            ))}
          </nav>

          <div className="hidden items-center gap-3 lg:flex">
            {auth.status === "authenticated" ? (
              <>
                {adminItems.map((item) => (
                  <Link
                    aria-current={pathname === item.href ? "page" : undefined}
                    className="rounded-none border-2 border-transparent px-3 py-2 text-sm font-black text-slate-700 transition hover:border-slate-950 hover:bg-yellow-300 hover:text-slate-950 aria-[current=page]:border-slate-950 aria-[current=page]:bg-campushub-teal aria-[current=page]:text-white"
                    href={item.href}
                    key={item.href}
                  >
                    {item.label}
                  </Link>
                ))}
                <div className="relative">
                  <button
                    aria-label="Account menu"
                    aria-expanded={userMenuOpen}
                    aria-haspopup="menu"
                    className="flex items-center gap-2 rounded-none border-2 border-slate-950 bg-white px-3 py-2 text-sm font-black text-slate-800 shadow-[3px_3px_0_#0f172a] transition hover:-translate-x-0.5 hover:-translate-y-0.5 hover:shadow-[5px_5px_0_#0f172a] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
                    onClick={() => setUserMenuOpen((value) => !value)}
                    type="button"
                  >
                    <span>{auth.session?.user.fullName?.split(" ")[0] ?? "Account"}</span>
                    <span className="rounded-full border border-slate-200 px-2 py-0.5 text-[11px] font-semibold text-slate-500">{role}</span>
                  </button>
                  {userMenuOpen ? (
                    <div className="absolute right-0 top-12 z-50 min-w-56 rounded-none border-2 border-slate-950 bg-white p-2 shadow-[6px_6px_0_#0f172a]" role="menu">
                      {userItems.map((item) => (
                        <Link
                          className="block rounded-none border-2 border-transparent px-3 py-2 text-sm font-bold text-slate-700 hover:border-slate-950 hover:bg-yellow-300"
                          href={item.href}
                          key={item.href}
                          onClick={() => setUserMenuOpen(false)}
                          role="menuitem"
                        >
                          {item.label}
                        </Link>
                      ))}
                      <button
                        className="mt-1 w-full rounded-none border-2 border-transparent px-3 py-2 text-left text-sm font-black text-slate-700 hover:border-slate-950 hover:bg-red-100"
                        onClick={handleLogout}
                        role="menuitem"
                        type="button"
                      >
                        Logout
                      </button>
                    </div>
                  ) : null}
                </div>
              </>
            ) : (
              <Link className="rounded-none border-2 border-slate-950 bg-white px-3 py-2 text-sm font-black text-slate-800 shadow-[3px_3px_0_#0f172a] hover:bg-yellow-300 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href="/login">
                Sign in
              </Link>
            )}
          </div>

          <button
            aria-expanded={open}
            aria-label="Toggle navigation"
            className="rounded-none border-2 border-slate-950 bg-white px-3 py-2 text-sm font-black text-slate-800 shadow-[3px_3px_0_#0f172a] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal lg:hidden"
            onClick={() => setOpen((value) => !value)}
            type="button"
          >
            Menu
          </button>
        </div>

        {open ? (
          <nav aria-label="Mobile navigation" className="border-t-2 border-slate-950 bg-white px-4 py-3 lg:hidden">
            <div className="flex flex-col gap-1">
              {items.map((item) => (
                <Link
                  aria-current={pathname === item.href ? "page" : undefined}
                  className="rounded-none border-2 border-transparent px-3 py-2 text-sm font-bold text-slate-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal aria-[current=page]:border-slate-950 aria-[current=page]:bg-campushub-teal aria-[current=page]:text-white"
                  href={item.href}
                  key={item.href}
                  onClick={() => setOpen(false)}
                >
                  {item.label}
                </Link>
              ))}
              {auth.status === "authenticated" ? (
                <button
                  className="rounded-none border-2 border-transparent px-3 py-2 text-left text-sm font-bold text-slate-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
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
