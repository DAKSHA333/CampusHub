import Link from "next/link";
import { StatusBadge } from "@/components/ui/status";
import type { CommunityPost } from "@/types/community";

export function SessionPanel({ displayName, onJoin, onLeave, loading }: { displayName?: string; onJoin: () => void; onLeave: () => void; loading?: boolean }) {
  return (
    <section className="rounded-[28px] border border-slate-200/90 bg-white/80 p-5 shadow-[0_14px_42px_rgba(42,64,95,0.09)] backdrop-blur" aria-label="Community identity">
      {displayName ? (
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="text-sm font-bold text-[#172033]">Pseudonymous as {displayName}</p>
            <p className="mt-1 text-sm text-[#66758A]">Your public Community activity uses this generated identity.</p>
          </div>
          <button className="rounded-full border border-slate-200 bg-white/90 px-4 py-2 text-sm font-semibold text-[#172033] shadow-[0_10px_24px_rgba(42,64,95,0.08)]" disabled={loading} onClick={onLeave} type="button">
            Leave Community
          </button>
        </div>
      ) : (
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="text-sm font-bold text-[#172033]">Join anonymously</p>
            <p className="mt-1 text-sm text-[#66758A]">CampusHub will generate a pseudonymous identity for this browser. This is pseudonymous, not guaranteed anonymous.</p>
          </div>
          <button className="rounded-full bg-[#172033] px-5 py-2.5 text-sm font-bold text-white shadow-[0_14px_34px_rgba(23,32,51,0.18)]" disabled={loading} onClick={onJoin} type="button">
            Join anonymously
          </button>
        </div>
      )}
    </section>
  );
}

export function CommunityPostCard({ post }: { post: CommunityPost }) {
  return (
    <article className="rounded-[28px] border border-slate-200/90 bg-white/80 p-5 shadow-[0_14px_42px_rgba(42,64,95,0.09)] backdrop-blur transition hover:-translate-y-1 hover:shadow-[0_24px_60px_rgba(42,64,95,0.13)]">
      <div className="flex flex-wrap items-center gap-3">
        <span className="grid size-10 place-items-center rounded-2xl bg-[#ECFDF5] text-sm font-bold text-[#55C99A]">CM</span>
        <StatusBadge tone={post.type === "POLL" ? "info" : post.type === "QUESTION" ? "warning" : "success"}>{post.type}</StatusBadge>
        {post.ownedByCurrentSession ? <StatusBadge>Owned by you</StatusBadge> : null}
      </div>
      <h2 className="mt-3 text-xl font-bold text-[#172033]">
        <Link className="rounded-sm hover:text-[#5B7CFA] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href={`/community/${post.publicId}`}>
          {post.title}
        </Link>
      </h2>
      <p className="mt-2 text-sm leading-6 text-[#66758A]">{post.bodyPreview}</p>
      <div className="mt-4 flex flex-wrap gap-4 text-sm text-[#66758A]">
        <span>{post.authorDisplayName}</span>
        <span>{post.commentCount} comments</span>
        {post.type === "POLL" ? <span>{post.voteCount} votes</span> : null}
      </div>
    </article>
  );
}
