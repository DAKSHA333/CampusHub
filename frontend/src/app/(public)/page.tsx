"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { getFeatureFlags } from "@/lib/api/features";

const highlights = [
  ["Find trusted context", "Browse professors, courses, reviews, and rating summaries.", null],
  ["Share study material", "Use the Notes Repository for file metadata, ratings, and verified-user downloads.", "notes"],
  ["Join campus activity", "Discover events and RSVP from one workspace.", "events"],
  ["Trade safely", "Browse student marketplace listings with protected contact details.", "marketplace"],
  ["Post pseudonymously", "Join Community discussions and polls with a generated CampusHub identity.", "community"]
];

export default function LandingPage() {
  const [features, setFeatures] = useState<Record<string, boolean>>({});

  useEffect(() => {
    const controller = new AbortController();
    getFeatureFlags(controller.signal)
      .then((response) => setFeatures(response.features))
      .catch(() => setFeatures({}));
    return () => controller.abort();
  }, []);

  return (
    <div className="space-y-16">
      <section className="grid gap-10 py-10 lg:grid-cols-[1.1fr_0.9fr] lg:items-center">
        <div>
          <p className="text-sm font-semibold uppercase tracking-wide text-campushub-teal">CampusHub V1</p>
          <h1 className="mt-4 max-w-3xl text-4xl font-semibold leading-tight text-slate-950 sm:text-5xl">
            One academic workspace for reviews, courses, and placement stories.
          </h1>
          <p className="mt-5 max-w-2xl text-lg leading-8 text-slate-600">
            The frontend foundation is ready to connect to the Spring Boot API without inventing contracts or exposing secrets in browser code.
          </p>
          <div className="mt-8 flex flex-wrap gap-3">
            <Link className="rounded-md bg-slate-950 px-5 py-3 text-sm font-semibold text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href="/professors">
              Browse professors
            </Link>
            <Link className="rounded-md border border-slate-300 bg-white px-5 py-3 text-sm font-semibold text-slate-800 hover:bg-slate-50 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href="/placement">
              View placement
            </Link>
            <Link className="rounded-md border border-slate-300 bg-white px-5 py-3 text-sm font-semibold text-slate-800 hover:bg-slate-50 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href="/notes">
              Open notes
            </Link>
          </div>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm">
          <div className="grid gap-4">
            {highlights.filter(([, , feature]) => !feature || features[feature] !== false).map(([title, description]) => (
              <article className="rounded-md border border-slate-200 p-4" key={title}>
                <h2 className="font-semibold text-slate-950">{title}</h2>
                <p className="mt-2 text-sm leading-6 text-slate-600">{description}</p>
              </article>
            ))}
          </div>
        </div>
      </section>
    </div>
  );
}
