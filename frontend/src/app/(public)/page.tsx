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
  ["9+", "Live modules"],
  ["300+", "Automated checks"],
  ["V1", "Release track"],
  ["JWT", "Secure access"]
];

const commandTiles = [
  ["Academics", "Professors, courses, reviews", "bg-yellow-300"],
  ["Placement", "Companies and interview stories", "bg-cyan-300"],
  ["Community", "Posts, polls, comments", "bg-emerald-300"],
  ["Marketplace", "Listings and favorites", "bg-orange-300"]
];

const workflowSteps = [
  "Find the right professor",
  "Save notes and events",
  "Share placement experience",
  "Moderate safely"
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
    <div className="space-y-14">
      <section className="relative overflow-hidden border-2 border-slate-950 bg-white shadow-[8px_8px_0_#0f172a]">
        <div className="absolute inset-x-0 top-0 h-3 border-b-2 border-slate-950 bg-[linear-gradient(90deg,#facc15_0_25%,#22d3ee_25%_50%,#34d399_50%_75%,#fb7185_75%)]" />
        <div className="grid gap-10 px-6 pb-8 pt-12 sm:px-8 lg:grid-cols-[0.95fr_1.05fr] lg:px-12 lg:pb-12">
          <div className="flex flex-col justify-center">
            <div className="flex flex-wrap gap-2">
              <span className="border-2 border-slate-950 bg-yellow-300 px-3 py-1 text-xs font-black uppercase text-slate-950 shadow-[3px_3px_0_#0f172a]">CampusHub V1</span>
              <span className="border-2 border-slate-950 bg-cyan-300 px-3 py-1 text-xs font-black uppercase text-slate-950 shadow-[3px_3px_0_#0f172a]">Student workspace</span>
            </div>
            <h1 className="mt-6 max-w-3xl text-4xl font-black leading-tight text-slate-950 sm:text-5xl lg:text-6xl">
              Your campus life, organized like a command center.
            </h1>
            <p className="mt-5 max-w-2xl text-base font-medium leading-8 text-slate-700 sm:text-lg">
              Discover professors, compare courses, share notes, track events, read placement stories, trade student essentials, and join community discussions from one secure platform.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link className="border-2 border-slate-950 bg-slate-950 px-5 py-3 text-sm font-black uppercase text-white shadow-[5px_5px_0_#facc15] transition hover:-translate-x-0.5 hover:-translate-y-0.5 hover:shadow-[7px_7px_0_#facc15]" href="/professors">
                Explore campus
              </Link>
              <Link className="border-2 border-slate-950 bg-white px-5 py-3 text-sm font-black uppercase text-slate-950 shadow-[5px_5px_0_#22d3ee] transition hover:-translate-x-0.5 hover:-translate-y-0.5 hover:shadow-[7px_7px_0_#22d3ee]" href="/placement">
                Placement hub
              </Link>
              <Link className="border-2 border-slate-950 bg-white px-5 py-3 text-sm font-black uppercase text-slate-950 shadow-[5px_5px_0_#34d399] transition hover:-translate-x-0.5 hover:-translate-y-0.5 hover:shadow-[7px_7px_0_#34d399]" href="/community">
                Community
              </Link>
            </div>
          </div>

          <div className="relative min-h-[430px] border-2 border-slate-950 bg-slate-950 p-4 text-white shadow-[8px_8px_0_#facc15]">
            <div className="flex items-center justify-between border-2 border-white bg-white px-4 py-3 text-slate-950">
              <div>
                <p className="text-xs font-black uppercase text-campushub-teal">Live campus board</p>
                <p className="text-lg font-black">Today&apos;s workspace</p>
              </div>
              <span className="border-2 border-slate-950 bg-emerald-300 px-3 py-1 text-xs font-black uppercase">Online</span>
            </div>

            <div className="mt-4 grid gap-3 sm:grid-cols-2">
              {commandTiles.map(([title, description, color]) => (
                <div className={`border-2 border-white p-4 text-slate-950 shadow-[4px_4px_0_#ffffff] ${color}`} key={title}>
                  <p className="text-lg font-black">{title}</p>
                  <p className="mt-2 text-xs font-bold uppercase leading-5">{description}</p>
                </div>
              ))}
            </div>

            <div className="mt-4 border-2 border-white bg-slate-900 p-4">
              <p className="text-xs font-black uppercase text-cyan-300">Demo flow</p>
              <div className="mt-3 grid gap-2">
                {workflowSteps.map((step, index) => (
                  <div className="flex items-center gap-3 border-2 border-white/70 bg-white/5 px-3 py-2" key={step}>
                    <span className="grid size-8 place-items-center border-2 border-white bg-white text-xs font-black text-slate-950">{index + 1}</span>
                    <span className="text-sm font-bold">{step}</span>
                  </div>
                ))}
              </div>
            </div>

            <div className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-4">
              {stats.map(([value, label]) => (
                <div className="border-2 border-white bg-white/10 p-3" key={label}>
                  <p className="text-2xl font-black">{value}</p>
                  <p className="mt-1 text-[11px] font-black uppercase text-slate-300">{label}</p>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>

      <section className="space-y-5" aria-labelledby="quick-actions-heading">
        <div className="flex flex-col gap-2 border-b-2 border-slate-950 pb-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <p className="text-xs font-black uppercase text-campushub-teal">Choose your module</p>
            <h2 className="mt-1 text-3xl font-black text-slate-950" id="quick-actions-heading">Start where you need</h2>
          </div>
          <Link className="w-fit border-2 border-slate-950 bg-white px-4 py-2 text-sm font-black uppercase text-slate-950 shadow-[4px_4px_0_#0f172a] transition hover:-translate-x-0.5 hover:-translate-y-0.5" href="/login">Sign in for account tools</Link>
        </div>
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {visibleActions.map((action, index) => (
            <Link className="group border-2 border-slate-950 bg-white p-5 shadow-[4px_4px_0_#0f172a] transition hover:-translate-x-1 hover:-translate-y-1 hover:shadow-[7px_7px_0_#0f172a]" href={action.href} key={action.title}>
              <span className={`grid size-12 place-items-center border-2 border-slate-950 text-sm font-black text-slate-950 ${["bg-cyan-300", "bg-yellow-300", "bg-emerald-300", "bg-orange-300", "bg-purple-300", "bg-red-300"][index % 6]}`}>{action.icon}</span>
              <h3 className="mt-4 text-xl font-black text-slate-950 group-hover:text-campushub-teal">{action.title}</h3>
              <p className="mt-2 text-sm font-medium leading-6 text-slate-600">{action.description}</p>
            </Link>
          ))}
        </div>
      </section>

      <section className="grid gap-4 lg:grid-cols-3">
        <div className="border-2 border-slate-950 bg-yellow-300 p-6 shadow-[5px_5px_0_#0f172a]">
          <p className="text-xs font-black uppercase text-slate-700">Security</p>
          <h2 className="mt-2 text-2xl font-black text-slate-950">Built for verified student actions</h2>
          <p className="mt-3 text-sm font-bold leading-6 text-slate-800">JWT authentication, RBAC, verified-account guards, moderation workflows, audit logs, and security headers protect write actions.</p>
        </div>
        <div className="border-2 border-slate-950 bg-cyan-300 p-6 shadow-[5px_5px_0_#0f172a]">
          <p className="text-xs font-black uppercase text-slate-700">Stack</p>
          <h2 className="mt-2 text-2xl font-black text-slate-950">Production-shaped engineering</h2>
          <p className="mt-3 text-sm font-bold leading-6 text-slate-800">Spring Boot, PostgreSQL, Flyway, Redis-ready services, Next.js, Vercel, Render, Neon, CI, and automated test coverage.</p>
        </div>
        <div className="border-2 border-slate-950 bg-emerald-300 p-6 shadow-[5px_5px_0_#0f172a]">
          <p className="text-xs font-black uppercase text-slate-700">Demo</p>
          <h2 className="mt-2 text-2xl font-black text-slate-950">Every major workflow is clickable</h2>
          <p className="mt-3 text-sm font-bold leading-6 text-slate-800">Academics, notes, events, placement, marketplace, community, reporting, moderation, admin users, and analytics are ready to test.</p>
        </div>
      </section>
    </div>
  );
}
