"use client";

import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useEffect, useMemo, useRef, useState } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState, ErrorState, LoadingState } from "@/components/ui/status";
import { PaginationControls } from "@/features/academics/components";
import { AdminBadge, AdminLink, adminRoles, adminSorts, adminStatuses, formatDateTime } from "@/features/admin/components";
import { listAdminUsers } from "@/lib/api/admin-users";
import { useAuth } from "@/lib/auth/auth-context";
import { useDebouncedValue } from "@/lib/use-debounced-value";
import { ApiClientError } from "@/types/api";
import type { PageResponse } from "@/types/api";
import type { AdminUser, AdminUserSort, AdminUserStatus } from "@/types/admin";
import type { UserRole } from "@/types/auth";

const defaultSize = 20;
const maxSize = 100;

type UserDirectoryState = {
  loading: boolean;
  error: string | null;
  status?: number;
  page: PageResponse<AdminUser> | null;
};

export function AdminUsersClient() {
  const auth = useAuth();
  const authRef = useRef(auth);
  const { replace } = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const searchParamsSnapshot = searchParams.toString();
  const currentPathValue = `${pathname}${searchParamsSnapshot ? `?${searchParamsSnapshot}` : ""}`;
  const [search, setSearch] = useState(() => searchParams.get("search") ?? "");
  const [role, setRole] = useState(() => searchParams.get("role") ?? "");
  const [status, setStatus] = useState(() => searchParams.get("status") ?? "");
  const [sort, setSort] = useState(() => parseSort(searchParams.get("sort")));
  const [page, setPage] = useState(() => parsePage(searchParams.get("page")));
  const [size, setSize] = useState(() => parseSize(searchParams.get("size")));
  const [reloadKey, setReloadKey] = useState(0);
  const debouncedSearch = useDebouncedValue(search, 350);
  const latestRequest = useRef(0);
  const [state, setState] = useState<UserDirectoryState>({ loading: true, error: null, page: null });

  useEffect(() => {
    authRef.current = auth;
  }, [auth]);

  useEffect(() => {
    const params = new URLSearchParams(searchParamsSnapshot);
    setSearch(params.get("search") ?? "");
    setRole(params.get("role") ?? "");
    setStatus(params.get("status") ?? "");
    setSort(parseSort(params.get("sort")));
    setPage(parsePage(params.get("page")));
    setSize(parseSize(params.get("size")));
  }, [searchParamsSnapshot]);

  useEffect(() => {
    const params = new URLSearchParams();
    if (debouncedSearch.trim()) params.set("search", debouncedSearch.trim());
    if (role) params.set("role", role);
    if (status) params.set("status", status);
    if (sort !== "createdAt,desc") params.set("sort", sort);
    if (page > 0) params.set("page", String(page));
    if (size !== defaultSize) params.set("size", String(size));
    const nextUrl = `${pathname}${params.toString() ? `?${params.toString()}` : ""}`;
    const currentUrl = `${pathname}${searchParamsSnapshot ? `?${searchParamsSnapshot}` : ""}`;
    if (nextUrl !== currentUrl) replace(nextUrl, { scroll: false });
  }, [debouncedSearch, page, pathname, replace, role, searchParamsSnapshot, size, sort, status]);

  useEffect(() => {
    const requestId = latestRequest.current + 1;
    latestRequest.current = requestId;
    const controller = new AbortController();
    setState((current) => ({ ...current, loading: true, error: null }));
    listAdminUsers({
      role: isRole(role) ? role : undefined,
      status: isStatus(status) ? status : undefined,
      search: debouncedSearch.trim() || undefined,
      sort,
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
  }, [currentPathValue, debouncedSearch, page, reloadKey, replace, role, size, sort, status]);

  const hasFilters = useMemo(() => Boolean(debouncedSearch.trim() || role || status || sort !== "createdAt,desc"), [debouncedSearch, role, sort, status]);

  function clearFilters() {
    setSearch("");
    setRole("");
    setStatus("");
    setSort("createdAt,desc");
    setPage(0);
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Admin" description="Manage CampusHub accounts using backend-protected ADMIN endpoints." />
      <section className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm" aria-label="User directory filters">
        <div className="grid gap-4 lg:grid-cols-[1fr_160px_160px_180px_140px_auto] lg:items-end">
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Search users</span>
            <input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" onChange={(event) => { setSearch(event.target.value); setPage(0); }} placeholder="Name or email" value={search} />
          </label>
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Role</span>
            <select className="mt-2 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm" onChange={(event) => { setRole(event.target.value); setPage(0); }} value={role}>
              <option value="">All roles</option>
              {adminRoles.map((value) => <option key={value} value={value}>{value}</option>)}
            </select>
          </label>
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Status</span>
            <select className="mt-2 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm" onChange={(event) => { setStatus(event.target.value); setPage(0); }} value={status}>
              <option value="">All statuses</option>
              {adminStatuses.map((value) => <option key={value} value={value}>{value}</option>)}
            </select>
          </label>
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Sort</span>
            <select className="mt-2 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm" onChange={(event) => { setSort(parseSort(event.target.value)); setPage(0); }} value={sort}>
              {adminSorts.map((value) => <option key={value} value={value}>{value}</option>)}
            </select>
          </label>
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Page size</span>
            <select className="mt-2 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm" onChange={(event) => { setSize(parseSize(event.target.value)); setPage(0); }} value={size}>
              {[20, 50, 100].map((value) => <option key={value} value={value}>{value}</option>)}
            </select>
          </label>
          <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800" onClick={clearFilters} type="button">Clear filters</button>
        </div>
      </section>

      {state.loading ? <LoadingState label="Loading users" /> : null}
      {state.error ? (
        <div className="space-y-4">
          <ErrorState title={state.status === 403 ? "Access denied by backend" : "Could not load users"} description={state.error} />
          <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" onClick={() => setReloadKey((current) => current + 1)} type="button">Retry</button>
        </div>
      ) : null}
      {!state.loading && !state.error && state.page?.content.length === 0 ? (
        <EmptyState title={hasFilters ? "No users match these filters" : "No users found"} description={hasFilters ? "Try clearing filters or broadening the search." : "The backend returned an empty user directory."} />
      ) : null}
      {!state.loading && !state.error && state.page && state.page.content.length > 0 ? (
        <section className="space-y-4" aria-label="User directory results">
          <p className="text-sm text-slate-600" aria-live="polite">Showing {state.page.content.length} of {state.page.totalElements} users</p>
          <div className="grid gap-4">
            {state.page.content.map((user) => (
              <article className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm" key={user.userId}>
                <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                  <div>
                    <h2 className="text-lg font-semibold text-slate-950"><AdminLink href={`/admin/users/${user.userId}?returnTo=${encodeURIComponent(currentPathValue)}`}>{user.fullName}</AdminLink></h2>
                    <p className="mt-1 text-sm text-slate-600">{user.email} - joined {formatDateTime(user.createdAt)}</p>
                  </div>
                  <div className="flex flex-wrap gap-2"><AdminBadge value={user.role} /><AdminBadge value={user.status} /></div>
                </div>
              </article>
            ))}
          </div>
          <PaginationControls page={state.page.page} totalPages={state.page.totalPages} first={state.page.first} last={state.page.last} onPageChange={setPage} label="User directory pagination" />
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

function parseSort(value: string | null): AdminUserSort {
  return adminSorts.includes(value as AdminUserSort) ? value as AdminUserSort : "createdAt,desc";
}

function isRole(value: string): value is UserRole {
  return adminRoles.includes(value as UserRole);
}

function isStatus(value: string): value is AdminUserStatus {
  return adminStatuses.includes(value as AdminUserStatus);
}

function messageFor(error: unknown): string {
  if (error instanceof ApiClientError) return error.message;
  return error instanceof Error ? error.message : "Unable to load data";
}

function statusFor(error: unknown): number | undefined {
  return error instanceof ApiClientError ? error.status : undefined;
}
