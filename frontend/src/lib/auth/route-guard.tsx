"use client";

import Link from "next/link";
import { usePathname, useSearchParams } from "next/navigation";
import type React from "react";
import { useAuth } from "@/lib/auth/auth-context";
import type { UserRole } from "@/types/auth";

type RouteGuardProps = {
  children: React.ReactNode;
  roles?: UserRole[];
};

export function RouteGuard({ children, roles }: RouteGuardProps) {
  const auth = useAuth();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const currentPath = `${pathname}${searchParams.toString() ? `?${searchParams.toString()}` : ""}`;
  const loginHref = `/login?returnTo=${encodeURIComponent(currentPath)}`;

  if (auth.status === "loading") {
    return (
      <section className="mx-auto max-w-2xl px-4 py-16 text-center" aria-live="polite">
        <p className="text-sm font-semibold uppercase tracking-wide text-campushub-teal">Checking session</p>
        <h1 className="mt-3 text-3xl font-semibold text-slate-950">Loading access</h1>
      </section>
    );
  }

  if (auth.status !== "authenticated") {
    return (
      <section className="mx-auto max-w-2xl px-4 py-16 text-center">
        <p className="text-sm font-semibold uppercase tracking-wide text-campushub-teal">Protected area</p>
        <h1 className="mt-3 text-3xl font-semibold text-slate-950">Sign in to continue</h1>
        <p className="mt-3 text-slate-600">This page needs a CampusHub session before it can show account data.</p>
        <Link className="mt-6 inline-flex rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href={loginHref}>
          Go to login
        </Link>
      </section>
    );
  }

  if (roles && !auth.hasRole(roles)) {
    return (
      <section className="mx-auto max-w-2xl px-4 py-16 text-center">
        <p className="text-sm font-semibold uppercase tracking-wide text-campushub-gold">Access restricted</p>
        <h1 className="mt-3 text-3xl font-semibold text-slate-950">You do not have access to this page</h1>
        <p className="mt-3 text-slate-600">CampusHub hides role-specific tools unless your account has the required role.</p>
      </section>
    );
  }

  return <>{children}</>;
}
