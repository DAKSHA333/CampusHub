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
  ["9+", "student modules"],
  ["300+", "automated checks"],
  ["V1", "release ready"],
  ["Secure", "JWT + RBAC"]
];

const campusTiles = [
  ["Academics", "Professors, courses, reviews", "from-[#E9F8FB] to-white"],
  ["Placement", "Companies and interview stories", "from-[#EEF2FF] to-white"],
  ["Community", "Posts, polls, comments", "from-[#ECFDF5] to-white"],
  ["Marketplace", "Listings and favorites", "from-[#FFF7ED] to-white"]
];

const workflowSteps = [
  "Review your academic world",
  "Plan events and deadlines",
  "Share useful resources",
  "Keep the community safe"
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
    <div className="space-y-16">
      <section className="relative isolate overflow-hidden rounded-[40px] border border-white/80 bg-white/70 px-6 py-14 shadow-[0_30px_90px_rgba(42,64,95,0.12)] backdrop-blur-xl sm:px-10 lg:px-14 lg:py-18">
        <div className="absolute inset-0 -z-20 bg-[radial-gradient(circle_at_18%_20%,rgba(103,216,232,0.34),transparent_34%),radial-gradient(circle_at_82%_6%,rgba(157,125,241,0.22),transparent_30%),linear-gradient(135deg,rgba(255,255,255,0.92),rgba(233,248,251,0.82))]" />
        <div className="pointer-events-none absolute left-1/2 top-8 -z-10 -translate-x-1/2 select-none text-[18vw] font-black leading-none text-[#172033]/[0.035] sm:text-[13rem]">
          CAMPUS
        </div>

        <div className="mx-auto max-w-5xl text-center">
          <p className="text-xs font-bold uppercase tracking-[0.38em] text-[#66758A]">A softer way to manage student life</p>
          <h1 className="mx-auto mt-8 max-w-5xl font-serif text-5xl font-semibold leading-[0.98] tracking-tight text-[#172033] sm:text-7xl lg:text-8xl">
            Your academic life, beautifully organized.
          </h1>
          <p className="mx-auto mt-7 max-w-2xl text-base font-medium leading-8 text-[#66758A] sm:text-lg">
            CampusHub brings academics, notes, events, placements, marketplace, and community into one calm student workspace.
          </p>
          <div className="mt-9 flex flex-wrap justify-center gap-3">
            <Link className="rounded-full bg-[#172033] px-6 py-3 text-sm font-bold text-white shadow-[0_18px_40px_rgba(23,32,51,0.22)] transition hover:-translate-y-1 hover:shadow-[0_24px_54px_rgba(23,32,51,0.28)]" href="/professors">
              Explore CampusHub
            </Link>
            <Link className="rounded-full border border-slate-200 bg-white/90 px-6 py-3 text-sm font-bold text-[#172033] shadow-[0_14px_34px_rgba(42,64,95,0.10)] transition hover:-translate-y-1 hover:shadow-[0_20px_46px_rgba(42,64,95,0.14)]" href="/login">
              Get started
            </Link>
          </div>
        </div>

        <div className="mt-12 grid gap-5 lg:grid-cols-[1.05fr_0.95fr]">
          <div className="rounded-[32px] border border-slate-200/80 bg-white/80 p-5 shadow-[0_18px_52px_rgba(42,64,95,0.10)] backdrop-blur">
            <div className="flex items-center justify-between gap-4">
              <div>
                <p className="text-sm font-bold text-[#5B7CFA]">Today&apos;s campus view</p>
                <h2 className="mt-1 text-2xl font-bold text-[#172033]">Everything important, gently in one place.</h2>
              </div>
              <span className="rounded-full bg-[#E9F8FB] px-4 py-2 text-xs font-bold text-[#426178]">Live demo</span>
            </div>
            <div className="mt-6 grid gap-4 sm:grid-cols-2">
              {campusTiles.map(([title, description, color]) => (
                <div className={`rounded-[24px] border border-white/90 bg-gradient-to-br ${color} p-5 shadow-[0_12px_34px_rgba(42,64,95,0.08)]`} key={title}>
                  <p className="text-lg font-bold text-[#172033]">{title}</p>
                  <p className="mt-2 text-sm font-medium leading-6 text-[#66758A]">{description}</p>
                </div>
              ))}
            </div>
          </div>

          <div className="rounded-[32px] border border-slate-200/80 bg-white/75 p-5 shadow-[0_18px_52px_rgba(42,64,95,0.10)] backdrop-blur">
            <p className="text-sm font-bold text-[#5B7CFA]">Student workflow</p>
            <div className="mt-5 space-y-3">
              {workflowSteps.map((step, index) => (
                <div className="flex items-center gap-3 rounded-3xl border border-slate-200/80 bg-white/90 px-4 py-3 shadow-[0_10px_28px_rgba(42,64,95,0.07)]" key={step}>
                  <span className="grid size-9 place-items-center rounded-full bg-[#E9F8FB] text-sm font-bold text-[#426178]">{index + 1}</span>
                  <span className="text-sm font-semibold text-[#334155]">{step}</span>
                </div>
              ))}
            </div>
            <div className="mt-5 grid grid-cols-2 gap-3">
              {stats.map(([value, label]) => (
                <div className="rounded-3xl bg-white/90 p-4 shadow-[0_10px_28px_rgba(42,64,95,0.07)]" key={label}>
                  <p className="text-2xl font-bold text-[#172033]">{value}</p>
                  <p className="mt-1 text-xs font-semibold text-[#66758A]">{label}</p>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>

      <section className="space-y-6" aria-labelledby="quick-actions-heading">
        <div className="flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <p className="text-sm font-bold uppercase tracking-[0.18em] text-[#5B7CFA]">Campus modules</p>
            <h2 className="mt-2 font-serif text-4xl font-semibold text-[#172033]" id="quick-actions-heading">Start where you need</h2>
            <p className="mt-2 text-sm font-medium text-[#66758A]">Every card opens a working part of the platform.</p>
          </div>
          <Link className="w-fit rounded-full border border-slate-200 bg-white/90 px-5 py-3 text-sm font-bold text-[#172033] shadow-[0_14px_34px_rgba(42,64,95,0.10)] transition hover:-translate-y-1" href="/login">Sign in for account tools</Link>
        </div>
        <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
          {visibleActions.map((action, index) => (
            <Link className="group rounded-[28px] border border-slate-200/90 bg-white/80 p-6 shadow-[0_14px_42px_rgba(42,64,95,0.09)] backdrop-blur transition hover:-translate-y-1.5 hover:shadow-[0_24px_60px_rgba(42,64,95,0.13)]" href={action.href} key={action.title}>
              <span className={`grid size-12 place-items-center rounded-2xl text-sm font-bold text-[#172033] ${["bg-[#E9F8FB]", "bg-[#EEF2FF]", "bg-[#ECFDF5]", "bg-[#FFF7ED]", "bg-[#F5F3FF]", "bg-[#FFF1F2]"][index % 6]}`}>{action.icon}</span>
              <h3 className="mt-5 text-xl font-bold text-[#172033] group-hover:text-[#5B7CFA]">{action.title}</h3>
              <p className="mt-2 text-sm font-medium leading-6 text-[#66758A]">{action.description}</p>
            </Link>
          ))}
        </div>
      </section>

      <section className="grid gap-5 lg:grid-cols-3">
        <div className="rounded-[28px] border border-slate-200/90 bg-white/80 p-6 shadow-[0_14px_42px_rgba(42,64,95,0.09)]">
          <p className="text-sm font-bold text-[#5B7CFA]">Security</p>
          <h2 className="mt-2 text-2xl font-bold text-[#172033]">Verified actions stay protected</h2>
          <p className="mt-3 text-sm font-medium leading-6 text-[#66758A]">JWT authentication, RBAC, verified-account guards, moderation workflows, audit logs, and security headers protect write actions.</p>
        </div>
        <div className="rounded-[28px] border border-slate-200/90 bg-white/80 p-6 shadow-[0_14px_42px_rgba(42,64,95,0.09)]">
          <p className="text-sm font-bold text-[#55C99A]">Stack</p>
          <h2 className="mt-2 text-2xl font-bold text-[#172033]">Built like a real product</h2>
          <p className="mt-3 text-sm font-medium leading-6 text-[#66758A]">Spring Boot, PostgreSQL, Flyway, Redis-ready services, Next.js, Vercel, Render, Neon, CI, and automated test coverage.</p>
        </div>
        <div className="rounded-[28px] border border-slate-200/90 bg-white/80 p-6 shadow-[0_14px_42px_rgba(42,64,95,0.09)]">
          <p className="text-sm font-bold text-[#F17C9A]">Demo</p>
          <h2 className="mt-2 text-2xl font-bold text-[#172033]">Major workflows are clickable</h2>
          <p className="mt-3 text-sm font-medium leading-6 text-[#66758A]">Academics, notes, events, placement, marketplace, community, reporting, moderation, admin users, and analytics are ready to test.</p>
        </div>
      </section>
    </div>
  );
}
