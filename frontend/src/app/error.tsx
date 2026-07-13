"use client";

import { ErrorState } from "@/components/ui/status";

export default function GlobalError({ reset }: { error: Error & { digest?: string }; reset: () => void }) {
  return (
    <div className="space-y-6">
      <ErrorState title="Something went wrong" description="CampusHub could not render this page." />
      <button
        className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
        onClick={() => reset()}
        type="button"
      >
        Try again
      </button>
    </div>
  );
}
