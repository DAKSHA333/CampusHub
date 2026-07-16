"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import type { FormEvent } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { ErrorState } from "@/components/ui/status";
import { createEvent } from "@/lib/api/events";
import { RouteGuard } from "@/lib/auth/route-guard";

export function EventFormClient() {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    try {
      const saved = await createEvent({
        title: String(form.get("title")),
        description: String(form.get("description") ?? ""),
        location: String(form.get("location")),
        startsAt: new Date(String(form.get("startsAt"))).toISOString(),
        endsAt: new Date(String(form.get("endsAt"))).toISOString(),
        capacity: form.get("capacity") ? Number(form.get("capacity")) : undefined
      });
      router.push(`/events/${saved.id}`);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unable to save event");
    }
  }

  return (
    <RouteGuard>
      <PageHeader title="Create Event" description="Publish a campus event and collect RSVPs." />
      {error ? <ErrorState title="Could not save event" description={error} /> : null}
      <form className="grid max-w-2xl gap-4 rounded-lg border border-slate-200 bg-white p-5 shadow-sm" onSubmit={submit}>
        {["title", "description", "location", "startsAt", "endsAt", "capacity"].map((field) => (
          <label className="block" key={field}><span className="text-sm font-medium text-slate-800">{field}</span><input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" name={field} required={!["description", "capacity"].includes(field)} type={["startsAt", "endsAt"].includes(field) ? "datetime-local" : "text"} /></label>
        ))}
        <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" type="submit">Save event</button>
      </form>
    </RouteGuard>
  );
}
