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
    <div className="min-h-screen bg-campushub-bg text-[#172033]">
      <header className="sticky top-0 z-40 border-b border-white/70 bg-white/80 backdrop-blur-2xl">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-3 sm:px-6 lg:px-8">
          <Link className="flex items-center gap-3 rounded-2xl focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-campushub-teal" href="/">
            <span className="grid size-11 place-items-center rounded-2xl bg-gradient-to-br from-[#172033] to-[#5B7CFA] text-sm font-black text-white shadow-[0_12px_28px_rgba(91,124,250,0.24)]">CH</span>
            <span>
              <span className="block text-base font-extrabold leading-tight text-[#172033]">CampusHub</span>
              <span className="block text-xs font-semibold text-[#66758A]">Student platform</span>
            </span>
          </Link>

          <nav aria-label="Primary navigation" className="hidden items-center gap-1 lg:flex">
            {primaryItems.map((item) => (
              <Link
                aria-current={pathname === item.href ? "page" : undefined}
                className="rounded-full px-4 py-2 text-sm font-bold text-[#334155] transition hover:bg-[#E9F8FB] hover:text-[#172033] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal aria-[current=page]:bg-[#E9F8FB] aria-[current=page]:text-[#0f766e]"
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
                    className="rounded-full px-4 py-2 text-sm font-bold text-[#334155] transition hover:bg-[#E9F8FB] hover:text-[#172033] aria-[current=page]:bg-[#E9F8FB] aria-[current=page]:text-[#0f766e]"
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
                    className="flex items-center gap-2 rounded-full border border-slate-200 bg-white/90 px-4 py-2 text-sm font-bold text-[#172033] shadow-[0_12px_30px_rgba(42,64,95,0.10)] transition hover:-translate-y-0.5 hover:shadow-[0_18px_40px_rgba(42,64,95,0.14)] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
                    onClick={() => setUserMenuOpen((value) => !value)}
                    type="button"
                  >
                    <span>{auth.session?.user.fullName?.split(" ")[0] ?? "Account"}</span>
                    <span className="rounded-full bg-[#E9F8FB] px-2 py-0.5 text-[11px] font-bold text-[#426178]">{role}</span>
                  </button>
                  {userMenuOpen ? (
                    <div className="absolute right-0 top-12 z-50 min-w-56 rounded-3xl border border-slate-200 bg-white/95 p-2 shadow-[0_24px_60px_rgba(42,64,95,0.16)] backdrop-blur-xl" role="menu">
                      {userItems.map((item) => (
                        <Link
                          className="block rounded-2xl px-3 py-2 text-sm font-semibold text-[#334155] hover:bg-[#E9F8FB] hover:text-[#172033]"
                          href={item.href}
                          key={item.href}
                          onClick={() => setUserMenuOpen(false)}
                          role="menuitem"
                        >
                          {item.label}
                        </Link>
                      ))}
                      <button
                        className="mt-1 w-full rounded-2xl px-3 py-2 text-left text-sm font-bold text-[#334155] hover:bg-rose-50 hover:text-rose-700"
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
              <Link className="rounded-full bg-[#172033] px-5 py-2.5 text-sm font-bold text-white shadow-[0_14px_34px_rgba(23,32,51,0.18)] hover:-translate-y-0.5 hover:shadow-[0_18px_44px_rgba(23,32,51,0.24)] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href="/login">
                Sign in
              </Link>
            )}
          </div>

          <button
            aria-expanded={open}
            aria-label="Toggle navigation"
            className="rounded-full border border-slate-200 bg-white/90 px-4 py-2 text-sm font-bold text-[#172033] shadow-[0_12px_30px_rgba(42,64,95,0.10)] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal lg:hidden"
            onClick={() => setOpen((value) => !value)}
            type="button"
          >
            Menu
          </button>
        </div>

        {open ? (
          <nav aria-label="Mobile navigation" className="border-t border-slate-200 bg-white/95 px-4 py-3 shadow-[0_18px_44px_rgba(42,64,95,0.10)] backdrop-blur-xl lg:hidden">
            <div className="flex flex-col gap-1">
              {items.map((item) => (
                <Link
                  aria-current={pathname === item.href ? "page" : undefined}
                  className="rounded-2xl px-3 py-2 text-sm font-semibold text-[#334155] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal aria-[current=page]:bg-[#E9F8FB] aria-[current=page]:text-[#0f766e]"
                  href={item.href}
                  key={item.href}
                  onClick={() => setOpen(false)}
                >
                  {item.label}
                </Link>
              ))}
              {auth.status === "authenticated" ? (
                <button
                  className="rounded-2xl px-3 py-2 text-left text-sm font-semibold text-[#334155] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
                  onClick={handleLogout}
                  type="button"
                >
                  Logout
                </button>
              ) : (
                <Link
                  className="rounded-2xl px-3 py-2 text-sm font-semibold text-[#334155] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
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

      <main id="main-content" className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
        {children}
      </main>
    </div>
  );
}
