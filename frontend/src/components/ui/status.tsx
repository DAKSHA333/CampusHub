import type React from "react";

type EmptyStateProps = {
  title: string;
  description: string;
  action?: React.ReactNode;
};

export function LoadingState({ label = "Loading CampusHub" }: { label?: string }) {
  return (
    <div className="flex min-h-48 items-center justify-center border-2 border-slate-950 bg-white shadow-[4px_4px_0_#0f172a]" role="status">
      <span className="size-3 border-2 border-slate-950 bg-yellow-300 motion-safe:animate-pulse" />
      <span className="ml-3 text-sm font-black uppercase text-slate-700">{label}</span>
    </div>
  );
}

export function SkeletonGrid({ count = 4, columns = "md:grid-cols-2" }: { count?: number; columns?: string }) {
  return (
    <div className={`grid gap-4 ${columns}`} role="status" aria-label="Loading content">
      {Array.from({ length: count }, (_, index) => (
        <div className="border-2 border-slate-950 bg-white p-5 shadow-[4px_4px_0_#0f172a]" key={index}>
          <div className="h-3 w-24 bg-slate-300 motion-safe:animate-pulse" />
          <div className="mt-4 h-5 w-3/4 bg-slate-300 motion-safe:animate-pulse" />
          <div className="mt-3 h-3 w-full bg-slate-200 motion-safe:animate-pulse" />
          <div className="mt-2 h-3 w-2/3 bg-slate-200 motion-safe:animate-pulse" />
        </div>
      ))}
      <span className="sr-only">Loading</span>
    </div>
  );
}

export function EmptyState({ title, description, action }: EmptyStateProps) {
  return (
    <section className="border-2 border-dashed border-slate-950 bg-white p-8 text-center shadow-[4px_4px_0_#0f172a]">
      <h2 className="text-lg font-black uppercase text-slate-950">{title}</h2>
      <p className="mt-2 text-sm font-medium text-slate-600">{description}</p>
      {action ? <div className="mt-5">{action}</div> : null}
    </section>
  );
}

export function ErrorState({ title, description }: EmptyStateProps) {
  return (
    <section className="border-2 border-red-700 bg-red-50 p-8 text-center shadow-[4px_4px_0_#991b1b]" role="alert">
      <h2 className="text-lg font-black uppercase text-red-950">{title}</h2>
      <p className="mt-2 text-sm font-semibold text-red-700">{description}</p>
    </section>
  );
}

export function StatusBadge({ tone = "neutral", children }: { tone?: "neutral" | "success" | "warning" | "danger" | "info"; children: React.ReactNode }) {
  const classes = {
    neutral: "border-slate-950 bg-white text-slate-700",
    success: "border-slate-950 bg-emerald-300 text-slate-950",
    warning: "border-slate-950 bg-yellow-300 text-slate-950",
    danger: "border-slate-950 bg-red-400 text-white",
    info: "border-slate-950 bg-cyan-300 text-slate-950"
  };

  return (
    <span className={`inline-flex w-fit items-center border-2 px-3 py-1 text-xs font-black uppercase ${classes[tone]}`}>
      {children}
    </span>
  );
}
