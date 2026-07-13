"use client";

import Link from "next/link";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useEffect, useMemo, useRef, useState } from "react";
import { EmptyState, ErrorState, LoadingState } from "@/components/ui/status";
import { PaginationControls } from "@/features/academics/components";
import { DifficultySelect, EntryTypeSelect, PlacementEntryCard } from "@/features/placement/components";
import { getCompany, listCompanyPlacementEntries } from "@/lib/api/placement";
import { ApiClientError } from "@/types/api";
import type { PageResponse } from "@/types/api";
import type { Company, PlacementEntry, PlacementEntryType } from "@/types/placement";

const pageSize = 20;

type PanelState<T> = {
  loading: boolean;
  error: string | null;
  status?: number;
  data: T | null;
};

export function CompanyDetailClient({ companyId }: { companyId: number }) {
  const { replace } = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const searchParamsSnapshot = searchParams.toString();
  const [company, setCompany] = useState<PanelState<Company>>({ loading: true, error: null, data: null });
  const [entries, setEntries] = useState<PanelState<PageResponse<PlacementEntry>>>({ loading: true, error: null, data: null });
  const [type, setType] = useState(() => searchParams.get("type") ?? "");
  const [role, setRole] = useState(() => searchParams.get("role") ?? "");
  const [graduationYear, setGraduationYear] = useState(() => searchParams.get("graduationYear") ?? "");
  const [difficulty, setDifficulty] = useState(() => searchParams.get("difficulty") ?? "");
  const [page, setPage] = useState(() => parsePage(searchParams.get("page")));
  const [companyReloadKey, setCompanyReloadKey] = useState(0);
  const [entryReloadKey, setEntryReloadKey] = useState(0);
  const latestEntryRequest = useRef(0);

  useEffect(() => {
    const params = new URLSearchParams(searchParamsSnapshot);
    setType(params.get("type") ?? "");
    setRole(params.get("role") ?? "");
    setGraduationYear(params.get("graduationYear") ?? "");
    setDifficulty(params.get("difficulty") ?? "");
    setPage(parsePage(params.get("page")));
  }, [searchParamsSnapshot]);

  useEffect(() => {
    const nextParams = new URLSearchParams();
    if (type) nextParams.set("type", type);
    if (role.trim()) nextParams.set("role", role.trim());
    if (graduationYear) nextParams.set("graduationYear", graduationYear);
    if (difficulty) nextParams.set("difficulty", difficulty);
    if (page > 0) nextParams.set("page", String(page));
    const nextUrl = `${pathname}${nextParams.toString() ? `?${nextParams.toString()}` : ""}`;
    const currentUrl = `${pathname}${searchParamsSnapshot ? `?${searchParamsSnapshot}` : ""}`;
    if (nextUrl !== currentUrl) replace(nextUrl, { scroll: false });
  }, [difficulty, graduationYear, page, pathname, replace, role, searchParamsSnapshot, type]);

  useEffect(() => {
    const controller = new AbortController();
    setCompany({ loading: true, error: null, data: null });
    getCompany(companyId, controller.signal)
      .then((data) => setCompany({ loading: false, error: null, data }))
      .catch((error: unknown) => {
        if (!controller.signal.aborted) setCompany({ loading: false, error: messageFor(error), status: statusFor(error), data: null });
      });
    return () => controller.abort();
  }, [companyId, companyReloadKey]);

  useEffect(() => {
    const requestId = latestEntryRequest.current + 1;
    latestEntryRequest.current = requestId;
    const controller = new AbortController();
    setEntries((current) => ({ ...current, loading: true, error: null }));
    listCompanyPlacementEntries(companyId, {
      type: isEntryType(type) ? type : undefined,
      role: role.trim() || undefined,
      graduationYear: graduationYear ? Number(graduationYear) : undefined,
      difficulty: difficulty ? Number(difficulty) : undefined,
      page,
      size: pageSize
    }, controller.signal)
      .then((data) => {
        if (latestEntryRequest.current === requestId) setEntries({ loading: false, error: null, data });
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted && latestEntryRequest.current === requestId) {
          setEntries({ loading: false, error: messageFor(error), status: statusFor(error), data: null });
        }
      });
    return () => controller.abort();
  }, [companyId, difficulty, entryReloadKey, graduationYear, page, role, type]);

  const hasFilters = useMemo(() => Boolean(type || role.trim() || graduationYear || difficulty), [difficulty, graduationYear, role, type]);

  if (company.loading) return <LoadingState label="Loading company" />;
  if (!Number.isFinite(companyId) || company.error || !company.data) {
    const notFound = !Number.isFinite(companyId) || company.status === 404;
    return (
      <section className="mx-auto max-w-2xl py-12">
        <ErrorState title={notFound ? "Company not found" : "Could not load company"} description={company.error ?? "The requested company could not be loaded."} />
        <div className="mt-6 flex flex-wrap gap-3">
          <Link className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" href="/placement">Back to placement</Link>
          {!notFound ? <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800" onClick={() => setCompanyReloadKey((current) => current + 1)} type="button">Retry</button> : null}
        </div>
      </section>
    );
  }

  function clearFilters() {
    setType("");
    setRole("");
    setGraduationYear("");
    setDifficulty("");
    setPage(0);
  }

  return (
    <div className="space-y-8">
      <header className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm">
        <Link className="text-sm font-semibold text-campushub-teal hover:underline" href="/placement">Back to placement</Link>
        <div className="mt-5 flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
          <div>
            <h1 className="text-3xl font-semibold text-slate-950">{company.data.name}</h1>
            <p className="mt-2 text-slate-600">{company.data.industry ?? "Industry not listed"}</p>
            {company.data.description ? <p className="mt-4 max-w-3xl text-sm leading-6 text-slate-700">{company.data.description}</p> : null}
          </div>
          <div className="flex flex-wrap gap-2">
            {company.data.website ? <a className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800" href={company.data.website} rel="noreferrer" target="_blank">Website</a> : null}
            <Link className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" href={`/placement/new?companyId=${company.data.id}`}>Share entry</Link>
          </div>
        </div>
      </header>

      <section className="space-y-4" aria-labelledby="entries-title">
        <div>
          <h2 id="entries-title" className="text-xl font-semibold text-slate-950">Placement entries</h2>
          <p className="mt-1 text-sm text-slate-600">Approved entries are returned newest first by the backend.</p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm">
          <div className="grid gap-4 lg:grid-cols-[180px_1fr_140px_140px_auto] lg:items-end">
            <EntryTypeSelect includeAll onChange={(value) => { setType(value); setPage(0); }} value={type} />
            <label className="block">
              <span className="text-sm font-medium text-slate-800">Role</span>
              <input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" onChange={(event) => { setRole(event.target.value); setPage(0); }} placeholder="Software Engineer" value={role} />
            </label>
            <label className="block">
              <span className="text-sm font-medium text-slate-800">Graduation year</span>
              <input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" max={2100} min={2000} onChange={(event) => { setGraduationYear(event.target.value); setPage(0); }} placeholder="2026" type="number" value={graduationYear} />
            </label>
            <DifficultySelect includeAll onChange={(value) => { setDifficulty(value); setPage(0); }} value={difficulty} />
            <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800" onClick={clearFilters} type="button">Clear filters</button>
          </div>
        </div>

        {entries.loading ? <LoadingState label="Loading placement entries" /> : null}
        {entries.error ? (
          <div className="space-y-4">
            <ErrorState title={entries.status === 404 ? "Company not found" : "Could not load placement entries"} description={entries.error} />
            <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" onClick={() => setEntryReloadKey((current) => current + 1)} type="button">Retry entries</button>
          </div>
        ) : null}
        {!entries.loading && !entries.error && entries.data?.content.length === 0 ? (
          <EmptyState title={hasFilters ? "No matching placement entries" : "No placement entries yet"} description={hasFilters ? "Try clearing filters or broadening your role search." : "Be the first to share an entry for this company."} />
        ) : null}
        {!entries.loading && !entries.error && entries.data && entries.data.content.length > 0 ? (
          <div className="space-y-4">
            <p className="text-sm text-slate-600" aria-live="polite">Showing {entries.data.content.length} of {entries.data.totalElements} entries</p>
            <div className="grid gap-4">{entries.data.content.map((entry) => <PlacementEntryCard entry={entry} key={entry.id} />)}</div>
            <PaginationControls page={entries.data.page} totalPages={entries.data.totalPages} first={entries.data.first} last={entries.data.last} onPageChange={setPage} label="Placement entry pagination" />
          </div>
        ) : null}
      </section>
    </div>
  );
}

function parsePage(value: string | null): number {
  const parsed = Number(value);
  return Number.isInteger(parsed) && parsed > 0 ? parsed : 0;
}

function isEntryType(value: string): value is PlacementEntryType {
  return value === "OA" || value === "INTERVIEW" || value === "EXPERIENCE";
}

function messageFor(error: unknown): string {
  if (error instanceof ApiClientError) return error.message;
  return error instanceof Error ? error.message : "Unable to load data";
}

function statusFor(error: unknown): number | undefined {
  return error instanceof ApiClientError ? error.status : undefined;
}
