import Link from "next/link";
import { StatusBadge } from "@/components/ui/status";
import type { Company, PlacementEntry, PlacementEntryType } from "@/types/placement";

export const placementEntryTypes: PlacementEntryType[] = ["OA", "INTERVIEW", "EXPERIENCE"];

export function CompanyCard({ company }: { company: Company }) {
  return (
    <article className="rounded-[28px] border border-slate-200/90 bg-white/80 p-5 shadow-[0_14px_42px_rgba(42,64,95,0.09)] backdrop-blur transition hover:-translate-y-1 hover:shadow-[0_24px_60px_rgba(42,64,95,0.13)]">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
        <div className="flex gap-4">
          <span className="grid size-11 shrink-0 place-items-center rounded-2xl bg-[#E9F8FB] text-sm font-bold text-[#426178]">CO</span>
          <div>
          <h2 className="text-lg font-bold text-[#172033]">
            <Link className="rounded-sm hover:text-[#5B7CFA] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href={`/placement/companies/${company.id}`}>
              {company.name}
            </Link>
          </h2>
          <p className="mt-1 text-sm text-[#66758A]">{company.industry ?? "Industry not listed"}</p>
          {company.description ? <p className="mt-3 line-clamp-2 text-sm leading-6 text-[#66758A]">{company.description}</p> : null}
          </div>
        </div>
        <StatusBadge tone={company.active ? "success" : "neutral"}>{company.active ? "Active" : "Inactive"}</StatusBadge>
      </div>
    </article>
  );
}

export function PlacementEntryCard({ entry }: { entry: PlacementEntry }) {
  return (
    <article className="rounded-[28px] border border-slate-200/90 bg-white/80 p-5 shadow-[0_14px_42px_rgba(42,64,95,0.09)] backdrop-blur transition hover:-translate-y-1 hover:shadow-[0_24px_60px_rgba(42,64,95,0.13)]">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
        <div className="flex gap-4">
          <span className="grid size-11 shrink-0 place-items-center rounded-2xl bg-[#FFF7ED] text-sm font-bold text-[#F5B85B]">PL</span>
          <div>
          <p className="text-sm font-semibold uppercase text-[#5B7CFA]">{entry.entryType}</p>
          <h2 className="mt-1 text-lg font-bold text-[#172033]">
            <Link className="rounded-sm hover:text-[#5B7CFA] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href={`/placement/entries/${entry.id}`}>
              {entry.title}
            </Link>
          </h2>
          <p className="mt-1 text-sm text-[#66758A]">{compact([entry.company.name, entry.role, entry.graduationYear ? String(entry.graduationYear) : null])}</p>
          </div>
        </div>
        <StatusBadge tone="info">{entry.helpfulCount} helpful</StatusBadge>
      </div>
      <p className="mt-4 line-clamp-3 text-sm leading-6 text-[#334155]">{entry.content}</p>
      <dl className="mt-4 grid gap-2 text-sm text-[#66758A] sm:grid-cols-3">
        <div><dt className="font-medium text-[#172033]">Difficulty</dt><dd>{entry.difficulty ?? "Not provided"}</dd></div>
        <div><dt className="font-medium text-[#172033]">Status</dt><dd>{entry.status}</dd></div>
        <div><dt className="font-medium text-[#172033]">Posted</dt><dd>{formatDate(entry.createdAt)}</dd></div>
      </dl>
    </article>
  );
}

export function EntryTypeSelect({ value, onChange, includeAll = false, label = "Entry type" }: { value: string; onChange: (value: string) => void; includeAll?: boolean; label?: string }) {
  return (
    <label className="block">
      <span className="text-sm font-semibold text-[#172033]">{label}</span>
      <select className="mt-2 w-full rounded-2xl border border-slate-200 bg-white/90 px-4 py-3 text-sm shadow-[0_10px_24px_rgba(42,64,95,0.06)] focus:border-campushub-teal focus:outline-none focus:ring-2 focus:ring-campushub-teal/20" onChange={(event) => onChange(event.target.value)} value={value}>
        {includeAll ? <option value="">All types</option> : <option value="">Select type</option>}
        {placementEntryTypes.map((type) => <option key={type} value={type}>{type}</option>)}
      </select>
    </label>
  );
}

export function DifficultySelect({ value, onChange, includeAll = false, label = "Difficulty" }: { value: string; onChange: (value: string) => void; includeAll?: boolean; label?: string }) {
  return (
    <label className="block">
      <span className="text-sm font-semibold text-[#172033]">{label}</span>
      <select className="mt-2 w-full rounded-2xl border border-slate-200 bg-white/90 px-4 py-3 text-sm shadow-[0_10px_24px_rgba(42,64,95,0.06)] focus:border-campushub-teal focus:outline-none focus:ring-2 focus:ring-campushub-teal/20" onChange={(event) => onChange(event.target.value)} value={value}>
        {includeAll ? <option value="">Any difficulty</option> : <option value="">Not provided</option>}
        {[1, 2, 3, 4, 5].map((difficulty) => <option key={difficulty} value={difficulty}>{difficulty}</option>)}
      </select>
    </label>
  );
}

export function formatDate(value: string): string {
  return new Intl.DateTimeFormat("en", { dateStyle: "medium" }).format(new Date(value));
}

function compact(values: Array<string | null | undefined>): string {
  return values.filter(Boolean).join(" - ") || "Details not available";
}
