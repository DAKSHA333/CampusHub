"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { getFeatureFlags } from "@/lib/api/features";

type FeatureCard = {
  title: string;
  description: string;
  href: string;
  icon: string;
  feature?: string;
};

const quickActions: FeatureCard[] = [
  { title: "Find Professors", description: "Explore faculty profiles, courses, and review summaries.", href: "/professors", icon: "PF" },
  { title: "Browse Courses", description: "Search course codes, departments, and associated professors.", href: "/courses", icon: "CS" },
  { title: "Share Notes", description: "Discover study material with ratings and secure downloads.", href: "/notes", icon: "NT", feature: "notes" },
  { title: "Placement Stories", description: "Read interview, OA, and internship experiences from peers.", href: "/placement", icon: "PL" },
  { title: "Marketplace", description: "Buy and sell student essentials with protected contact details.", href: "/marketplace", icon: "MK", feature: "marketplace" },
  { title: "Community", description: "Join pseudonymous campus discussions, questions, and polls.", href: "/community", icon: "CM", feature: "community" }
];

const stats = [
  ["9+", "Major modules"],
  ["300+", "Automated checks"],
  ["V1", "Release track"],
  ["Secure", "JWT + RBAC"]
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

  const visibleActions = quickActions.filter((item) => !item.feature || features[item.feature] !== false);

  return (
    <div className="space-y-12">
      <section className="overflow-hidden border-2 border-slate-950 bg-slate-950 text-white shadow-[8px_8px_0_#facc15]">
        <div className="grid gap-10 p-6 sm:p-8 lg:grid-cols-[1.05fr_0.95fr] lg:p-10">
          <div className="flex flex-col justify-center">
            <p className="text-sm font-semibold uppercase tracking-wide text-campushub-teal">CampusHub V1</p>
            <h1 className="mt-4 max-w-3xl text-4xl font-semibold leading-tight sm:text-5xl">
              One platform for campus academics, placements, events, and student community.
            </h1>
            <p className="mt-5 max-w-2xl text-base leading-8 text-slate-300 sm:text-lg">
              CampusHub brings professor reviews, course discovery, notes, placement experiences, marketplace listings, events, community posts, moderation, and admin controls into one secure student workspace.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link className="border-2 border-white bg-white px-5 py-3 text-sm font-black uppercase text-slate-950 shadow-[4px_4px_0_#facc15] transition hover:-translate-x-0.5 hover:-translate-y-0.5" href="/professors">
                Explore professors
              </Link>
              <Link className="border-2 border-white px-5 py-3 text-sm font-black uppercase text-white transition hover:bg-white hover:text-slate-950" href="/placement">
                View placement hub
              </Link>
              <Link className="border-2 border-white px-5 py-3 text-sm font-black uppercase text-white transition hover:bg-white hover:text-slate-950" href="/community">
                Open community
              </Link>
            </div>
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            {stats.map(([value, label]) => (
              <div className="border-2 border-white bg-white/5 p-5 shadow-[4px_4px_0_#ffffff]" key={label}>
                <p className="text-3xl font-black">{value}</p>
                <p className="mt-2 text-sm font-bold uppercase text-slate-300">{label}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="space-y-5" aria-labelledby="quick-actions-heading">
        <div className="flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <h2 className="text-2xl font-black uppercase text-slate-950" id="quick-actions-heading">Start where you need</h2>
            <p className="mt-2 text-sm text-slate-600">Every card opens a real working module, not a placeholder.</p>
          </div>
          <Link className="text-sm font-semibold text-campushub-teal hover:text-campushub-ink" href="/login">Sign in for account tools</Link>
        </div>
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {visibleActions.map((action, index) => (
            <Link className="group border-2 border-slate-950 bg-white p-5 shadow-[4px_4px_0_#0f172a] transition hover:-translate-x-1 hover:-translate-y-1 hover:bg-yellow-50 hover:shadow-[7px_7px_0_#0f172a]" href={action.href} key={action.title}>
              <span className={`grid size-11 place-items-center border-2 border-slate-950 text-sm font-black text-slate-950 ${["bg-cyan-300", "bg-yellow-300", "bg-emerald-300", "bg-orange-300", "bg-purple-300", "bg-red-300"][index % 6]}`}>{action.icon}</span>
              <h3 className="mt-4 text-lg font-black text-slate-950 group-hover:text-campushub-teal">{action.title}</h3>
              <p className="mt-2 text-sm leading-6 text-slate-600">{action.description}</p>
            </Link>
          ))}
        </div>
      </section>

      <section className="border-2 border-slate-950 bg-white p-6 shadow-[6px_6px_0_#0f172a]">
        <h2 className="text-xl font-black uppercase text-slate-950">Built for a credible demo</h2>
        <div className="mt-4 grid gap-4 md:grid-cols-3">
          <p className="border-2 border-slate-950 bg-slate-50 p-4 text-sm font-medium leading-6 text-slate-700">Security-first backend with JWT, RBAC, verified-account guards, audit logs, headers, and test coverage.</p>
          <p className="border-2 border-slate-950 bg-slate-50 p-4 text-sm font-medium leading-6 text-slate-700">Production-ready stack using Spring Boot, PostgreSQL, Flyway, Next.js, Vercel, Render, and Neon.</p>
          <p className="border-2 border-slate-950 bg-slate-50 p-4 text-sm font-medium leading-6 text-slate-700">Feature-complete student workflows across academics, placement, marketplace, events, notes, and community.</p>
        </div>
      </section>
    </div>
  );
}
