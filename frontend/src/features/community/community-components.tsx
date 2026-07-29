import Link from "next/link";
import { StatusBadge } from "@/components/ui/status";
import type { CommunityPost } from "@/types/community";

export function SessionPanel({ displayName, onJoin, onLeave, loading }: { displayName?: string; onJoin: () => void; onLeave: () => void; loading?: boolean }) {
  return (
    <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm" aria-label="Community identity">
      {displayName ? (
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="text-sm font-semibold text-slate-950">Pseudonymous as {displayName}</p>
            <p className="mt-1 text-sm text-slate-600">Your public Community activity uses this generated identity.</p>
          </div>
          <button className="rounded-md border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-800" disabled={loading} onClick={onLeave} type="button">
            Leave Community
          </button>
        </div>
      ) : (
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="text-sm font-semibold text-slate-950">Join anonymously</p>
            <p className="mt-1 text-sm text-slate-600">CampusHub will generate a pseudonymous identity for this browser. This is pseudonymous, not guaranteed anonymous.</p>
          </div>
          <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" disabled={loading} onClick={onJoin} type="button">
            Join anonymously
          </button>
        </div>
      )}
    </section>
  );
}

export function CommunityPostCard({ post }: { post: CommunityPost }) {
  return (
    <article className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm transition hover:border-campushub-teal/40 hover:shadow-md">
      <div className="flex flex-wrap items-center gap-3">
        <span className="grid size-10 place-items-center rounded-lg bg-campushub-teal/10 text-sm font-bold text-campushub-teal">CM</span>
        <StatusBadge tone={post.type === "POLL" ? "info" : post.type === "QUESTION" ? "warning" : "success"}>{post.type}</StatusBadge>
        {post.ownedByCurrentSession ? <StatusBadge>Owned by you</StatusBadge> : null}
      </div>
      <h2 className="mt-3 text-xl font-semibold text-slate-950">
        <Link className="rounded-sm hover:text-campushub-teal focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href={`/community/${post.publicId}`}>
          {post.title}
        </Link>
      </h2>
      <p className="mt-2 text-sm leading-6 text-slate-600">{post.bodyPreview}</p>
      <div className="mt-4 flex flex-wrap gap-4 text-sm text-slate-500">
        <span>{post.authorDisplayName}</span>
        <span>{post.commentCount} comments</span>
        {post.type === "POLL" ? <span>{post.voteCount} votes</span> : null}
      </div>
    </article>
  );
}
