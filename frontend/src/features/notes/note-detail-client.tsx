"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { ErrorState, LoadingState } from "@/components/ui/status";
import { downloadNote, getNote, rateNote } from "@/lib/api/notes";
import { useAuth } from "@/lib/auth/auth-context";
import type { Note } from "@/types/release1";

export function NoteDetailClient({ noteId }: { noteId: number }) {
  const auth = useAuth();
  const [note, setNote] = useState<Note | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const controller = new AbortController();
    getNote(noteId, controller.signal).then(setNote).catch((err: unknown) => setError(err instanceof Error ? err.message : "Unable to load note"));
    return () => controller.abort();
  }, [noteId]);

  async function handleDownload() {
    const result = await downloadNote(noteId);
    window.open(result.fileUrl, "_blank", "noopener,noreferrer");
    setNote((current) => current ? { ...current, downloadCount: result.downloadCount } : current);
  }

  async function handleRate(rating: number) {
    setNote(await rateNote(noteId, rating));
  }

  if (error) return <ErrorState title="Could not load note" description={error} />;
  if (!note) return <LoadingState label="Loading note" />;

  return (
    <div className="space-y-6">
      <PageHeader title={note.title} description={note.description ?? "Student-shared study material."} eyebrow={note.courseTitle} />
      <article className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
        <dl className="grid gap-4 text-sm text-slate-600 sm:grid-cols-3">
          <div><dt className="font-medium text-slate-950">Uploaded by</dt><dd>{note.uploaderName}</dd></div>
          <div><dt className="font-medium text-slate-950">File</dt><dd>{note.originalFileName}</dd></div>
          <div><dt className="font-medium text-slate-950">Downloads</dt><dd>{note.downloadCount}</dd></div>
        </dl>
        <div className="mt-5 flex flex-wrap gap-3">
          {auth.status === "authenticated" ? <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" onClick={handleDownload} type="button">Download</button> : <Link className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" href="/login">Sign in to download</Link>}
          {[1, 2, 3, 4, 5].map((rating) => <button className="rounded-md border border-slate-300 px-3 py-2 text-sm" disabled={auth.status !== "authenticated"} key={rating} onClick={() => handleRate(rating)} type="button">{rating}</button>)}
        </div>
      </article>
    </div>
  );
}
