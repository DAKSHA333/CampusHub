import Link from "next/link";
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
    <nav aria-label={label} className="flex flex-col gap-3 border-t border-slate-200 pt-4 sm:flex-row sm:items-center sm:justify-between">
      <p className="text-sm text-slate-600" aria-live="polite">
        Page <span className="font-semibold text-slate-950">{page + 1}</span> of{" "}
        <span className="font-semibold text-slate-950">{Math.max(totalPages, 1)}</span>
      </p>
      <div className="flex gap-2">
        <button
          aria-label={`Go to page ${Math.max(page, 1)}`}
          className="rounded-md border border-slate-300 bg-white px-3 py-2 text-sm font-semibold text-slate-800 disabled:cursor-not-allowed disabled:opacity-50 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
          disabled={first}
          onClick={() => onPageChange(Math.max(page - 1, 0))}
          type="button"
        >
          Previous
        </button>
        <button
          aria-label={`Go to page ${page + 2}`}
          className="rounded-md border border-slate-300 bg-white px-3 py-2 text-sm font-semibold text-slate-800 disabled:cursor-not-allowed disabled:opacity-50 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal"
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
    <article className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
        <div>
          <h2 className="text-lg font-semibold text-slate-950">
            <Link className="rounded-sm hover:text-campushub-teal focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href={`/professors/${professor.id}`}>
              {professor.fullName}
            </Link>
          </h2>
          <p className="mt-1 text-sm text-slate-600">{compact([professor.designation, professor.department])}</p>
          {professor.bio ? <p className="mt-3 line-clamp-2 text-sm leading-6 text-slate-600">{professor.bio}</p> : null}
        </div>
        <span className="w-fit rounded-full border border-slate-200 px-3 py-1 text-xs font-medium text-slate-600">
          {professor.active ? "Active" : "Inactive"}
        </span>
      </div>
    </article>
  );
}

export function CourseCard({ course }: { course: Course }) {
  return (
    <article className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
        <div>
          <p className="text-sm font-semibold uppercase tracking-wide text-campushub-teal">{course.code}</p>
          <h2 className="mt-1 text-lg font-semibold text-slate-950">
            <Link className="rounded-sm hover:text-campushub-teal focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href={`/courses/${course.id}`}>
              {course.title}
            </Link>
          </h2>
          <p className="mt-1 text-sm text-slate-600">{compact([course.department, course.credits == null ? null : `${course.credits} credits`])}</p>
        </div>
        <span className="w-fit rounded-full border border-slate-200 px-3 py-1 text-xs font-medium text-slate-600">
          {course.active ? "Active" : "Inactive"}
        </span>
      </div>
    </article>
  );
}

function compact(values: Array<string | null | undefined>): string {
  return values.filter(Boolean).join(" - ") || "Details not available";
}
