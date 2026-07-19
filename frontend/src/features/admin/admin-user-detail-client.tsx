"use client";

import Link from "next/link";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import type React from "react";
import { ErrorState, LoadingState } from "@/components/ui/status";
import { AdminBadge, adminRoles, formatDateTime } from "@/features/admin/components";
import { getAdminUser, updateAdminUserRole, updateAdminUserStatus, updateAdminUserVerification } from "@/lib/api/admin-users";
import { useAuth } from "@/lib/auth/auth-context";
import { safeReturnTo } from "@/lib/auth/return-to";
import { ApiClientError } from "@/types/api";
import type { AdminUser, AdminUserStatus } from "@/types/admin";
import type { UserRole } from "@/types/auth";

type DetailState = { loading: boolean; error: string | null; status?: number; data: AdminUser | null };
type DialogState =
  | { kind: "role"; nextRole: UserRole }
  | { kind: "status"; nextStatus: AdminUserStatus; destructive: boolean }
  | { kind: "verification"; nextVerified: boolean }
  | null;

export function AdminUserDetailClient({ userId }: { userId: number }) {
  const auth = useAuth();
  const authRef = useRef(auth);
  const { replace } = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const returnTo = safeReturnTo(searchParams.get("returnTo"), "/admin");
  const currentPathValue = `${pathname}${searchParams.toString() ? `?${searchParams.toString()}` : ""}`;
  const [state, setState] = useState<DetailState>({ loading: true, error: null, data: null });
  const [reloadKey, setReloadKey] = useState(0);
  const [selectedRole, setSelectedRole] = useState<UserRole>("STUDENT");
  const [dialog, setDialog] = useState<DialogState>(null);
  const [message, setMessage] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const latestRequest = useRef(0);
  const cancelRef = useRef<HTMLButtonElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const dialogRef = useRef<HTMLDivElement>(null);

  useEffect(() => { authRef.current = auth; }, [auth]);

  useEffect(() => {
    const requestId = latestRequest.current + 1;
    latestRequest.current = requestId;
    const controller = new AbortController();
    setState({ loading: true, error: null, data: null });
    getAdminUser(userId, controller.signal)
      .then((data) => {
        if (latestRequest.current === requestId) {
          setState({ loading: false, error: null, data });
          setSelectedRole(data.role);
        }
      })
      .catch((error: unknown) => {
        if (controller.signal.aborted || latestRequest.current !== requestId) return;
        if (error instanceof ApiClientError && error.status === 401) {
          authRef.current.clearSession();
          replace(`/login?returnTo=${encodeURIComponent(currentPathValue)}`);
          return;
        }
        setState({ loading: false, error: messageFor(error), status: statusFor(error), data: null });
      });
    return () => controller.abort();
  }, [currentPathValue, reloadKey, replace, userId]);

  useEffect(() => {
    if (!dialog) {
      triggerRef.current?.focus();
      return;
    }
    cancelRef.current?.focus();
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape" && !submitting) setDialog(null);
      if (event.key === "Tab") trapFocus(event);
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [dialog, submitting]);

  if (state.loading) return <LoadingState label="Loading user account" />;
  if (!Number.isFinite(userId) || state.error || !state.data) {
    const notFound = !Number.isFinite(userId) || state.status === 404;
    return (
      <section className="mx-auto max-w-2xl py-12">
        <ErrorState title={notFound ? "User not found" : state.status === 403 ? "Access denied by backend" : "Could not load user"} description={state.error ?? "The requested user could not be loaded."} />
        <div className="mt-6 flex flex-wrap gap-3">
          <Link className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" href={returnTo}>Back to users</Link>
          {!notFound ? <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800" onClick={() => setReloadKey((current) => current + 1)} type="button">Retry</button> : null}
        </div>
      </section>
    );
  }

  const user = state.data;
  const isSelf = auth.session?.user.uuid === user.uuid;
  const nextStatus: AdminUserStatus = user.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE";
  const nextVerified = !user.verified;

  function requestRoleChange(event: React.MouseEvent<HTMLButtonElement>) {
    triggerRef.current = event.currentTarget;
    setMessage("");
    if (selectedRole === user.role) {
      setMessage("Choose a different role before applying a role change.");
      return;
    }
    setDialog({ kind: "role", nextRole: selectedRole });
  }

  function requestStatusChange(event: React.MouseEvent<HTMLButtonElement>) {
    triggerRef.current = event.currentTarget;
    setMessage("");
    if (isSelf && nextStatus === "SUSPENDED") {
      setMessage("You cannot suspend your own admin account from this UI.");
      return;
    }
    setDialog({ kind: "status", nextStatus, destructive: nextStatus === "SUSPENDED" });
  }

  function requestVerificationChange(event: React.MouseEvent<HTMLButtonElement>) {
    triggerRef.current = event.currentTarget;
    setMessage("");
    setDialog({ kind: "verification", nextVerified });
  }

  async function confirm(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!dialog || submitting) return;
    const requestId = latestRequest.current + 1;
    latestRequest.current = requestId;
    setSubmitting(true);
    setMessage("");
    try {
      const result = dialog.kind === "role"
        ? await updateAdminUserRole(user.userId, dialog.nextRole)
        : dialog.kind === "status"
          ? await updateAdminUserStatus(user.userId, dialog.nextStatus)
          : await updateAdminUserVerification(user.userId, dialog.nextVerified);
      if (latestRequest.current !== requestId) return;
      setState({ loading: false, error: null, data: result });
      setSelectedRole(result.role);
      setDialog(null);
      setMessage(dialog.kind === "role"
        ? "User role updated successfully."
        : dialog.kind === "status"
          ? "User status updated successfully."
          : "User verification updated successfully.");
      if (isSelf && result.role !== auth.session?.user.role) {
        auth.updateCurrentUser({ ...auth.session!.user, role: result.role });
      }
    } catch (error) {
      if (latestRequest.current !== requestId) return;
      if (error instanceof ApiClientError && error.status === 401) {
        authRef.current.clearSession();
        replace(`/login?returnTo=${encodeURIComponent(currentPathValue)}`);
        return;
      }
      if (error instanceof ApiClientError && error.status === 409) {
        setMessage(`${error.message}. Refreshing the current account state.`);
        setDialog(null);
        setSubmitting(false);
        const refreshId = latestRequest.current + 1;
        latestRequest.current = refreshId;
        getAdminUser(userId).then((data) => {
          if (latestRequest.current === refreshId) {
            setState({ loading: false, error: null, data });
            setSelectedRole(data.role);
          }
        }).catch((refreshError: unknown) => {
          if (latestRequest.current === refreshId) setState({ loading: false, error: messageFor(refreshError), status: statusFor(refreshError), data: null });
        });
        return;
      }
      setMessage(messageFor(error));
    } finally {
      if (latestRequest.current === requestId) setSubmitting(false);
    }
  }

  return (
    <div className="space-y-6">
      <header className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm">
        <Link className="text-sm font-semibold text-campushub-teal hover:underline" href={returnTo}>Back to users</Link>
        <div className="mt-5 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
          <div>
            <h1 className="text-3xl font-semibold text-slate-950">{user.fullName}</h1>
            <p className="mt-2 text-slate-600">{user.email}</p>
          </div>
          <div className="flex flex-wrap gap-2"><AdminBadge value={user.role} /><AdminBadge value={user.status} /></div>
        </div>
        {message ? <p className="mt-4 text-sm text-slate-700" aria-live="polite">{message}</p> : null}
      </header>

      <section className="grid gap-4 lg:grid-cols-3">
        <Panel title="Profile">
          <Field label="Phone" value={user.phone} />
          <Field label="Department" value={user.department} />
          <Field label="Year" value={user.year} />
          <Field label="Verified" value={user.verified ? "Yes" : "No"} />
        </Panel>
        <Panel title="Authorization">
          <Field label="UUID" value={user.uuid} />
          <Field label="Role" value={user.role} />
          <Field label="Created" value={formatDateTime(user.createdAt)} />
          <Field label="Updated" value={formatDateTime(user.updatedAt)} />
        </Panel>
        <Panel title="Account status">
          <Field label="Status" value={user.status} />
          <Field label="Enabled flag" value={user.enabled ? "true" : "false"} />
          <p className="mt-3 text-sm text-slate-600">Suspension uses the backend status endpoint and revokes refresh tokens according to the backend contract.</p>
        </Panel>
      </section>

      <section className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm" aria-labelledby="admin-actions-title">
        <h2 id="admin-actions-title" className="text-xl font-semibold text-slate-950">Admin actions</h2>
        <div className="mt-4 grid gap-4 lg:grid-cols-[240px_auto_auto_auto] lg:items-end">
          <label className="block">
            <span className="text-sm font-medium text-slate-800">New role</span>
            <select className="mt-2 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm" onChange={(event) => setSelectedRole(event.target.value as UserRole)} value={selectedRole}>
              {adminRoles.map((role) => <option key={role} value={role}>{role}</option>)}
            </select>
          </label>
          <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50" disabled={selectedRole === user.role || submitting} onClick={requestRoleChange} type="button">Apply role change</button>
          <button className={nextStatus === "SUSPENDED" ? "rounded-md bg-red-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50" : "rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50"} disabled={(isSelf && nextStatus === "SUSPENDED") || submitting} onClick={requestStatusChange} type="button">
            {nextStatus === "SUSPENDED" ? "Suspend account" : "Reactivate account"}
          </button>
          <button className={nextVerified ? "rounded-md bg-campushub-teal px-4 py-2 text-sm font-semibold text-white disabled:opacity-50" : "rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800 disabled:opacity-50"} disabled={submitting} onClick={requestVerificationChange} type="button">
            {nextVerified ? "Verify student" : "Remove verification"}
          </button>
        </div>
      </section>

      {dialog ? (
        <div aria-labelledby="admin-confirm-title" aria-modal="true" className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4" ref={dialogRef} role="dialog">
          <form aria-label="Admin user mutation form" className="w-full max-w-lg rounded-lg bg-white p-6 shadow-xl" onSubmit={confirm}>
            <h2 id="admin-confirm-title" className="text-lg font-semibold text-slate-950">{dialogTitle(dialog)}</h2>
            <p className={`mt-3 text-sm ${dialog.kind === "status" && dialog.destructive ? "font-semibold text-red-700" : "text-slate-600"}`}>{dialogDescription(dialog, user)}</p>
            <div className="mt-5 flex flex-wrap justify-end gap-3">
              <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800" disabled={submitting} onClick={() => setDialog(null)} ref={cancelRef} type="button">Cancel</button>
              <button className={dialog.kind === "status" && dialog.destructive ? "rounded-md bg-red-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-60" : "rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white disabled:opacity-60"} disabled={submitting} type="submit">{submitting ? "Saving..." : dialogTitle(dialog)}</button>
            </div>
          </form>
        </div>
      ) : null}
    </div>
  );

  function trapFocus(event: KeyboardEvent) {
    const focusable = dialogRef.current?.querySelectorAll<HTMLElement>("button, textarea, input, select, a[href], [tabindex]:not([tabindex='-1'])");
    if (!focusable || focusable.length === 0) return;
    const first = focusable[0];
    const last = focusable[focusable.length - 1];
    if (event.shiftKey && document.activeElement === first) {
      event.preventDefault();
      last.focus();
    } else if (!event.shiftKey && document.activeElement === last) {
      event.preventDefault();
      first.focus();
    }
  }
}

function Panel({ title, children }: { title: string; children: React.ReactNode }) {
  return <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm"><h2 className="text-lg font-semibold text-slate-950">{title}</h2><dl className="mt-4 space-y-3">{children}</dl></section>;
}

function Field({ label, value }: { label: string; value: string | null | undefined }) {
  return <div><dt className="text-sm font-medium text-slate-950">{label}</dt><dd className="text-sm text-slate-600 break-words">{value || "Not provided"}</dd></div>;
}

function dialogTitle(dialog: NonNullable<DialogState>): string {
  if (dialog.kind === "role") return "Change role";
  if (dialog.kind === "verification") return dialog.nextVerified ? "Verify student" : "Remove verification";
  return dialog.nextStatus === "SUSPENDED" ? "Suspend account" : "Reactivate account";
}

function dialogDescription(dialog: NonNullable<DialogState>, user: AdminUser): string {
  if (dialog.kind === "role") return `Change ${user.fullName}'s role from ${user.role} to ${dialog.nextRole}. Backend final-admin and self-demotion protections still apply.`;
  if (dialog.kind === "verification") {
    return dialog.nextVerified
      ? `Verify ${user.fullName}'s college account. This unlocks verified-only write actions such as reviews, notes, events, listings, and reports.`
      : `Remove ${user.fullName}'s college-account verification. Verified-only write actions will be blocked until the account is verified again.`;
  }
  if (dialog.nextStatus === "SUSPENDED") return `Suspend ${user.fullName}. This affects login and token refresh according to backend account-status enforcement.`;
  return `Reactivate ${user.fullName}'s account.`;
}

function messageFor(error: unknown): string {
  if (error instanceof ApiClientError) return error.message;
  return error instanceof Error ? error.message : "Unable to load data";
}

function statusFor(error: unknown): number | undefined {
  return error instanceof ApiClientError ? error.status : undefined;
}
