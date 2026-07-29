"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState, ErrorState, SkeletonGrid } from "@/components/ui/status";
import { CommunityPostCard, SessionPanel } from "@/features/community/community-components";
import { createCommunitySession, listCommunityPosts, revokeCommunitySession } from "@/lib/api/community";
import { communitySessionStore } from "@/lib/community-session";
import type { PageResponse } from "@/types/api";
import type { CommunityPost, CommunityPostType, CommunitySession } from "@/types/community";

export function CommunityFeedClient() {
  const [session, setSession] = useState<CommunitySession | null>(null);
  const [type, setType] = useState<CommunityPostType | "">("");
  const [state, setState] = useState<{ loading: boolean; error: string | null; page: PageResponse<CommunityPost> | null }>({ loading: true, error: null, page: null });

  useEffect(() => setSession(communitySessionStore.get()), []);

  useEffect(() => {
    const controller = new AbortController();
    setState((current) => ({ ...current, loading: true, error: null }));
    listCommunityPosts({ type: type || undefined }, controller.signal)
      .then((page) => setState({ loading: false, error: null, page }))
      .catch((error: unknown) => setState({ loading: false, error: error instanceof Error ? error.message : "Unable to load Community", page: null }));
    return () => controller.abort();
  }, [type, session?.sessionToken]);

  async function join() {
    setSession(await createCommunitySession());
  }

  async function leave() {
    if (window.confirm("Leave Community and revoke this browser's pseudonymous session?")) {
      await revokeCommunitySession().catch(() => communitySessionStore.clear());
      setSession(null);
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Community" description="Pseudonymous campus discussions, questions, and polls." />
      <SessionPanel displayName={session?.displayName} onJoin={join} onLeave={leave} />
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap gap-2" aria-label="Community filters">
          {(["", "DISCUSSION", "QUESTION", "POLL"] as const).map((option) => (
            <button className={`rounded-md border px-3 py-2 text-sm font-semibold ${type === option ? "border-slate-950 bg-slate-950 text-white" : "border-slate-300 bg-white text-slate-800"}`} key={option || "all"} onClick={() => setType(option)} type="button">
              {option || "All"}
            </button>
          ))}
        </div>
        <Link className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" href="/community/new">
          Create post
        </Link>
      </div>
      {state.loading ? <SkeletonGrid count={4} columns="md:grid-cols-2" /> : null}
      {state.error ? <ErrorState title="Could not load Community" description={state.error} /> : null}
      {!state.loading && !state.error && state.page?.content.length === 0 ? (
        <EmptyState
          title="No posts yet"
          description="Start the first pseudonymous discussion."
          action={<Link className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" href="/community/new">Create post</Link>}
        />
      ) : null}
      {!state.loading && !state.error && state.page ? (
        <section className="grid gap-4" aria-label="Community posts">
          {state.page.content.map((post) => <CommunityPostCard post={post} key={post.publicId} />)}
        </section>
      ) : null}
    </div>
  );
}
