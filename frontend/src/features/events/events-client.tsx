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
        <label className="block sm:min-w-80"><span className="text-sm font-semibold text-[#172033]">Search events</span><input className="mt-2 w-full rounded-2xl border border-slate-200 px-4 py-3 text-sm shadow-[0_10px_24px_rgba(42,64,95,0.06)]" onChange={(event) => { setSearch(event.target.value); setPage(0); }} value={search} /></label>
        <Link className="rounded-full bg-[#172033] px-5 py-3 text-center text-sm font-bold text-white shadow-[0_14px_34px_rgba(23,32,51,0.18)] hover:-translate-y-0.5" href="/events/new">Create event</Link>
      </div>
      {state.loading ? <SkeletonGrid count={4} columns="md:grid-cols-2" /> : null}
      {state.error ? <ErrorState title="Could not load events" description={state.error} /> : null}
      {!state.loading && !state.error && state.data?.content.length === 0 ? (
        <EmptyState
          title="No events found"
          description="Try a different search or create the first event."
          action={<Link className="rounded-full bg-[#172033] px-5 py-3 text-sm font-bold text-white" href="/events/new">Create event</Link>}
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
    <article className="rounded-[28px] border border-slate-200/90 bg-white/80 p-5 shadow-[0_14px_42px_rgba(42,64,95,0.09)] backdrop-blur transition hover:-translate-y-1 hover:shadow-[0_24px_60px_rgba(42,64,95,0.13)]">
      <div className="flex items-start justify-between gap-3">
        <div className="flex gap-4">
          <span className="grid size-11 shrink-0 place-items-center rounded-2xl bg-[#FFF7ED] text-sm font-bold text-[#F5B85B]">EV</span>
          <h2 className="text-lg font-bold text-[#172033]"><Link className="hover:text-[#5B7CFA]" href={`/events/${event.id}`}>{event.title}</Link></h2>
        </div>
        <StatusBadge tone={event.status === "SCHEDULED" ? "success" : event.status === "CANCELLED" ? "danger" : "neutral"}>{event.status}</StatusBadge>
      </div>
      <p className="mt-2 text-sm text-[#66758A]">{event.location}</p>
      <time className="mt-3 block text-sm font-semibold text-[#172033]" dateTime={event.startsAt}>{new Intl.DateTimeFormat("en", { dateStyle: "medium", timeStyle: "short" }).format(new Date(event.startsAt))}</time>
      <p className="mt-3 text-sm text-[#66758A]">{event.rsvpCount} going{event.remainingCapacity !== null ? `, ${event.remainingCapacity} spots left` : ""}</p>
    </article>
  );
}
