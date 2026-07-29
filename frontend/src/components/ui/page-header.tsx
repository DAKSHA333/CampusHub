import type React from "react";

type PageHeaderProps = {
  eyebrow?: string;
  title: string;
  description: string;
  action?: React.ReactNode;
};

export function PageHeader({ eyebrow, title, description, action }: PageHeaderProps) {
  return (
    <header className="mb-8 flex flex-col gap-5 border-b-2 border-slate-950 pb-6 md:flex-row md:items-end md:justify-between">
      <div className="max-w-3xl">
        {eyebrow ? <p className="text-sm font-black uppercase tracking-wide text-campushub-teal">{eyebrow}</p> : null}
        <h1 className="mt-2 text-3xl font-black tracking-tight text-slate-950 sm:text-5xl">{title}</h1>
        <p className="mt-3 text-base font-medium leading-7 text-slate-600">{description}</p>
      </div>
      {action ? <div className="flex shrink-0 flex-wrap gap-2">{action}</div> : null}
    </header>
  );
}
