import Link from "next/link";
import { StatusBadge } from "@/components/ui/status";
import type { Course, Professor } from "@/types/academics";

export function PaginationControls({
  page,
  totalPages,
  first,
  last,
  onPageChange,
  label
}: {
  page: number;
  totalPages: number;
  first: boolean;
  last: boolean;
  onPageChange: (page: number) => void;
  label: string;
}) {
  return (
    <nav aria-label={label} className="flex flex-col gap-3 border-t border-slate-200/80 pt-4 sm:flex-row sm:items-center sm:justify-between">
      <p className="text-sm text-[#66758A]" aria-live="polite">
        Page <span className="font-semibold text-[#172033]">{page + 1}</span> of{" "}
        <span className="font-semibold text-[#172033]">{Math.max(totalPages, 1)}</span>
      </p>
      <div className="flex gap-2">
        <button
          aria-label={`Go to page ${Math.max(page, 1)}`}
          className="rounded-full border border-slate-200 bg-white/90 px-4 py-2 text-sm font-semibold text-[#172033] shadow-[0_10px_24px_rgba(42,64,95,0.08)] disabled:cursor-not-allowed disabled:opacity-50 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
          disabled={first}
          onClick={() => onPageChange(Math.max(page - 1, 0))}
          type="button"
        >
          Previous
        </button>
        <button
          aria-label={`Go to page ${page + 2}`}
          className="rounded-full border border-slate-200 bg-white/90 px-4 py-2 text-sm font-semibold text-[#172033] shadow-[0_10px_24px_rgba(42,64,95,0.08)] disabled:cursor-not-allowed disabled:opacity-50 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
          disabled={last}
          onClick={() => onPageChange(page + 1)}
          type="button"
        >
          Next
        </button>
      </div>
    </nav>
  );
}

export function ProfessorCard({ professor }: { professor: Professor }) {
  return (
    <article className="rounded-[28px] border border-slate-200/90 bg-white/80 p-5 shadow-[0_14px_42px_rgba(42,64,95,0.09)] backdrop-blur transition hover:-translate-y-1 hover:shadow-[0_24px_60px_rgba(42,64,95,0.13)]">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
        <div className="flex gap-4">
          <span className="grid size-11 shrink-0 place-items-center rounded-2xl bg-[#E9F8FB] text-sm font-bold text-[#426178]">PF</span>
          <div>
          <h2 className="text-lg font-bold text-[#172033]">
            <Link className="rounded-sm hover:text-[#5B7CFA] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href={`/professors/${professor.id}`}>
              {professor.fullName}
            </Link>
          </h2>
          <p className="mt-1 text-sm text-[#66758A]">{compact([professor.designation, professor.department])}</p>
          {professor.bio ? <p className="mt-3 line-clamp-2 text-sm leading-6 text-[#66758A]">{professor.bio}</p> : null}
          </div>
        </div>
        <StatusBadge tone={professor.active ? "success" : "neutral"}>{professor.active ? "Active" : "Inactive"}</StatusBadge>
      </div>
    </article>
  );
}

export function CourseCard({ course }: { course: Course }) {
  return (
    <article className="rounded-[28px] border border-slate-200/90 bg-white/80 p-5 shadow-[0_14px_42px_rgba(42,64,95,0.09)] backdrop-blur transition hover:-translate-y-1 hover:shadow-[0_24px_60px_rgba(42,64,95,0.13)]">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
        <div className="flex gap-4">
          <span className="grid size-11 shrink-0 place-items-center rounded-2xl bg-[#EEF2FF] text-sm font-bold text-[#5B7CFA]">CS</span>
          <div>
          <p className="text-sm font-semibold uppercase tracking-wide text-[#5B7CFA]">{course.code}</p>
          <h2 className="mt-1 text-lg font-bold text-[#172033]">
            <Link className="rounded-sm hover:text-[#5B7CFA] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href={`/courses/${course.id}`}>
              {course.title}
            </Link>
          </h2>
          <p className="mt-1 text-sm text-[#66758A]">{compact([course.department, course.credits == null ? null : `${course.credits} credits`])}</p>
          </div>
        </div>
        <StatusBadge tone={course.active ? "success" : "neutral"}>{course.active ? "Active" : "Inactive"}</StatusBadge>
      </div>
    </article>
  );
}

function compact(values: Array<string | null | undefined>): string {
  return values.filter(Boolean).join(" - ") || "Details not available";
}
