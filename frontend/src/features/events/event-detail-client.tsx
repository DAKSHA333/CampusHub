"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { ErrorState, LoadingState } from "@/components/ui/status";
import { cancelEventRsvp, getEvent, rsvpEvent } from "@/lib/api/events";
import { useAuth } from "@/lib/auth/auth-context";
import type { EventItem } from "@/types/release1";

export function EventDetailClient({ eventId }: { eventId: number }) {
  const auth = useAuth();
  const [event, setEvent] = useState<EventItem | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const controller = new AbortController();
    getEvent(eventId, auth.status === "authenticated", controller.signal)
      .then(setEvent)
      .catch((err: unknown) => setError(err instanceof Error ? err.message : "Unable to load event"));
    return () => controller.abort();
  }, [auth.status, eventId]);

  async function toggleRsvp() {
    setEvent(event?.currentUserRsvpStatus === "GOING" ? await cancelEventRsvp(eventId) : await rsvpEvent(eventId));
  }

  if (error) return <ErrorState title="Could not load event" description={error} />;
  if (!event) return <LoadingState label="Loading event" />;

  return (
    <div className="space-y-6">
      <PageHeader title={event.title} description={event.description ?? "Campus event details."} eyebrow={event.status} />
      <article className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
        <dl className="grid gap-4 text-sm text-slate-600 sm:grid-cols-3">
          <div><dt className="font-medium text-slate-950">When</dt><dd>{new Intl.DateTimeFormat("en", { dateStyle: "medium", timeStyle: "short" }).format(new Date(event.startsAt))}</dd></div>
          <div><dt className="font-medium text-slate-950">Where</dt><dd>{event.location}</dd></div>
          <div><dt className="font-medium text-slate-950">RSVPs</dt><dd>{event.rsvpCount}</dd></div>
        </dl>
        <div className="mt-5">
          {auth.status === "authenticated" ? <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" onClick={toggleRsvp} type="button">{event.currentUserRsvpStatus === "GOING" ? "Cancel RSVP" : "RSVP"}</button> : <Link className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" href="/login">Sign in to RSVP</Link>}
        </div>
      </article>
    </div>
  );
}
