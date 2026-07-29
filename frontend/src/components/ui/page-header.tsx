import type React from "react";

type PageHeaderProps = {
  eyebrow?: string;
  title: string;
  description: string;
  action?: React.ReactNode;
};

export function PageHeader({ eyebrow, title, description, action }: PageHeaderProps) {
  return (
    <header className="mb-8 flex flex-col gap-5 rounded-[32px] border border-white/80 bg-white/70 p-6 shadow-[0_18px_52px_rgba(42,64,95,0.08)] backdrop-blur md:flex-row md:items-end md:justify-between">
      <div className="max-w-3xl">
        {eyebrow ? <p className="text-sm font-bold uppercase tracking-wide text-[#5B7CFA]">{eyebrow}</p> : null}
        <h1 className="mt-2 text-3xl font-bold tracking-tight text-[#172033] sm:text-5xl">{title}</h1>
        <p className="mt-3 text-base font-medium leading-7 text-[#66758A]">{description}</p>
      </div>
      {action ? <div className="flex shrink-0 flex-wrap gap-2">{action}</div> : null}
    </header>
  );
}
