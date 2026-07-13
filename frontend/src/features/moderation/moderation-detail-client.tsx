"use client";

import Link from "next/link";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import type React from "react";
import { ErrorState, LoadingState } from "@/components/ui/status";
import { DetailLink, formatDateTime, StatusBadge } from "@/features/moderation/components";
import { getModerationReport, resolveModerationReport } from "@/lib/api/moderation";
import { useAuth } from "@/lib/auth/auth-context";
import { safeReturnTo } from "@/lib/auth/return-to";
import { ApiClientError } from "@/types/api";
import type { ModerationAction, ModerationReportDetail } from "@/types/moderation";

type DetailState = {
  loading: boolean;
  error: string | null;
  status?: number;
  data: ModerationReportDetail | null;
};

type DialogState = {
  action: ModerationAction;
  title: string;
  description: string;
  destructive: boolean;
} | null;

const actionLabels: Record<ModerationAction, string> = {
  RESOLVE_KEEP_CONTENT: "Keep content",
  RESOLVE_REMOVE_CONTENT: "Remove content",
  REJECT_REPORT: "Reject report"
};

export function ModerationDetailClient({ reportId }: { reportId: number }) {
  const auth = useAuth();
  const authRef = useRef(auth);
  const { replace } = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const returnTo = safeReturnTo(searchParams.get("returnTo"), "/moderation");
  const currentPathValue = `${pathname}${searchParams.toString() ? `?${searchParams.toString()}` : ""}`;
  const [state, setState] = useState<DetailState>({ loading: true, error: null, data: null });
  const [reloadKey, setReloadKey] = useState(0);
  const [dialog, setDialog] = useState<DialogState>(null);
  const [note, setNote] = useState("");
  const [message, setMessage] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const latestRequest = useRef(0);
  const cancelRef = useRef<HTMLButtonElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const dialogRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    authRef.current = auth;
  }, [auth]);

  useEffect(() => {
    const requestId = latestRequest.current + 1;
    latestRequest.current = requestId;
    const controller = new AbortController();
    setState({ loading: true, error: null, data: null });
    getModerationReport(reportId, controller.signal)
      .then((data) => {
        if (latestRequest.current === requestId) setState({ loading: false, error: null, data });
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
  }, [currentPathValue, reportId, reloadKey, replace]);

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

  if (state.loading) return <LoadingState label="Loading moderation report" />;
  if (!Number.isFinite(reportId) || state.error || !state.data) {
    const notFound = !Number.isFinite(reportId) || state.status === 404;
    return (
      <section className="mx-auto max-w-2xl py-12">
        <ErrorState title={notFound ? "Report not found" : state.status === 403 ? "Access denied by backend" : "Could not load report"} description={state.error ?? "The requested report could not be loaded."} />
        <div className="mt-6 flex flex-wrap gap-3">
          <Link className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" href={returnTo}>Back to queue</Link>
          {!notFound ? <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800" onClick={() => setReloadKey((current) => current + 1)} type="button">Retry</button> : null}
        </div>
      </section>
    );
  }

  const report = state.data;
  const resolved = report.status === "RESOLVED" || report.status === "REJECTED";

  function openAction(action: ModerationAction, event: React.MouseEvent<HTMLButtonElement>) {
    triggerRef.current = event.currentTarget;
    setNote("");
    setMessage("");
    setDialog({
      action,
      title: actionLabels[action],
      destructive: action === "RESOLVE_REMOVE_CONTENT",
      description: descriptionFor(action, report)
    });
  }

  async function confirmAction(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!dialog || submitting) return;
    const requestId = latestRequest.current + 1;
    latestRequest.current = requestId;
    setSubmitting(true);
    setMessage("");
    try {
      const result = await resolveModerationReport(reportId, { action: dialog.action, moderatorNote: note });
      if (latestRequest.current !== requestId) return;
      setState({ loading: false, error: null, data: result });
      setDialog(null);
      setMessage(`${actionLabels[dialog.action]} completed.`);
    } catch (error) {
      if (latestRequest.current !== requestId) return;
      if (error instanceof ApiClientError && error.status === 401) {
        authRef.current.clearSession();
        replace(`/login?returnTo=${encodeURIComponent(currentPathValue)}`);
        return;
      }
      if (error instanceof ApiClientError && error.status === 409) {
        setMessage("Another moderator already handled this report. Refreshing the current status.");
        setDialog(null);
        setSubmitting(false);
        const refreshId = latestRequest.current + 1;
        latestRequest.current = refreshId;
        getModerationReport(reportId)
          .then((data) => {
            if (latestRequest.current === refreshId) setState({ loading: false, error: null, data });
          })
          .catch((refreshError: unknown) => {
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
        <Link className="text-sm font-semibold text-campushub-teal hover:underline" href={returnTo}>Back to queue</Link>
        <div className="mt-5 flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
          <div>
            <h1 className="text-3xl font-semibold text-slate-950">Report #{report.reportId}</h1>
            <p className="mt-2 text-slate-600">{report.targetType} #{report.targetId} - created {formatDateTime(report.createdAt)}</p>
          </div>
          <StatusBadge status={report.status} />
        </div>
        {message ? <p className="mt-4 text-sm text-slate-700" aria-live="polite">{message}</p> : null}
      </header>

      <section className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm" aria-labelledby="report-fields-title">
        <h2 id="report-fields-title" className="text-xl font-semibold text-slate-950">Report details</h2>
        <dl className="mt-4 grid gap-3 text-sm text-slate-600 sm:grid-cols-2">
          <div><dt className="font-medium text-slate-950">Reason</dt><dd>{report.reason}</dd></div>
          <div><dt className="font-medium text-slate-950">Resolved at</dt><dd>{formatDateTime(report.resolvedAt)}</dd></div>
          <div className="sm:col-span-2"><dt className="font-medium text-slate-950">Details</dt><dd>{report.details ?? "No additional details provided."}</dd></div>
        </dl>
      </section>

      <section className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm" aria-labelledby="target-preview-title">
        <h2 id="target-preview-title" className="text-xl font-semibold text-slate-950">Target preview</h2>
        {!report.target.available ? (
          <p className="mt-4 rounded-md border border-dashed border-slate-300 bg-slate-50 p-4 text-sm text-slate-600">The reported {report.target.targetKind} is no longer available. Backend target status: {report.target.status}.</p>
        ) : (
          <div className="mt-4 space-y-4">
            <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
              <div>
                <h3 className="text-lg font-semibold text-slate-950">{report.target.title ?? "Untitled target"}</h3>
                <p className="mt-1 text-sm text-slate-600">{report.target.targetKind} - {report.target.status}</p>
              </div>
              {publicTargetHref(report) ? <DetailLink href={publicTargetHref(report)!}>Open public target</DetailLink> : null}
            </div>
            <p className="whitespace-pre-wrap text-sm leading-7 text-slate-700">{report.target.content ?? "No content preview provided."}</p>
          </div>
        )}
      </section>

      <section className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm" aria-labelledby="actions-title">
        <h2 id="actions-title" className="text-xl font-semibold text-slate-950">Resolution actions</h2>
        {resolved ? <p className="mt-2 text-sm text-slate-600">This report is already closed. Resolution actions are unavailable.</p> : null}
        <div className="mt-4 flex flex-wrap gap-3">
          <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800 disabled:opacity-50" disabled={resolved} onClick={(event) => openAction("RESOLVE_KEEP_CONTENT", event)} type="button">Keep content</button>
          <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800 disabled:opacity-50" disabled={resolved} onClick={(event) => openAction("REJECT_REPORT", event)} type="button">Reject report</button>
          <button className="rounded-md bg-red-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50" disabled={resolved} onClick={(event) => openAction("RESOLVE_REMOVE_CONTENT", event)} type="button">Remove content</button>
        </div>
      </section>

      {dialog ? (
        <div aria-labelledby="moderation-confirm-title" aria-modal="true" className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4" ref={dialogRef} role="dialog">
          <form aria-label="Moderation resolution form" className="w-full max-w-lg rounded-lg bg-white p-6 shadow-xl" onSubmit={confirmAction}>
            <h2 id="moderation-confirm-title" className="text-lg font-semibold text-slate-950">{dialog.title}</h2>
            <p className={`mt-3 text-sm ${dialog.destructive ? "font-semibold text-red-700" : "text-slate-600"}`}>{dialog.description}</p>
            <label className="mt-4 block">
              <span className="text-sm font-medium text-slate-800">Moderator note optional</span>
              <textarea className="mt-2 min-h-28 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" onChange={(event) => setNote(event.target.value)} value={note} />
            </label>
            {message ? <p className="mt-4 text-sm text-red-700" role="alert">{message}</p> : null}
            <div className="mt-5 flex flex-wrap justify-end gap-3">
              <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800" disabled={submitting} onClick={() => setDialog(null)} ref={cancelRef} type="button">Cancel</button>
              <button className={dialog.destructive ? "rounded-md bg-red-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-60" : "rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white disabled:opacity-60"} disabled={submitting} type="submit">{submitting ? "Resolving..." : dialog.title}</button>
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

function publicTargetHref(report: ModerationReportDetail): string | null {
  if (!report.target.available) return null;
  if (report.target.targetKind === "REVIEW" && report.target.professorId) return `/professors/${report.target.professorId}`;
  if (report.target.targetKind === "PLACEMENT_ENTRY") return `/placement/entries/${report.targetId}`;
  return null;
}

function descriptionFor(action: ModerationAction, report: ModerationReportDetail): string {
  if (action === "RESOLVE_REMOVE_CONTENT") {
    return `Remove or hide the reported ${report.targetType} #${report.targetId}. This is the destructive backend action RESOLVE_REMOVE_CONTENT.`;
  }
  if (action === "REJECT_REPORT") {
    return "Reject this report without changing the reported content.";
  }
  return "Resolve this report and keep the reported content visible.";
}

function messageFor(error: unknown): string {
  if (error instanceof ApiClientError) return error.message;
  return error instanceof Error ? error.message : "Unable to load data";
}

function statusFor(error: unknown): number | undefined {
  return error instanceof ApiClientError ? error.status : undefined;
}
