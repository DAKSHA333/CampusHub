type EmptyStateProps = {
  title: string;
  description: string;
};

export function LoadingState({ label = "Loading CampusHub" }: { label?: string }) {
  return (
    <div className="flex min-h-48 items-center justify-center" role="status">
      <span className="size-3 rounded-full bg-campushub-teal motion-safe:animate-pulse" />
      <span className="ml-3 text-sm font-medium text-slate-600">{label}</span>
    </div>
  );
}

export function EmptyState({ title, description }: EmptyStateProps) {
  return (
    <section className="rounded-lg border border-dashed border-slate-300 bg-white p-8 text-center">
      <h2 className="text-lg font-semibold text-slate-950">{title}</h2>
      <p className="mt-2 text-sm text-slate-600">{description}</p>
    </section>
  );
}

export function ErrorState({ title, description }: EmptyStateProps) {
  return (
    <section className="rounded-lg border border-red-200 bg-red-50 p-8 text-center" role="alert">
      <h2 className="text-lg font-semibold text-red-950">{title}</h2>
      <p className="mt-2 text-sm text-red-700">{description}</p>
    </section>
  );
}
