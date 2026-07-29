import type React from "react";

type EmptyStateProps = {
  title: string;
  description: string;
  action?: React.ReactNode;
};

export function LoadingState({ label = "Loading CampusHub" }: { label?: string }) {
  return (
    <div className="flex min-h-48 items-center justify-center rounded-[28px] border border-slate-200/80 bg-white/80 shadow-[0_18px_50px_rgba(42,64,95,0.09)] backdrop-blur" role="status">
      <span className="size-3 rounded-full bg-[#67D8E8] shadow-[0_0_0_8px_rgba(103,216,232,0.16)] motion-safe:animate-pulse" />
      <span className="ml-3 text-sm font-semibold text-[#66758A]">{label}</span>
    </div>
  );
}

export function SkeletonGrid({ count = 4, columns = "md:grid-cols-2" }: { count?: number; columns?: string }) {
  return (
    <div className={`grid gap-4 ${columns}`} role="status" aria-label="Loading content">
      {Array.from({ length: count }, (_, index) => (
        <div className="rounded-[28px] border border-slate-200/80 bg-white/80 p-5 shadow-[0_14px_42px_rgba(42,64,95,0.08)]" key={index}>
          <div className="h-3 w-24 rounded-full bg-slate-200 motion-safe:animate-pulse" />
          <div className="mt-4 h-5 w-3/4 rounded-full bg-slate-200 motion-safe:animate-pulse" />
          <div className="mt-3 h-3 w-full rounded-full bg-slate-100 motion-safe:animate-pulse" />
          <div className="mt-2 h-3 w-2/3 rounded-full bg-slate-100 motion-safe:animate-pulse" />
        </div>
      ))}
      <span className="sr-only">Loading</span>
    </div>
  );
}

export function EmptyState({ title, description, action }: EmptyStateProps) {
  return (
    <section className="rounded-[28px] border border-slate-200/90 bg-white/80 p-8 text-center shadow-[0_14px_42px_rgba(42,64,95,0.09)] backdrop-blur">
      <h2 className="text-lg font-bold text-[#172033]">{title}</h2>
      <p className="mt-2 text-sm font-medium text-[#66758A]">{description}</p>
      {action ? <div className="mt-5">{action}</div> : null}
    </section>
  );
}

export function ErrorState({ title, description }: EmptyStateProps) {
  return (
    <section className="rounded-[28px] border border-rose-200 bg-rose-50/90 p-8 text-center shadow-[0_14px_42px_rgba(190,18,60,0.08)]" role="alert">
      <h2 className="text-lg font-bold text-rose-950">{title}</h2>
      <p className="mt-2 text-sm font-semibold text-rose-700">{description}</p>
    </section>
  );
}

export function StatusBadge({ tone = "neutral", children }: { tone?: "neutral" | "success" | "warning" | "danger" | "info"; children: React.ReactNode }) {
  const classes = {
    neutral: "bg-slate-100 text-[#66758A]",
    success: "bg-emerald-50 text-emerald-700",
    warning: "bg-amber-50 text-amber-700",
    danger: "bg-rose-50 text-rose-700",
    info: "bg-[#E9F8FB] text-[#426178]"
  };

  return (
    <span className={`inline-flex w-fit items-center rounded-full px-3 py-1 text-xs font-bold ${classes[tone]}`}>
      {children}
    </span>
  );
}
