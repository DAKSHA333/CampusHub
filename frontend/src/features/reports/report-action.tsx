"use client";

import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useEffect, useId, useRef, useState } from "react";
import type React from "react";
import { createReport } from "@/lib/api/reports";
import { useAuth } from "@/lib/auth/auth-context";
import { ApiClientError } from "@/types/api";
import type { ReportTargetType } from "@/types/reports";

type ReportActionProps = {
  targetType: ReportTargetType;
  targetId: number;
  contextTitle: string;
  contextDescription: string;
  buttonLabel: string;
};

type FieldErrors = {
  reason?: string;
  details?: string;
};

const maxReasonLength = 100;

export function ReportAction({ targetType, targetId, contextTitle, contextDescription, buttonLabel }: ReportActionProps) {
  const auth = useAuth();
  const authRef = useRef(auth);
  const { replace } = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const searchParamsSnapshot = searchParams.toString();
  const [open, setOpen] = useState(false);
  const [reason, setReason] = useState("");
  const [details, setDetails] = useState("");
  const [message, setMessage] = useState("");
  const [success, setSuccess] = useState("");
  const [errors, setErrors] = useState<FieldErrors>({});
  const [submitting, setSubmitting] = useState(false);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const cancelRef = useRef<HTMLButtonElement>(null);
  const dialogRef = useRef<HTMLDivElement>(null);
  const requestIdRef = useRef(0);
  const titleId = useId();
  const descriptionId = useId();
  const reasonErrorId = useId();

  useEffect(() => {
    authRef.current = auth;
  }, [auth]);

  useEffect(() => {
    if (!open) {
      triggerRef.current?.focus();
      return;
    }
    cancelRef.current?.focus();
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape" && !submitting) {
        setOpen(false);
      }
      if (event.key === "Tab") {
        trapFocus(event);
      }
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [open, submitting]);

  useEffect(() => {
    if (!open) return;
    setReason("");
    setDetails("");
    setMessage("");
    setErrors({});
  }, [open, targetId, targetType]);

  function openDialog() {
    if (!authRef.current.session) {
      replace(`/login?returnTo=${encodeURIComponent(currentPath())}`);
      return;
    }
    setOpen(true);
    setSuccess("");
  }

  function closeDialog() {
    if (submitting) return;
    setOpen(false);
  }

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (submitting) return;
    const nextErrors = validate(reason);
    setErrors(nextErrors);
    setMessage("");
    setSuccess("");
    if (Object.keys(nextErrors).length > 0) return;

    const requestId = requestIdRef.current + 1;
    requestIdRef.current = requestId;
    setSubmitting(true);
    try {
      await createReport({ targetType, targetId, reason, details });
      if (requestIdRef.current !== requestId) return;
      setOpen(false);
      setReason("");
      setDetails("");
      setSuccess("Report submitted. The content remains visible while moderators review it.");
    } catch (error) {
      if (requestIdRef.current !== requestId) return;
      if (error instanceof ApiClientError && error.status === 401) {
        authRef.current.clearSession();
        replace(`/login?returnTo=${encodeURIComponent(currentPath())}`);
        return;
      }
      const parsed = parseError(error);
      setMessage(parsed.message);
      setErrors(parsed.fields);
    } finally {
      if (requestIdRef.current === requestId) {
        setSubmitting(false);
      }
    }
  }

  return (
    <div className="space-y-2">
      <button
        className="rounded-md border border-slate-300 bg-white px-3 py-2 text-sm font-semibold text-slate-800 hover:bg-slate-50 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
        onClick={openDialog}
        ref={triggerRef}
        type="button"
      >
        {buttonLabel}
      </button>
      {success ? <p className="text-sm text-emerald-700" aria-live="polite">{success}</p> : null}
      {open ? (
        <div aria-labelledby={titleId} aria-describedby={descriptionId} aria-modal="true" className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4" ref={dialogRef} role="dialog">
          <form aria-label="Report content form" className="w-full max-w-lg rounded-lg bg-white p-6 shadow-xl" onSubmit={submit} noValidate>
            <div className="flex items-start justify-between gap-4">
              <div>
                <h2 className="text-lg font-semibold text-slate-950" id={titleId}>Report content</h2>
                <p className="mt-1 text-sm text-slate-600" id={descriptionId}>{contextTitle}</p>
              </div>
              <button aria-label="Close report dialog" className="rounded-md px-2 py-1 text-xl leading-none text-slate-500 hover:bg-slate-100" disabled={submitting} onClick={closeDialog} type="button">
                x
              </button>
            </div>
            <p className="mt-4 line-clamp-3 rounded-md bg-slate-50 p-3 text-sm text-slate-600">{contextDescription}</p>
            {message ? <p className="mt-4 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700" role="alert">{message}</p> : null}
            <label className="mt-4 block">
              <span className="text-sm font-medium text-slate-800">Reason</span>
              <textarea
                aria-describedby={errors.reason ? reasonErrorId : undefined}
                aria-invalid={Boolean(errors.reason)}
                className="mt-2 min-h-24 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-campushub-teal focus:outline-none focus:ring-2 focus:ring-campushub-teal/20"
                maxLength={maxReasonLength}
                onChange={(event) => setReason(event.target.value)}
                value={reason}
              />
              <span className="mt-1 block text-xs text-slate-500">{reason.trim().length}/{maxReasonLength}</span>
              {errors.reason ? <span className="mt-1 block text-sm text-red-700" id={reasonErrorId}>{errors.reason}</span> : null}
            </label>
            <label className="mt-4 block">
              <span className="text-sm font-medium text-slate-800">Details optional</span>
              <textarea className="mt-2 min-h-28 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-campushub-teal focus:outline-none focus:ring-2 focus:ring-campushub-teal/20" onChange={(event) => setDetails(event.target.value)} value={details} />
            </label>
            <div className="mt-5 flex flex-wrap justify-end gap-3">
              <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800" disabled={submitting} onClick={closeDialog} ref={cancelRef} type="button">Cancel</button>
              <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white disabled:cursor-not-allowed disabled:opacity-60" disabled={submitting} type="submit">{submitting ? "Submitting..." : "Submit report"}</button>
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

  function currentPath() {
    return `${pathname}${searchParamsSnapshot ? `?${searchParamsSnapshot}` : ""}`;
  }
}

function validate(reason: string): FieldErrors {
  if (!reason.trim()) return { reason: "Reason is required" };
  if (reason.trim().length > maxReasonLength) return { reason: "Reason must be at most 100 characters" };
  return {};
}

function parseError(error: unknown): { message: string; fields: FieldErrors } {
  if (!(error instanceof ApiClientError)) {
    return { message: "CampusHub is unavailable. Please try again.", fields: {} };
  }
  if (error.status === 409) {
    return { message: "You have already reported this content.", fields: {} };
  }
  const fields: FieldErrors = {};
  for (const detail of error.errors) {
    const [field, ...rest] = detail.split(": ");
    if (field === "reason" && rest.length > 0) {
      fields.reason = rest.join(": ");
    } else if (field === "details" && rest.length > 0) {
      fields.details = rest.join(": ");
    }
  }
  return { message: error.message, fields };
}
