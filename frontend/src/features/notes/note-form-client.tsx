"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { ErrorState } from "@/components/ui/status";
import { createNote } from "@/lib/api/notes";
import { RouteGuard } from "@/lib/auth/route-guard";

export function NoteFormClient() {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    try {
      const note = await createNote({
        title: String(form.get("title")),
        description: String(form.get("description") ?? ""),
        courseId: Number(form.get("courseId")),
        fileUrl: String(form.get("fileUrl")),
        originalFileName: String(form.get("originalFileName")),
        fileType: String(form.get("fileType")),
        fileSizeBytes: Number(form.get("fileSizeBytes"))
      });
      router.push(`/notes/${note.id}`);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unable to save note");
    }
  }

  return (
    <RouteGuard>
      <PageHeader title="Upload Note" description="Share a file URL and metadata. Binary upload can be swapped in later." />
      {error ? <ErrorState title="Could not save note" description={error} /> : null}
      <form className="grid max-w-2xl gap-4 rounded-lg border border-slate-200 bg-white p-5 shadow-sm" onSubmit={submit}>
        {["title", "description", "courseId", "fileUrl", "originalFileName", "fileType", "fileSizeBytes"].map((field) => (
          <label className="block" key={field}>
            <span className="text-sm font-medium text-slate-800">{field}</span>
            <input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" name={field} required={field !== "description"} />
          </label>
        ))}
        <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" type="submit">Save note</button>
      </form>
    </RouteGuard>
  );
}
