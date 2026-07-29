"use client";

import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useCallback, useEffect, useRef, useState } from "react";
import type React from "react";
import { listCourses, listProfessors } from "@/lib/api/academics";
import { useDebouncedValue } from "@/lib/use-debounced-value";
import { CourseCard, PaginationControls, ProfessorCard } from "@/features/academics/components";
import { EmptyState, ErrorState, SkeletonGrid } from "@/components/ui/status";
import type { PageResponse } from "@/types/api";
import type { Course, Professor } from "@/types/academics";

const defaultPageSize = 20;
const maxPageSize = 100;
const pageSizeOptions = [20, 50, 100];
const departmentOptions = [
  "Computer Engineering",
  "Information Technology",
  "Electronics and Communication",
  "Mechanical Engineering",
  "Civil Engineering",
  "Electrical Engineering"
];

type CatalogKind = "professors" | "courses";

type CatalogState<T> = {
  loading: boolean;
  error: string | null;
  page: PageResponse<T> | null;
};

export function ProfessorCatalogClient() {
  const fetchPage = useCallback((params: { page: number; size: number; department?: string; name?: string }, signal: AbortSignal) => {
    return listProfessors(params, signal);
  }, []);

  return (
    <CatalogClient<Professor>
      kind="professors"
      title="Professor catalog"
      searchLabel="Search by professor name"
      searchParam="name"
      searchPlaceholder="Try a professor name"
      fetchPage={fetchPage}
      renderItem={(professor) => <ProfessorCard professor={professor} />}
    />
  );
}

export function CourseCatalogClient() {
  const fetchPage = useCallback((params: { page: number; size: number; department?: string; search?: string }, signal: AbortSignal) => {
    return listCourses(params, signal);
  }, []);

  return (
    <CatalogClient<Course>
      kind="courses"
      title="Course catalog"
      searchLabel="Search by course code or title"
      searchParam="search"
      searchPlaceholder="Try CS101 or Data Structures"
      fetchPage={fetchPage}
      renderItem={(course) => <CourseCard course={course} />}
    />
  );
}

function CatalogClient<T>({
  kind,
  title,
  searchLabel,
  searchParam,
  searchPlaceholder,
  fetchPage,
  renderItem
}: {
  kind: CatalogKind;
  title: string;
  searchLabel: string;
  searchParam: "name" | "search";
  searchPlaceholder: string;
  fetchPage: (params: { page: number; size: number; department?: string; name?: string; search?: string }, signal: AbortSignal) => Promise<PageResponse<T>>;
  renderItem: (item: T) => React.ReactNode;
}) {
  const { replace } = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const searchParamsSnapshot = searchParams.toString();
  const [search, setSearch] = useState(() => searchParams.get(searchParam) ?? "");
  const [department, setDepartment] = useState(() => searchParams.get("department") ?? "");
  const [page, setPage] = useState(() => parsePage(searchParams.get("page")));
  const [size, setSize] = useState(() => parseSize(searchParams.get("size")));
  const [reloadKey, setReloadKey] = useState(0);
  const debouncedSearch = useDebouncedValue(search, 350);
  const latestRequest = useRef(0);
  const [state, setState] = useState<CatalogState<T>>({ loading: true, error: null, page: null });

  useEffect(() => {
    const params = new URLSearchParams(searchParamsSnapshot);
    setSearch(params.get(searchParam) ?? "");
    setDepartment(params.get("department") ?? "");
    setPage(parsePage(params.get("page")));
    setSize(parseSize(params.get("size")));
  }, [searchParam, searchParamsSnapshot]);

  useEffect(() => {
    const nextParams = new URLSearchParams();
    const normalizedSearch = debouncedSearch.trim();
    const normalizedDepartment = department.trim();
    if (normalizedSearch) {
      nextParams.set(searchParam, normalizedSearch);
    }
    if (normalizedDepartment) {
      nextParams.set("department", normalizedDepartment);
    }
    if (page > 0) {
      nextParams.set("page", String(page));
    }
    if (size !== defaultPageSize) {
      nextParams.set("size", String(size));
    }
    const nextUrl = `${pathname}${nextParams.toString() ? `?${nextParams.toString()}` : ""}`;
    const currentUrl = `${pathname}${searchParamsSnapshot ? `?${searchParamsSnapshot}` : ""}`;
    if (nextUrl !== currentUrl) {
      replace(nextUrl, { scroll: false });
    }
  }, [debouncedSearch, department, page, pathname, replace, searchParam, searchParamsSnapshot, size]);

  useEffect(() => {
    const requestId = latestRequest.current + 1;
    latestRequest.current = requestId;
    const controller = new AbortController();
    setState((current) => ({ ...current, loading: true, error: null }));

    const params = {
      page,
      size,
      department: department.trim() || undefined,
      [searchParam]: debouncedSearch.trim() || undefined
    };

    fetchPage(params, controller.signal)
      .then((result) => {
        if (latestRequest.current === requestId) {
          setState({ loading: false, error: null, page: result });
        }
      })
      .catch((error: unknown) => {
        if (controller.signal.aborted || latestRequest.current !== requestId) {
          return;
        }
        setState({ loading: false, error: error instanceof Error ? error.message : "Unable to load catalog", page: null });
      });

    return () => controller.abort();
  }, [debouncedSearch, department, fetchPage, page, reloadKey, searchParam, size]);

  function updateSearch(value: string) {
    setSearch(value);
    setPage(0);
  }

  function updateDepartment(value: string) {
    setDepartment(value);
    setPage(0);
  }

  function updateSize(value: string) {
    setSize(parseSize(value));
    setPage(0);
  }

  function clearFilters() {
    setSearch("");
    setDepartment("");
    setPage(0);
  }

  const hasFilters = Boolean(debouncedSearch.trim() || department.trim());

  return (
    <section className="space-y-6" aria-labelledby={`${kind}-heading`}>
      <div className="rounded-[28px] border border-slate-200/90 bg-white/80 p-5 shadow-[0_14px_42px_rgba(42,64,95,0.09)] backdrop-blur">
        <div className="grid gap-4 md:grid-cols-[1fr_260px_140px_auto] md:items-end">
          <label className="block">
            <span className="text-sm font-semibold text-[#172033]">{searchLabel}</span>
            <input
              className="mt-2 w-full rounded-2xl border border-slate-200 px-4 py-3 text-sm shadow-[0_10px_24px_rgba(42,64,95,0.06)] focus:border-campushub-teal focus:outline-none focus:ring-2 focus:ring-campushub-teal/20"
              onChange={(event) => updateSearch(event.target.value)}
              placeholder={searchPlaceholder}
              value={search}
            />
          </label>
          <label className="block">
            <span className="text-sm font-semibold text-[#172033]">Department</span>
            <select
              className="mt-2 w-full rounded-2xl border border-slate-200 bg-white/90 px-4 py-3 text-sm shadow-[0_10px_24px_rgba(42,64,95,0.06)] focus:border-campushub-teal focus:outline-none focus:ring-2 focus:ring-campushub-teal/20"
              onChange={(event) => updateDepartment(event.target.value)}
              value={department}
            >
              <option value="">All departments</option>
              {departmentOptions.map((option) => <option key={option} value={option}>{option}</option>)}
            </select>
          </label>
          <label className="block">
            <span className="text-sm font-semibold text-[#172033]">Page size</span>
            <select
              className="mt-2 w-full rounded-2xl border border-slate-200 bg-white/90 px-4 py-3 text-sm shadow-[0_10px_24px_rgba(42,64,95,0.06)] focus:border-campushub-teal focus:outline-none focus:ring-2 focus:ring-campushub-teal/20"
              onChange={(event) => updateSize(event.target.value)}
              value={size}
            >
              {pageSizeOptions.map((option) => <option key={option} value={option}>{option}</option>)}
            </select>
          </label>
          <button
            className="rounded-full border border-slate-200 bg-white/90 px-5 py-3 text-sm font-semibold text-[#172033] shadow-[0_10px_24px_rgba(42,64,95,0.08)] hover:-translate-y-0.5 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
            onClick={clearFilters}
            type="button"
          >
            Clear filters
          </button>
        </div>
      </div>

      {state.loading ? <SkeletonGrid count={4} columns="md:grid-cols-2" /> : null}
      {state.error ? (
        <div className="space-y-4">
          <ErrorState title={`Could not load ${title.toLowerCase()}`} description={state.error} />
          <button
            className="rounded-full bg-[#172033] px-5 py-3 text-sm font-bold text-white shadow-[0_14px_34px_rgba(23,32,51,0.18)] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
            onClick={() => setReloadKey((current) => current + 1)}
            type="button"
          >
            Retry
          </button>
        </div>
      ) : null}
      {!state.loading && !state.error && state.page?.content.length === 0 ? (
        <EmptyState
          title={hasFilters ? `No matching ${kind}` : `No ${kind} available`}
          description={hasFilters ? "Try clearing filters or using a broader search." : "The backend returned an empty catalog page."}
          action={hasFilters ? (
            <button className="rounded-full bg-[#172033] px-5 py-3 text-sm font-bold text-white" onClick={clearFilters} type="button">Clear filters</button>
          ) : null}
        />
      ) : null}
      {!state.loading && !state.error && state.page && state.page.content.length > 0 ? (
        <div className="space-y-4">
          <p className="text-sm text-[#66758A]" aria-live="polite">
            Showing {state.page.content.length} of {state.page.totalElements} results
          </p>
          <div className="grid gap-4">{state.page.content.map((item, index) => <div key={itemKey(item, index)}>{renderItem(item)}</div>)}</div>
          <PaginationControls
            page={state.page.page}
            totalPages={state.page.totalPages}
            first={state.page.first}
            last={state.page.last}
            onPageChange={setPage}
            label={`${title} pagination`}
          />
        </div>
      ) : null}
    </section>
  );
}

function parsePage(value: string | null): number {
  const parsed = Number(value);
  return Number.isInteger(parsed) && parsed > 0 ? parsed : 0;
}

function parseSize(value: string | null): number {
  const parsed = Number(value);
  if (!Number.isInteger(parsed) || parsed < 1) {
    return defaultPageSize;
  }
  return Math.min(parsed, maxPageSize);
}

function itemKey(item: unknown, fallback: number): string | number {
  return typeof item === "object" && item !== null && "id" in item ? String((item as { id: number }).id) : fallback;
}
