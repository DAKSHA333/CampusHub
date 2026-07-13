"use client";

import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useEffect, useMemo, useRef, useState } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState, ErrorState, LoadingState } from "@/components/ui/status";
import { PaginationControls } from "@/features/academics/components";
import { DetailLink, formatDateTime, moderationStatuses, moderationTargetTypes, StatusBadge } from "@/features/moderation/components";
import { listModerationReports } from "@/lib/api/moderation";
import { useAuth } from "@/lib/auth/auth-context";
import { ApiClientError } from "@/types/api";
import type { PageResponse } from "@/types/api";
import type { ModerationReportStatus, ModerationReportSummary, ModerationTargetType } from "@/types/moderation";

const defaultSize = 20;
const maxSize = 100;

type QueueState = {
  loading: boolean;
  error: string | null;
  status?: number;
  page: PageResponse<ModerationReportSummary> | null;
};

export function ModerationQueueClient() {
  const auth = useAuth();
  const authRef = useRef(auth);
  const { replace } = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const searchParamsSnapshot = searchParams.toString();
  const currentPathValue = `${pathname}${searchParamsSnapshot ? `?${searchParamsSnapshot}` : ""}`;
  const [status, setStatus] = useState(() => searchParams.get("status") ?? "");
  const [targetType, setTargetType] = useState(() => searchParams.get("targetType") ?? "");
  const [createdFrom, setCreatedFrom] = useState(() => searchParams.get("createdFrom") ?? "");
  const [createdTo, setCreatedTo] = useState(() => searchParams.get("createdTo") ?? "");
  const [page, setPage] = useState(() => parsePage(searchParams.get("page")));
  const [size, setSize] = useState(() => parseSize(searchParams.get("size")));
  const [reloadKey, setReloadKey] = useState(0);
  const latestRequest = useRef(0);
  const [state, setState] = useState<QueueState>({ loading: true, error: null, page: null });

  useEffect(() => {
    authRef.current = auth;
  }, [auth]);

  useEffect(() => {
    const params = new URLSearchParams(searchParamsSnapshot);
    setStatus(params.get("status") ?? "");
    setTargetType(params.get("targetType") ?? "");
    setCreatedFrom(params.get("createdFrom") ?? "");
    setCreatedTo(params.get("createdTo") ?? "");
    setPage(parsePage(params.get("page")));
    setSize(parseSize(params.get("size")));
  }, [searchParamsSnapshot]);

  useEffect(() => {
    const params = new URLSearchParams();
    if (status) params.set("status", status);
    if (targetType) params.set("targetType", targetType);
    if (createdFrom.trim()) params.set("createdFrom", createdFrom.trim());
    if (createdTo.trim()) params.set("createdTo", createdTo.trim());
    if (page > 0) params.set("page", String(page));
    if (size !== defaultSize) params.set("size", String(size));
    const nextUrl = `${pathname}${params.toString() ? `?${params.toString()}` : ""}`;
    const currentUrl = `${pathname}${searchParamsSnapshot ? `?${searchParamsSnapshot}` : ""}`;
    if (nextUrl !== currentUrl) replace(nextUrl, { scroll: false });
  }, [createdFrom, createdTo, page, pathname, replace, searchParamsSnapshot, size, status, targetType]);

  useEffect(() => {
    const requestId = latestRequest.current + 1;
    latestRequest.current = requestId;
    const controller = new AbortController();
    setState((current) => ({ ...current, loading: true, error: null }));
    listModerationReports({
      status: isReportStatus(status) ? status : undefined,
      targetType: isTargetType(targetType) ? targetType : undefined,
      createdFrom: createdFrom.trim() || undefined,
      createdTo: createdTo.trim() || undefined,
      page,
      size
    }, controller.signal)
      .then((result) => {
        if (latestRequest.current === requestId) setState({ loading: false, error: null, page: result });
      })
      .catch((error: unknown) => {
        if (controller.signal.aborted || latestRequest.current !== requestId) return;
        if (error instanceof ApiClientError && error.status === 401) {
          authRef.current.clearSession();
          replace(`/login?returnTo=${encodeURIComponent(currentPathValue)}`);
          return;
        }
        setState({ loading: false, error: messageFor(error), status: statusFor(error), page: null });
      });
    return () => controller.abort();
  }, [createdFrom, createdTo, currentPathValue, page, reloadKey, replace, size, status, targetType]);

  const hasFilters = useMemo(() => Boolean(status || targetType || createdFrom.trim() || createdTo.trim()), [createdFrom, createdTo, status, targetType]);

  function clearFilters() {
    setStatus("");
    setTargetType("");
    setCreatedFrom("");
    setCreatedTo("");
    setPage(0);
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Moderation" description="Review user reports using the oldest-first moderation queue." />

      <section className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm" aria-label="Moderation filters">
        <div className="grid gap-4 lg:grid-cols-[160px_190px_1fr_1fr_140px_auto] lg:items-end">
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Status</span>
            <select className="mt-2 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm" onChange={(event) => { setStatus(event.target.value); setPage(0); }} value={status}>
              <option value="">All statuses</option>
              {moderationStatuses.map((value) => <option key={value} value={value}>{value}</option>)}
            </select>
          </label>
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Target type</span>
            <select className="mt-2 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm" onChange={(event) => { setTargetType(event.target.value); setPage(0); }} value={targetType}>
              <option value="">All targets</option>
              {moderationTargetTypes.map((value) => <option key={value} value={value}>{value}</option>)}
            </select>
          </label>
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Created from</span>
            <input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" onChange={(event) => { setCreatedFrom(event.target.value); setPage(0); }} placeholder="2026-07-12T00:00:00Z" value={createdFrom} />
          </label>
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Created to</span>
            <input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" onChange={(event) => { setCreatedTo(event.target.value); setPage(0); }} placeholder="2026-07-13T00:00:00Z" value={createdTo} />
          </label>
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Page size</span>
            <select className="mt-2 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm" onChange={(event) => { setSize(parseSize(event.target.value)); setPage(0); }} value={size}>
              {[20, 50, 100].map((option) => <option key={option} value={option}>{option}</option>)}
            </select>
          </label>
          <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800" onClick={clearFilters} type="button">Clear filters</button>
        </div>
      </section>

      {state.loading ? <LoadingState label="Loading moderation reports" /> : null}
      {state.error ? (
        <div className="space-y-4">
          <ErrorState title={state.status === 403 ? "Access denied by backend" : "Could not load moderation reports"} description={state.error} />
          <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" onClick={() => setReloadKey((current) => current + 1)} type="button">Retry</button>
        </div>
      ) : null}
      {!state.loading && !state.error && state.page?.content.length === 0 ? (
        <EmptyState title={hasFilters ? "No reports match these filters" : "No reports in the queue"} description={hasFilters ? "Try clearing filters or widening the date range." : "The backend returned an empty moderation queue."} />
      ) : null}
      {!state.loading && !state.error && state.page && state.page.content.length > 0 ? (
        <section className="space-y-4" aria-label="Moderation report results">
          <p className="text-sm text-slate-600" aria-live="polite">Showing {state.page.content.length} of {state.page.totalElements} reports, oldest first.</p>
          <div className="grid gap-4">
            {state.page.content.map((report) => (
              <article className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm" key={report.reportId}>
                <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                  <div>
                    <h2 className="text-lg font-semibold text-slate-950">
                      <DetailLink href={`/moderation/reports/${report.reportId}?returnTo=${encodeURIComponent(currentPathValue)}`}>Report #{report.reportId}</DetailLink>
                    </h2>
                    <p className="mt-1 text-sm text-slate-600">{report.targetType} #{report.targetId} - {formatDateTime(report.createdAt)}</p>
                  </div>
                  <StatusBadge status={report.status} />
                </div>
                <p className="mt-4 text-sm leading-6 text-slate-700">{report.reason}</p>
              </article>
            ))}
          </div>
          <PaginationControls page={state.page.page} totalPages={state.page.totalPages} first={state.page.first} last={state.page.last} onPageChange={setPage} label="Moderation report pagination" />
        </section>
      ) : null}
    </div>
  );
}

function parsePage(value: string | null): number {
  const parsed = Number(value);
  return Number.isInteger(parsed) && parsed > 0 ? parsed : 0;
}

function parseSize(value: string | null): number {
  const parsed = Number(value);
  return Number.isInteger(parsed) && parsed >= 1 ? Math.min(parsed, maxSize) : defaultSize;
}

function isReportStatus(value: string): value is ModerationReportStatus {
  return moderationStatuses.includes(value as ModerationReportStatus);
}

function isTargetType(value: string): value is ModerationTargetType {
  return moderationTargetTypes.includes(value as ModerationTargetType);
}

function messageFor(error: unknown): string {
  if (error instanceof ApiClientError) return error.message;
  return error instanceof Error ? error.message : "Unable to load data";
}

function statusFor(error: unknown): number | undefined {
  return error instanceof ApiClientError ? error.status : undefined;
}
