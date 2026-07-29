"use client";

import Link from "next/link";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState, ErrorState, SkeletonGrid } from "@/components/ui/status";
import { PaginationControls } from "@/features/academics/components";
import { CompanyCard } from "@/features/placement/components";
import { listCompanies } from "@/lib/api/placement";
import { useDebouncedValue } from "@/lib/use-debounced-value";
import type { PageResponse } from "@/types/api";
import type { Company } from "@/types/placement";

const defaultSize = 20;
const maxSize = 100;

type State = {
  loading: boolean;
  error: string | null;
  page: PageResponse<Company> | null;
};

export function PlacementHubClient() {
  const { replace } = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const searchParamsSnapshot = searchParams.toString();
  const [search, setSearch] = useState(() => searchParams.get("search") ?? "");
  const [page, setPage] = useState(() => parsePage(searchParams.get("page")));
  const [size, setSize] = useState(() => parseSize(searchParams.get("size")));
  const [reloadKey, setReloadKey] = useState(0);
  const debouncedSearch = useDebouncedValue(search, 350);
  const latestRequest = useRef(0);
  const [state, setState] = useState<State>({ loading: true, error: null, page: null });

  useEffect(() => {
    const params = new URLSearchParams(searchParamsSnapshot);
    setSearch(params.get("search") ?? "");
    setPage(parsePage(params.get("page")));
    setSize(parseSize(params.get("size")));
  }, [searchParamsSnapshot]);

  useEffect(() => {
    const nextParams = new URLSearchParams();
    if (debouncedSearch.trim()) nextParams.set("search", debouncedSearch.trim());
    if (page > 0) nextParams.set("page", String(page));
    if (size !== defaultSize) nextParams.set("size", String(size));
    const nextUrl = `${pathname}${nextParams.toString() ? `?${nextParams.toString()}` : ""}`;
    const currentUrl = `${pathname}${searchParamsSnapshot ? `?${searchParamsSnapshot}` : ""}`;
    if (nextUrl !== currentUrl) replace(nextUrl, { scroll: false });
  }, [debouncedSearch, page, pathname, replace, searchParamsSnapshot, size]);

  useEffect(() => {
    const requestId = latestRequest.current + 1;
    latestRequest.current = requestId;
    const controller = new AbortController();
    setState((current) => ({ ...current, loading: true, error: null }));
    listCompanies({ search: debouncedSearch, page, size }, controller.signal)
      .then((result) => {
        if (latestRequest.current === requestId) setState({ loading: false, error: null, page: result });
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted && latestRequest.current === requestId) {
          setState({ loading: false, error: error instanceof Error ? error.message : "Unable to load companies", page: null });
        }
      });
    return () => controller.abort();
  }, [debouncedSearch, page, reloadKey, size]);

  const hasFilters = Boolean(debouncedSearch.trim());

  return (
    <div className="space-y-6">
      <PageHeader title="Placement Hub" description="Browse companies and student-contributed placement preparation entries." />
      <div className="flex justify-end">
        <Link className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href="/placement/new">
          Share placement entry
        </Link>
      </div>

      <section className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm" aria-label="Company filters">
        <div className="grid gap-4 sm:grid-cols-[1fr_140px_auto] sm:items-end">
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Search companies</span>
            <input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-campushub-teal focus:outline-none focus:ring-2 focus:ring-campushub-teal/20" onChange={(event) => { setSearch(event.target.value); setPage(0); }} placeholder="Try Infosys or Google" value={search} />
          </label>
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Page size</span>
            <select className="mt-2 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm" onChange={(event) => { setSize(parseSize(event.target.value)); setPage(0); }} value={size}>
              {[20, 50, 100].map((option) => <option key={option} value={option}>{option}</option>)}
            </select>
          </label>
          <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800" onClick={() => { setSearch(""); setPage(0); }} type="button">
            Clear filters
          </button>
        </div>
      </section>

      {state.loading ? <SkeletonGrid count={4} columns="md:grid-cols-2" /> : null}
      {state.error ? (
        <div className="space-y-4">
          <ErrorState title="Could not load companies" description={state.error} />
          <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" onClick={() => setReloadKey((current) => current + 1)} type="button">Retry</button>
        </div>
      ) : null}
      {!state.loading && !state.error && state.page?.content.length === 0 ? (
        <EmptyState
          title={hasFilters ? "No matching companies" : "No companies available"}
          description={hasFilters ? "Try a broader company name search." : "The backend returned an empty company directory."}
          action={hasFilters ? (
            <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" onClick={() => { setSearch(""); setPage(0); }} type="button">Clear filters</button>
          ) : (
            <Link className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" href="/placement/new">Share placement entry</Link>
          )}
        />
      ) : null}
      {!state.loading && !state.error && state.page && state.page.content.length > 0 ? (
        <section className="space-y-4" aria-label="Company results">
          <p className="text-sm text-slate-600" aria-live="polite">Showing {state.page.content.length} of {state.page.totalElements} companies, sorted alphabetically.</p>
          <div className="grid gap-4">{state.page.content.map((company) => <CompanyCard company={company} key={company.id} />)}</div>
          <PaginationControls page={state.page.page} totalPages={state.page.totalPages} first={state.page.first} last={state.page.last} onPageChange={setPage} label="Company pagination" />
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
