"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { ErrorState, LoadingState } from "@/components/ui/status";
import { formatDate } from "@/features/placement/components";
import { ReportAction } from "@/features/reports/report-action";
import { addHelpfulVote, getHelpfulVoteState, getPlacementEntry, removeHelpfulVote } from "@/lib/api/placement";
import { useAuth } from "@/lib/auth/auth-context";
import { ApiClientError } from "@/types/api";
import type { HelpfulVoteState, PlacementEntry } from "@/types/placement";

type PanelState<T> = {
  loading: boolean;
  error: string | null;
  status?: number;
  data: T | null;
};

export function EntryDetailClient({ entryId }: { entryId: number }) {
  const auth = useAuth();
  const authRef = useRef(auth);
  const { replace } = useRouter();
  const pathname = usePathname();
  const [entry, setEntry] = useState<PanelState<PlacementEntry>>({ loading: true, error: null, data: null });
  const [vote, setVote] = useState<PanelState<HelpfulVoteState>>({ loading: true, error: null, data: null });
  const [entryReloadKey, setEntryReloadKey] = useState(0);
  const [voteReloadKey, setVoteReloadKey] = useState(0);
  const [voteBusy, setVoteBusy] = useState(false);
  const [voteMessage, setVoteMessage] = useState("");

  useEffect(() => {
    authRef.current = auth;
  }, [auth]);

  useEffect(() => {
    const controller = new AbortController();
    setEntry({ loading: true, error: null, data: null });
    getPlacementEntry(entryId, controller.signal)
      .then((data) => setEntry({ loading: false, error: null, data }))
      .catch((error: unknown) => {
        if (!controller.signal.aborted) setEntry({ loading: false, error: messageFor(error), status: statusFor(error), data: null });
      });
    return () => controller.abort();
  }, [entryId, entryReloadKey]);

  useEffect(() => {
    const controller = new AbortController();
    setVote((current) => ({ ...current, loading: true, error: null }));
    getHelpfulVoteState(entryId, Boolean(auth.session), controller.signal)
      .then((data) => setVote({ loading: false, error: null, data }))
      .catch((error: unknown) => {
        if (!controller.signal.aborted) setVote({ loading: false, error: messageFor(error), status: statusFor(error), data: null });
      });
    return () => controller.abort();
  }, [auth.session, entryId, voteReloadKey]);

  if (entry.loading) return <LoadingState label="Loading placement entry" />;
  if (!Number.isFinite(entryId) || entry.error || !entry.data) {
    const notFound = !Number.isFinite(entryId) || entry.status === 404;
    return (
      <section className="mx-auto max-w-2xl py-12">
        <ErrorState title={notFound ? "Placement entry not found" : "Could not load placement entry"} description={entry.error ?? "The requested placement entry could not be loaded."} />
        <div className="mt-6 flex flex-wrap gap-3">
          <Link className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" href="/placement">Back to placement</Link>
          {!notFound ? <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800" onClick={() => setEntryReloadKey((current) => current + 1)} type="button">Retry</button> : null}
        </div>
      </section>
    );
  }

  async function toggleVote() {
    if (!authRef.current.session) {
      replace(`/login?returnTo=${encodeURIComponent(pathname)}`);
      return;
    }
    if (voteBusy) return;
    setVoteBusy(true);
    setVoteMessage("");
    try {
      const nextVote = vote.data?.votedByCurrentUser
        ? await removeHelpfulVote(entryId)
        : await addHelpfulVote(entryId);
      setVote({ loading: false, error: null, data: nextVote });
      setEntry((current) => current.data ? { ...current, data: { ...current.data, helpfulCount: nextVote.helpfulCount } } : current);
      setVoteMessage(nextVote.votedByCurrentUser ? "Marked helpful" : "Helpful vote removed");
    } catch (error) {
      if (error instanceof ApiClientError && error.status === 401) {
        authRef.current.clearSession();
        replace(`/login?returnTo=${encodeURIComponent(pathname)}`);
        return;
      }
      setVoteMessage(messageFor(error));
      setVoteReloadKey((current) => current + 1);
    } finally {
      setVoteBusy(false);
    }
  }

  const count = vote.data?.helpfulCount ?? entry.data.helpfulCount;

  return (
    <article className="space-y-6">
      <header className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm">
        <Link className="text-sm font-semibold text-campushub-teal hover:underline" href={`/placement/companies/${entry.data.company.id}`}>
          Back to {entry.data.company.name}
        </Link>
        <div className="mt-5 flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
          <div>
            <p className="text-sm font-semibold uppercase text-campushub-teal">{entry.data.entryType}</p>
            <h1 className="mt-1 text-3xl font-semibold text-slate-950">{entry.data.title}</h1>
            <p className="mt-2 text-slate-600">{entry.data.company.name} - {entry.data.role}</p>
          </div>
          <HelpfulButton busy={voteBusy || vote.loading} count={count} voted={Boolean(vote.data?.votedByCurrentUser)} onClick={toggleVote} />
        </div>
        {vote.error ? <p className="mt-4 text-sm text-red-700" role="alert">{vote.error}</p> : null}
        {voteMessage ? <p className="mt-4 text-sm text-slate-700" aria-live="polite">{voteMessage}</p> : null}
      </header>

      <section className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm" aria-labelledby="entry-content-title">
        <h2 id="entry-content-title" className="text-xl font-semibold text-slate-950">Entry details</h2>
        <dl className="mt-4 grid gap-3 text-sm text-slate-600 sm:grid-cols-2 lg:grid-cols-4">
          <div><dt className="font-medium text-slate-950">Graduation year</dt><dd>{entry.data.graduationYear ?? "Not provided"}</dd></div>
          <div><dt className="font-medium text-slate-950">Difficulty</dt><dd>{entry.data.difficulty ?? "Not provided"}</dd></div>
          <div><dt className="font-medium text-slate-950">Status</dt><dd>{entry.data.status}</dd></div>
          <div><dt className="font-medium text-slate-950">Posted</dt><dd>{formatDate(entry.data.createdAt)}</dd></div>
        </dl>
        <p className="mt-6 whitespace-pre-wrap text-sm leading-7 text-slate-700">{entry.data.content}</p>
        <div className="mt-6">
          <ReportAction
            buttonLabel={`Report placement entry ${entry.data.id}`}
            contextDescription={entry.data.content}
            contextTitle={`${entry.data.title} at ${entry.data.company.name}`}
            targetId={entry.data.id}
            targetType="PLACEMENT_ENTRY"
          />
        </div>
      </section>

      <section className="rounded-lg border border-dashed border-slate-300 bg-white p-5 text-sm text-slate-600">
        Owner edit/delete controls are not shown because the backend response does not expose a safe ownership flag. Direct edit URLs still rely on backend ownership enforcement.
      </section>
    </article>
  );
}

function HelpfulButton({ busy, count, voted, onClick }: { busy: boolean; count: number; voted: boolean; onClick: () => void }) {
  return (
    <button className="w-fit rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white disabled:cursor-not-allowed disabled:opacity-60" disabled={busy} onClick={onClick} type="button">
      {voted ? "Remove helpful" : "Mark helpful"} ({count})
    </button>
  );
}

function messageFor(error: unknown): string {
  if (error instanceof ApiClientError) return error.message;
  return error instanceof Error ? error.message : "Unable to load data";
}

function statusFor(error: unknown): number | undefined {
  return error instanceof ApiClientError ? error.status : undefined;
}
