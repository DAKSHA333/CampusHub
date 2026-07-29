"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState, ErrorState, SkeletonGrid, StatusBadge } from "@/components/ui/status";
import { PaginationControls } from "@/features/academics/components";
import { listEvents } from "@/lib/api/events";
import type { PageResponse } from "@/types/api";
import type { EventItem } from "@/types/release1";

export function EventsClient() {
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [state, setState] = useState<{ loading: boolean; error: string | null; data: PageResponse<EventItem> | null }>({ loading: true, error: null, data: null });

  useEffect(() => {
    const controller = new AbortController();
    setState((current) => ({ ...current, loading: true, error: null }));
    listEvents({ search, page, size: 12 }, controller.signal)
      .then((data) => setState({ loading: false, error: null, data }))
      .catch((error: unknown) => !controller.signal.aborted && setState({ loading: false, error: error instanceof Error ? error.message : "Unable to load events", data: null }));
    return () => controller.abort();
  }, [page, search]);

  return (
    <div className="space-y-6">
      <PageHeader title="Events" description="Discover campus events, RSVP, and manage your organized events." />
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <label className="block sm:min-w-80"><span className="text-sm font-medium text-slate-800">Search events</span><input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" onChange={(event) => { setSearch(event.target.value); setPage(0); }} value={search} /></label>
        <Link className="rounded-md bg-slate-950 px-4 py-2 text-center text-sm font-semibold text-white" href="/events/new">Create event</Link>
      </div>
      {state.loading ? <SkeletonGrid count={4} columns="md:grid-cols-2" /> : null}
      {state.error ? <ErrorState title="Could not load events" description={state.error} /> : null}
      {!state.loading && !state.error && state.data?.content.length === 0 ? (
        <EmptyState
          title="No events found"
          description="Try a different search or create the first event."
          action={<Link className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" href="/events/new">Create event</Link>}
        />
      ) : null}
      {state.data && state.data.content.length > 0 ? (
        <section className="space-y-4">
          <div className="grid gap-4 md:grid-cols-2">
            {state.data.content.map((event) => <EventCard event={event} key={event.id} />)}
          </div>
          <PaginationControls page={state.data.page} totalPages={state.data.totalPages} first={state.data.first} last={state.data.last} onPageChange={setPage} label="Events pagination" />
        </section>
      ) : null}
    </div>
  );
}

export function EventCard({ event }: { event: EventItem }) {
  return (
    <article className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm transition hover:border-campushub-teal/40 hover:shadow-md">
      <div className="flex items-start justify-between gap-3">
        <div className="flex gap-4">
          <span className="grid size-11 shrink-0 place-items-center rounded-lg bg-amber-50 text-sm font-bold text-amber-700">EV</span>
          <h2 className="text-lg font-semibold text-slate-950"><Link className="hover:text-campushub-teal" href={`/events/${event.id}`}>{event.title}</Link></h2>
        </div>
        <StatusBadge tone={event.status === "SCHEDULED" ? "success" : event.status === "CANCELLED" ? "danger" : "neutral"}>{event.status}</StatusBadge>
      </div>
      <p className="mt-2 text-sm text-slate-600">{event.location}</p>
      <time className="mt-3 block text-sm font-medium text-slate-950" dateTime={event.startsAt}>{new Intl.DateTimeFormat("en", { dateStyle: "medium", timeStyle: "short" }).format(new Date(event.startsAt))}</time>
      <p className="mt-3 text-sm text-slate-600">{event.rsvpCount} going{event.remainingCapacity !== null ? `, ${event.remainingCapacity} spots left` : ""}</p>
    </article>
  );
}
