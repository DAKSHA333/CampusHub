"use client";

import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useEffect, useMemo, useRef, useState } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState, ErrorState, LoadingState } from "@/components/ui/status";
import { AdminLink, formatDateTime } from "@/features/admin/components";
import { getAdminAnalyticsSummary } from "@/lib/api/admin-analytics";
import { useAuth } from "@/lib/auth/auth-context";
import { ApiClientError } from "@/types/api";
import type { AdminAnalyticsDailyCount, AdminAnalyticsGroupCount, AdminAnalyticsSummary } from "@/types/admin";

const defaultDays = 30;
const maxDays = 365;
const isoDatePattern = /^\d{4}-\d{2}-\d{2}$/;

type DashboardState = {
  loading: boolean;
  error: string | null;
  status?: number;
  data: AdminAnalyticsSummary | null;
};

type RangeValidation = {
  valid: boolean;
  message: string | null;
};

export function AdminAnalyticsClient() {
  const auth = useAuth();
  const authRef = useRef(auth);
  const { replace } = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const searchParamsSnapshot = searchParams.toString();
  const currentPathValue = `${pathname}${searchParamsSnapshot ? `?${searchParamsSnapshot}` : ""}`;
  const defaultRange = useMemo(() => defaultUtcRange(), []);
  const [from, setFrom] = useState(() => parseDateParam(searchParams.get("from")) ?? defaultRange.from);
  const [to, setTo] = useState(() => parseDateParam(searchParams.get("to")) ?? defaultRange.to);
  const [reloadKey, setReloadKey] = useState(0);
  const latestRequest = useRef(0);
  const [state, setState] = useState<DashboardState>({ loading: true, error: null, data: null });
  const validation = useMemo(() => validateRange(from, to), [from, to]);

  useEffect(() => {
    authRef.current = auth;
  }, [auth]);

  useEffect(() => {
    const params = new URLSearchParams(searchParamsSnapshot);
    setFrom(parseDateParam(params.get("from")) ?? defaultRange.from);
    setTo(parseDateParam(params.get("to")) ?? defaultRange.to);
  }, [defaultRange.from, defaultRange.to, searchParamsSnapshot]);

  useEffect(() => {
    const params = new URLSearchParams();
    params.set("from", from);
    params.set("to", to);
    const nextUrl = `${pathname}?${params.toString()}`;
    const currentUrl = `${pathname}${searchParamsSnapshot ? `?${searchParamsSnapshot}` : ""}`;
    if (nextUrl !== currentUrl) replace(nextUrl, { scroll: false });
  }, [from, pathname, replace, searchParamsSnapshot, to]);

  useEffect(() => {
    if (!validation.valid) {
      setState({ loading: false, error: null, data: null });
      return;
    }

    const requestId = latestRequest.current + 1;
    latestRequest.current = requestId;
    const controller = new AbortController();
    setState((current) => ({ ...current, loading: true, error: null }));

    getAdminAnalyticsSummary({ from, to }, controller.signal)
      .then((result) => {
        if (latestRequest.current === requestId) setState({ loading: false, error: null, data: result });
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
  }, [currentPathValue, from, reloadKey, replace, to, validation.valid]);

  function applyQuickRange(days: number) {
    const range = utcRangeForDays(days);
    setFrom(range.from);
    setTo(range.to);
  }

  function resetToDefault() {
    setFrom(defaultRange.from);
    setTo(defaultRange.to);
  }

  const fieldError = validation.message ?? backendDateError(state.error, state.status);

  return (
    <div className="space-y-6">
      <PageHeader title="Admin Analytics" description="Aggregate CampusHub health metrics from the ADMIN-only backend analytics endpoint." />
      <nav className="flex flex-wrap gap-3 text-sm" aria-label="Admin sections">
        <AdminLink href="/admin">User management</AdminLink>
        <span className="font-semibold text-slate-950" aria-current="page">Analytics</span>
      </nav>

      <section className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm" aria-labelledby="analytics-range-title">
        <div className="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
          <div>
            <h2 id="analytics-range-title" className="text-lg font-semibold text-slate-950">Date range</h2>
            <p className="mt-1 text-sm text-slate-600">Dates are interpreted as UTC days. The end date is included.</p>
          </div>
          <div className="flex flex-wrap gap-2" aria-label="Quick ranges">
            {[7, 30, 90].map((days) => (
              <button className="rounded-md border border-slate-300 bg-white px-3 py-2 text-sm font-semibold text-slate-800" key={days} onClick={() => applyQuickRange(days)} type="button">
                Last {days} days
              </button>
            ))}
            <button className="rounded-md bg-slate-950 px-3 py-2 text-sm font-semibold text-white" onClick={resetToDefault} type="button">Reset</button>
          </div>
        </div>
        <div className="mt-4 grid gap-4 sm:grid-cols-[minmax(0,220px)_minmax(0,220px)]">
          <label className="block">
            <span className="text-sm font-medium text-slate-800">From</span>
            <input aria-describedby={fieldError ? "analytics-date-error" : undefined} aria-invalid={Boolean(fieldError)} className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" max={to} onChange={(event) => setFrom(event.target.value)} type="date" value={from} />
          </label>
          <label className="block">
            <span className="text-sm font-medium text-slate-800">To</span>
            <input aria-describedby={fieldError ? "analytics-date-error" : undefined} aria-invalid={Boolean(fieldError)} className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" min={from} onChange={(event) => setTo(event.target.value)} type="date" value={to} />
          </label>
        </div>
        {fieldError ? <p className="mt-3 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700" id="analytics-date-error" role="alert">{fieldError}</p> : null}
        {state.data ? (
          <p className="mt-3 text-sm text-slate-600">
            Server range: <strong>{state.data.from}</strong> to <strong>{state.data.to}</strong>. Last calculated {formatDateTime(state.data.generatedAt)}.
          </p>
        ) : null}
      </section>

      {state.loading ? <LoadingState label="Loading analytics" /> : null}
      {state.error && !fieldError ? (
        <div className="space-y-4">
          <ErrorState title={state.status === 403 ? "Access denied by backend" : "Could not load analytics"} description={state.error} />
          <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" onClick={() => setReloadKey((current) => current + 1)} type="button">Retry</button>
        </div>
      ) : null}
      {!state.loading && !state.error && !validation.valid ? <EmptyState title="Choose a valid range" description="Analytics will load after the date range matches the backend rules." /> : null}
      {!state.loading && !state.error && validation.valid && state.data ? <AnalyticsContent data={state.data} /> : null}
    </div>
  );
}

function AnalyticsContent({ data }: { data: AdminAnalyticsSummary }) {
  const cards = metricCards(data);
  return (
    <div className="space-y-6">
      {cards.length > 0 ? (
        <section aria-labelledby="analytics-summary-title">
          <h2 id="analytics-summary-title" className="text-xl font-semibold text-slate-950">Summary</h2>
          <div className="mt-4 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            {cards.map((card) => (
              <article className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm" key={card.label}>
                <p className="text-sm font-medium text-slate-600">{card.scope}</p>
                <h3 className="mt-2 text-base font-semibold text-slate-950">{card.label}</h3>
                <p className="mt-3 text-3xl font-semibold text-slate-950">{card.value}</p>
              </article>
            ))}
          </div>
        </section>
      ) : <EmptyState title="No summary metrics returned" description="The backend returned an analytics response without card metrics." />}

      <section className="grid gap-4 lg:grid-cols-2" aria-label="Analytics breakdowns">
        <Breakdown title="Users by role" values={data.usersByRole} />
        <Breakdown title="Users by status" values={data.usersByStatus} />
        <Breakdown title="Placement entries by type" values={data.placementEntriesByType} />
        <Breakdown title="Reports by status" values={data.reportsByStatus} />
      </section>

      {data.reportsCreatedDaily ? <DailyActivityChart title="Reports created per day" series={data.reportsCreatedDaily} /> : null}
    </div>
  );
}

function Breakdown({ title, values }: { title: string; values?: AdminAnalyticsGroupCount[] }) {
  const rows = values ?? [];
  const total = rows.reduce((sum, row) => sum + row.count, 0);
  const max = Math.max(...rows.map((row) => row.count), 0);
  return (
    <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm" aria-labelledby={idFrom(title)}>
      <h2 id={idFrom(title)} className="text-lg font-semibold text-slate-950">{title}</h2>
      {rows.length === 0 ? (
        <p className="mt-3 text-sm text-slate-600">No grouped values returned.</p>
      ) : (
        <ul className="mt-4 space-y-3">
          {rows.map((row) => (
            <li key={row.key}>
              <div className="flex items-center justify-between gap-3 text-sm">
                <span className="font-medium text-slate-800">{row.key}</span>
                <span className="text-slate-600">{formatCount(row.count)}{total > 0 ? ` (${Math.round((row.count / total) * 100)}%)` : ""}</span>
              </div>
              <div className="mt-2 h-2 rounded-full bg-slate-100" aria-hidden="true">
                <div className="h-2 rounded-full bg-campushub-teal" style={{ width: max > 0 ? `${Math.max((row.count / max) * 100, 4)}%` : "0%" }} />
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function DailyActivityChart({ title, series }: { title: string; series: AdminAnalyticsDailyCount[] }) {
  const max = Math.max(...series.map((point) => point.count), 0);
  const allZero = max === 0;
  const chartWidth = 640;
  const chartHeight = 180;
  const gap = 2;
  const barWidth = series.length > 0 ? Math.max((chartWidth - gap * (series.length - 1)) / series.length, 2) : 0;

  return (
    <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm" aria-labelledby="daily-activity-title">
      <div className="flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h2 id="daily-activity-title" className="text-xl font-semibold text-slate-950">{title}</h2>
          <p className="mt-1 text-sm text-slate-600">Legend: teal bars show reports created on each UTC date.</p>
        </div>
        <span className="text-sm font-medium text-slate-600">{series.length} days</span>
      </div>
      {allZero ? <p className="mt-4 rounded-md border border-dashed border-slate-300 p-4 text-sm text-slate-600">No report activity was recorded in this range.</p> : null}
      <div className="mt-4 overflow-x-auto">
        <svg aria-describedby="daily-activity-table-caption" className="h-auto min-w-full" role="img" viewBox={`0 0 ${chartWidth} ${chartHeight + 34}`}>
          <title>{title}</title>
          <line stroke="#cbd5e1" x1="0" x2={chartWidth} y1={chartHeight} y2={chartHeight} />
          {series.map((point, index) => {
            const height = max > 0 ? (point.count / max) * (chartHeight - 20) : 0;
            const x = index * (barWidth + gap);
            const y = chartHeight - height;
            const showLabel = index === 0 || index === series.length - 1 || index % Math.ceil(series.length / 5) === 0;
            return (
              <g key={point.date}>
                <rect aria-label={`${point.date}: ${point.count} reports`} fill="#0f766e" height={height} tabIndex={0} width={barWidth} x={x} y={y}>
                  <title>{point.date}: {point.count} reports</title>
                </rect>
                {showLabel ? <text fill="#475569" fontSize="11" textAnchor="middle" x={x + barWidth / 2} y={chartHeight + 18}>{shortDate(point.date)}</text> : null}
              </g>
            );
          })}
        </svg>
      </div>
      <details className="mt-4">
        <summary className="cursor-pointer text-sm font-semibold text-slate-800">Show chart data table</summary>
        <div className="mt-3 max-h-64 overflow-auto">
          <table className="w-full border-collapse text-left text-sm">
            <caption className="sr-only" id="daily-activity-table-caption">Reports created by date</caption>
            <thead>
              <tr className="border-b border-slate-200">
                <th className="py-2 pr-4 font-semibold text-slate-800" scope="col">Date</th>
                <th className="py-2 font-semibold text-slate-800" scope="col">Reports</th>
              </tr>
            </thead>
            <tbody>
              {series.map((point) => (
                <tr className="border-b border-slate-100" key={point.date}>
                  <td className="py-2 pr-4 text-slate-700">{point.date}</td>
                  <td className="py-2 text-slate-700">{point.count}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </details>
    </section>
  );
}

function metricCards(data: AdminAnalyticsSummary) {
  return [
    card("Total users", data.totalUsers, "Lifetime"),
    card("New users", data.newUsersInRange, "Selected range"),
    card("Total professors", data.totalProfessors, "Lifetime"),
    card("Total courses", data.totalCourses, "Lifetime"),
    card("Total reviews", data.totalReviews, "Lifetime"),
    card("Reviews created", data.reviewsCreatedInRange, "Selected range"),
    card("Average overall rating", data.averageOverallRating, "Lifetime", formatAverage),
    card("Total companies", data.totalCompanies, "Lifetime"),
    card("Total placement entries", data.totalPlacementEntries, "Lifetime"),
    card("Entries created", data.placementEntriesCreatedInRange, "Selected range"),
    card("Total helpful votes", data.totalHelpfulVotes, "Lifetime"),
    card("Total reports", data.totalReports, "Lifetime"),
    card("Reports created", data.reportsCreatedInRange, "Selected range"),
    card("Pending reports", data.pendingReports, "Current"),
    card("Moderation actions", data.moderationActionsInRange, "Selected range")
  ].filter((value): value is { label: string; value: string; scope: string } => value !== null);
}

function card(label: string, value: number | undefined, scope: string, formatter = formatCount) {
  if (value === undefined || value === null) return null;
  return { label, value: formatter(value), scope };
}

function validateRange(from: string, to: string): RangeValidation {
  if (!isIsoDate(from)) return { valid: false, message: "Enter a valid from date." };
  if (!isIsoDate(to)) return { valid: false, message: "Enter a valid to date." };
  const fromDate = dateAtUtcStart(from);
  const toDate = dateAtUtcStart(to);
  if (fromDate.getTime() > toDate.getTime()) return { valid: false, message: "From date must be before or equal to to date." };
  const days = Math.floor((toDate.getTime() - fromDate.getTime()) / 86_400_000) + 1;
  if (days > maxDays) return { valid: false, message: `Date range must be at most ${maxDays} days.` };
  return { valid: true, message: null };
}

function defaultUtcRange() {
  return utcRangeForDays(defaultDays);
}

function utcRangeForDays(days: number) {
  const now = new Date();
  const to = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()));
  const from = new Date(to);
  from.setUTCDate(to.getUTCDate() - days + 1);
  return { from: toIsoDate(from), to: toIsoDate(to) };
}

function parseDateParam(value: string | null): string | null {
  return value && isIsoDate(value) ? value : null;
}

function isIsoDate(value: string): boolean {
  if (!isoDatePattern.test(value)) return false;
  return toIsoDate(dateAtUtcStart(value)) === value;
}

function dateAtUtcStart(value: string): Date {
  return new Date(`${value}T00:00:00.000Z`);
}

function toIsoDate(value: Date): string {
  return value.toISOString().slice(0, 10);
}

function shortDate(value: string): string {
  return new Intl.DateTimeFormat("en", { month: "short", day: "numeric", timeZone: "UTC" }).format(dateAtUtcStart(value));
}

function formatCount(value: number): string {
  return new Intl.NumberFormat("en").format(value);
}

function formatAverage(value: number): string {
  return value.toFixed(2);
}

function idFrom(value: string): string {
  return value.toLowerCase().replace(/[^a-z0-9]+/g, "-");
}

function backendDateError(message: string | null, status?: number): string | null {
  if (status !== 400 || !message) return null;
  return message;
}

function messageFor(error: unknown): string {
  if (error instanceof ApiClientError) return error.message;
  return error instanceof Error ? error.message : "Unable to load analytics";
}

function statusFor(error: unknown): number | undefined {
  return error instanceof ApiClientError ? error.status : undefined;
}
