"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { ErrorState, LoadingState } from "@/components/ui/status";
import { createCommunityComment, deleteCommunityPost, getCommunityPost, listCommunityComments, reportCommunityContent, voteCommunityPoll } from "@/lib/api/community";
import { communitySessionStore } from "@/lib/community-session";
import type { CommunityComment, CommunityPost, CommunityReportReason, CommunitySession } from "@/types/community";

export function CommunityPostDetailClient({ postId }: { postId: string }) {
  const [session, setSession] = useState<CommunitySession | null>(null);
  const [post, setPost] = useState<CommunityPost | null>(null);
  const [comments, setComments] = useState<CommunityComment[]>([]);
  const [commentBody, setCommentBody] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [reportReason, setReportReason] = useState<CommunityReportReason>("SPAM");
  const [reported, setReported] = useState(false);

  useEffect(() => setSession(communitySessionStore.get()), []);

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    Promise.all([getCommunityPost(postId, controller.signal), listCommunityComments(postId, controller.signal)])
      .then(([postResult, commentPage]) => {
        if (controller.signal.aborted) return;
        setPost(postResult);
        setComments(commentPage.content);
        setError(null);
      })
      .catch((caught: unknown) => {
        if (controller.signal.aborted) return;
        setError(caught instanceof Error ? caught.message : "Unable to load post");
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      });
    return () => controller.abort();
  }, [postId, session?.sessionToken]);

  async function submitComment(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const comment = await createCommunityComment(postId, commentBody);
    setComments((current) => [...current, comment]);
    setCommentBody("");
  }

  async function vote(optionPublicId: string) {
    setPost(await voteCommunityPoll(postId, optionPublicId));
  }

  async function removePost() {
    if (post && window.confirm("Delete this Community post?")) {
      await deleteCommunityPost(post.publicId);
      window.location.assign("/community");
    }
  }

  async function report() {
    if (!post) return;
    await reportCommunityContent("POST", post.publicId, reportReason);
    setReported(true);
  }

  if (loading) return <LoadingState label="Loading Community post" />;
  if (error || !post) return <ErrorState title="Could not load post" description={error ?? "Post not found"} />;

  return (
    <div className="space-y-6">
      <PageHeader title={post.title} description={`${post.type} by ${post.authorDisplayName}`} />
      <article className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
        <p className="whitespace-pre-wrap text-sm leading-7 text-slate-700">{post.body}</p>
        <div className="mt-4 flex flex-wrap gap-3 text-sm text-slate-500">
          <span>{post.commentCount} comments</span>
          {post.type === "POLL" ? <span>{post.voteCount} votes</span> : null}
          {post.ownedByCurrentSession ? <span className="font-semibold text-campushub-teal">Owned by you</span> : null}
        </div>
        {post.ownedByCurrentSession ? (
          <div className="mt-4">
            <button className="rounded-md border border-red-200 px-3 py-2 text-sm font-semibold text-red-700" onClick={removePost} type="button">Delete post</button>
          </div>
        ) : null}
      </article>

      {post.type === "POLL" ? (
        <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm" aria-label="Poll options">
          <h2 className="font-semibold text-slate-950">Poll</h2>
          <div className="mt-4 grid gap-3">
            {post.pollOptions.map((option) => (
              <button className="rounded-md border border-slate-300 p-3 text-left text-sm" disabled={!session || option.selectedByCurrentSession || post.pollOptions.some((item) => item.selectedByCurrentSession)} key={option.publicId} onClick={() => vote(option.publicId)} type="button">
                <span className="block font-semibold text-slate-900">{option.text}</span>
                <span className="mt-1 block text-slate-500">{option.voteCount} votes · {option.percentage}%</span>
              </button>
            ))}
          </div>
        </section>
      ) : null}

      <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm" aria-label="Report post">
        <div className="flex flex-wrap items-end gap-3">
          <label className="block">
            <span className="text-sm font-medium text-slate-800">Report reason</span>
            <select className="mt-2 rounded-md border border-slate-300 px-3 py-2 text-sm" onChange={(event) => setReportReason(event.target.value as CommunityReportReason)} value={reportReason}>
              {["SPAM", "HARASSMENT", "HATE", "SEXUAL_CONTENT", "VIOLENCE", "PERSONAL_INFORMATION", "MISINFORMATION", "OTHER"].map((reason) => <option key={reason} value={reason}>{reason}</option>)}
            </select>
          </label>
          <button className="rounded-md border border-slate-300 px-4 py-2 text-sm font-semibold" disabled={!session || reported} onClick={report} type="button">{reported ? "Reported" : "Report"}</button>
        </div>
      </section>

      <section className="space-y-4" aria-label="Comments">
        <div className="flex items-center justify-between">
          <h2 className="text-xl font-semibold text-slate-950">Comments</h2>
          <Link className="text-sm font-semibold text-campushub-teal" href="/community">Back to feed</Link>
        </div>
        {session ? (
          <form className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm" onSubmit={submitComment}>
            <textarea className="min-h-24 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" maxLength={2000} onChange={(event) => setCommentBody(event.target.value)} required value={commentBody} />
            <button className="mt-3 rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" type="submit">Comment</button>
          </form>
        ) : <p className="rounded-md border border-slate-200 bg-white p-4 text-sm text-slate-600">Join Community to comment.</p>}
        <div className="grid gap-3">
          {comments.map((comment) => (
            <article className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm" key={comment.publicId}>
              <p className="text-sm font-semibold text-slate-900">{comment.authorDisplayName}</p>
              <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-slate-700">{comment.body}</p>
            </article>
          ))}
        </div>
      </section>
    </div>
  );
}
