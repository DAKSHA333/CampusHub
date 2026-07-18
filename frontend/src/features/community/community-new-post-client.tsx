"use client";

import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { createCommunityPost } from "@/lib/api/community";
import { communitySessionStore } from "@/lib/community-session";
import type { CommunityPostType, CommunitySession } from "@/types/community";

export function CommunityNewPostClient() {
  const router = useRouter();
  const [session, setSession] = useState<CommunitySession | null>(null);
  const [type, setType] = useState<CommunityPostType>("DISCUSSION");
  const [title, setTitle] = useState("");
  const [body, setBody] = useState("");
  const [options, setOptions] = useState(["", ""]);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => setSession(communitySessionStore.get()), []);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      const post = await createCommunityPost({ type, title, body, pollOptions: type === "POLL" ? options : undefined });
      router.push(`/community/${post.publicId}`);
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : "Unable to create post");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Create Community post" description="Post with your generated Community identity." />
      {!session ? <p className="rounded-md border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">Join Community from the feed before creating a post.</p> : null}
      <form className="space-y-4 rounded-lg border border-slate-200 bg-white p-5 shadow-sm" onSubmit={submit}>
        <label className="block">
          <span className="text-sm font-medium text-slate-800">Type</span>
          <select className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" onChange={(event) => setType(event.target.value as CommunityPostType)} value={type}>
            <option value="DISCUSSION">Discussion</option>
            <option value="QUESTION">Question</option>
            <option value="POLL">Poll</option>
          </select>
        </label>
        <label className="block">
          <span className="text-sm font-medium text-slate-800">Title</span>
          <input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" maxLength={160} minLength={5} onChange={(event) => setTitle(event.target.value)} required value={title} />
        </label>
        <label className="block">
          <span className="text-sm font-medium text-slate-800">Body</span>
          <textarea className="mt-2 min-h-40 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" maxLength={5000} onChange={(event) => setBody(event.target.value)} required value={body} />
          <span className="mt-1 block text-xs text-slate-500">{body.length}/5000</span>
        </label>
        {type === "POLL" ? (
          <div className="space-y-3">
            <p className="text-sm font-medium text-slate-800">Poll options</p>
            {options.map((option, index) => (
              <input className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm" key={index} maxLength={100} onChange={(event) => setOptions((current) => current.map((value, itemIndex) => itemIndex === index ? event.target.value : value))} placeholder={`Option ${index + 1}`} required value={option} />
            ))}
            <div className="flex gap-2">
              <button className="rounded-md border border-slate-300 px-3 py-2 text-sm font-semibold" disabled={options.length >= 6} onClick={() => setOptions((current) => [...current, ""])} type="button">Add option</button>
              <button className="rounded-md border border-slate-300 px-3 py-2 text-sm font-semibold" disabled={options.length <= 2} onClick={() => setOptions((current) => current.slice(0, -1))} type="button">Remove option</button>
            </div>
          </div>
        ) : null}
        {error ? <p className="text-sm text-red-600">{error}</p> : null}
        <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50" disabled={!session || submitting} type="submit">
          {submitting ? "Creating..." : "Create post"}
        </button>
      </form>
    </div>
  );
}
