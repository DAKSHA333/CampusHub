"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState, ErrorState, SkeletonGrid, StatusBadge } from "@/components/ui/status";
import { PaginationControls } from "@/features/academics/components";
import { listNotes } from "@/lib/api/notes";
import type { PageResponse } from "@/types/api";
import type { Note } from "@/types/release1";

export function NotesClient() {
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [state, setState] = useState<{ loading: boolean; error: string | null; data: PageResponse<Note> | null }>({ loading: true, error: null, data: null });

  useEffect(() => {
    const controller = new AbortController();
    setState((current) => ({ ...current, loading: true, error: null }));
    listNotes({ search, page, size: 12 }, controller.signal)
      .then((data) => setState({ loading: false, error: null, data }))
      .catch((error: unknown) => !controller.signal.aborted && setState({ loading: false, error: error instanceof Error ? error.message : "Unable to load notes", data: null }));
    return () => controller.abort();
  }, [page, search]);

  return (
    <div className="space-y-6">
      <PageHeader title="Notes Repository" description="Browse student-shared study material, metadata, ratings, and download links." />
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <label className="block sm:min-w-80">
          <span className="text-sm font-semibold text-[#172033]">Search notes</span>
          <input className="mt-2 w-full rounded-2xl border border-slate-200 px-4 py-3 text-sm shadow-[0_10px_24px_rgba(42,64,95,0.06)]" onChange={(event) => { setSearch(event.target.value); setPage(0); }} placeholder="Operating systems" value={search} />
        </label>
        <Link className="rounded-full bg-[#172033] px-5 py-3 text-center text-sm font-bold text-white shadow-[0_14px_34px_rgba(23,32,51,0.18)] hover:-translate-y-0.5" href="/notes/new">Upload note</Link>
      </div>
      {state.loading ? <SkeletonGrid count={4} columns="md:grid-cols-2" /> : null}
      {state.error ? <ErrorState title="Could not load notes" description={state.error} /> : null}
      {!state.loading && !state.error && state.data?.content.length === 0 ? (
        <EmptyState
          title="No notes found"
          description="Try a different search or upload the first note."
          action={<Link className="rounded-full bg-[#172033] px-5 py-3 text-sm font-bold text-white" href="/notes/new">Upload note</Link>}
        />
      ) : null}
      {state.data && state.data.content.length > 0 ? (
        <section className="space-y-4">
          <div className="grid gap-4 md:grid-cols-2">
            {state.data.content.map((note) => (
              <article className="rounded-[28px] border border-slate-200/90 bg-white/80 p-5 shadow-[0_14px_42px_rgba(42,64,95,0.09)] backdrop-blur transition hover:-translate-y-1 hover:shadow-[0_24px_60px_rgba(42,64,95,0.13)]" key={note.id}>
                <div className="flex items-start justify-between gap-3">
                  <div className="flex gap-4">
                    <span className="grid size-11 shrink-0 place-items-center rounded-2xl bg-[#E9F8FB] text-sm font-bold text-[#426178]">NT</span>
                    <div>
                      <p className="text-xs font-semibold uppercase text-[#5B7CFA]">{note.courseCode}</p>
                      <h2 className="mt-1 text-lg font-bold text-[#172033]"><Link className="hover:text-[#5B7CFA]" href={`/notes/${note.id}`}>{note.title}</Link></h2>
                    </div>
                  </div>
                  <StatusBadge tone={note.status === "ACTIVE" ? "success" : "neutral"}>{note.status}</StatusBadge>
                </div>
                <p className="mt-2 line-clamp-2 text-sm text-[#66758A]">{note.description ?? "No description provided."}</p>
                <dl className="mt-4 grid gap-2 text-sm text-[#66758A] sm:grid-cols-3">
                  <div><dt className="font-medium text-[#172033]">Rating</dt><dd>{Number(note.averageRating).toFixed(1)} ({note.ratingCount})</dd></div>
                  <div><dt className="font-medium text-[#172033]">Downloads</dt><dd>{note.downloadCount}</dd></div>
                  <div><dt className="font-medium text-[#172033]">Type</dt><dd>{note.fileType}</dd></div>
                </dl>
              </article>
            ))}
          </div>
          <PaginationControls page={state.data.page} totalPages={state.data.totalPages} first={state.data.first} last={state.data.last} onPageChange={setPage} label="Notes pagination" />
        </section>
      ) : null}
    </div>
  );
}
