"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { getCourse, listCourseProfessors } from "@/lib/api/academics";
import { ErrorState, LoadingState } from "@/components/ui/status";
import { ApiClientError, type PageResponse } from "@/types/api";
import type { Course, Professor } from "@/types/academics";

type CourseState = {
  loading: boolean;
  error: string | null;
  status?: number;
  data: Course | null;
};

type ProfessorState = {
  loading: boolean;
  error: string | null;
  data: PageResponse<Professor> | null;
};

export function CourseDetailClient({ courseId }: { courseId: number }) {
  const [course, setCourse] = useState<CourseState>({ loading: true, error: null, data: null });
  const [professors, setProfessors] = useState<ProfessorState>({ loading: true, error: null, data: null });
  const [reloadKey, setReloadKey] = useState(0);
  const [professorPage, setProfessorPage] = useState(0);
  const [professorReloadKey, setProfessorReloadKey] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setCourse({ loading: true, error: null, data: null });
    getCourse(courseId, controller.signal)
      .then((data) => setCourse({ loading: false, error: null, data }))
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          setCourse({ loading: false, error: messageFor(error), status: statusFor(error), data: null });
        }
      });
    return () => controller.abort();
  }, [courseId, reloadKey]);

  useEffect(() => {
    const controller = new AbortController();
    setProfessors({ loading: true, error: null, data: null });
    listCourseProfessors(courseId, { page: professorPage, size: 20 }, controller.signal)
      .then((data) => setProfessors({ loading: false, error: null, data }))
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          setProfessors({ loading: false, error: messageFor(error), data: null });
        }
      });
    return () => controller.abort();
  }, [courseId, professorPage, professorReloadKey]);

  if (course.loading) {
    return <LoadingState label="Loading course details" />;
  }

  if (!Number.isFinite(courseId) || course.error || !course.data) {
    const notFound = !Number.isFinite(courseId) || course.status === 404;
    return (
      <section className="mx-auto max-w-2xl py-12">
        <ErrorState title={notFound ? "Course not found" : "Could not load course"} description={course.error ?? "The requested course could not be loaded."} />
        <div className="mt-6 flex flex-wrap gap-3">
          <Link className="inline-flex rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href="/courses">
            Back to courses
          </Link>
          {!notFound ? (
            <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" onClick={() => setReloadKey((current) => current + 1)} type="button">
              Retry
            </button>
          ) : null}
        </div>
      </section>
    );
  }

  return (
    <div className="space-y-6">
      <header className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm">
        <Link className="text-sm font-semibold text-campushub-teal hover:underline focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href="/courses">
          Back to courses
        </Link>
        <p className="mt-5 text-sm font-semibold uppercase tracking-wide text-campushub-teal">{course.data.code}</p>
        <h1 className="mt-2 text-3xl font-semibold text-slate-950">{course.data.title}</h1>
        <dl className="mt-6 grid gap-4 text-sm sm:grid-cols-3">
          <div className="rounded-md bg-slate-50 p-4">
            <dt className="font-medium text-slate-950">Department</dt>
            <dd className="mt-1 text-slate-600">{course.data.department ?? "Not available"}</dd>
          </div>
          <div className="rounded-md bg-slate-50 p-4">
            <dt className="font-medium text-slate-950">Credits</dt>
            <dd className="mt-1 text-slate-600">{course.data.credits ?? "Not available"}</dd>
          </div>
          <div className="rounded-md bg-slate-50 p-4">
            <dt className="font-medium text-slate-950">Status</dt>
            <dd className="mt-1 text-slate-600">{course.data.active ? "Active" : "Inactive"}</dd>
          </div>
        </dl>
      </header>

      <section className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm">
        <h2 className="text-lg font-semibold text-slate-950">Associated professors</h2>
        <p className="mt-2 text-sm leading-6 text-slate-600">Professors associated with this course through the backend course catalog relationship.</p>
        {professors.loading ? <LoadingState label="Loading associated professors" /> : null}
        {professors.error ? (
          <div className="mt-4">
            <ErrorState title="Could not load professors" description={professors.error} />
            <button className="mt-4 rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" onClick={() => setProfessorReloadKey((current) => current + 1)} type="button">
              Retry professors
            </button>
          </div>
        ) : null}
        {!professors.loading && !professors.error && professors.data?.content.length === 0 ? (
          <p className="mt-4 rounded-md bg-slate-50 p-4 text-sm text-slate-600">No professors are associated with this course yet.</p>
        ) : null}
        {professors.data && professors.data.content.length > 0 ? (
          <div className="mt-4 space-y-3">
            {professors.data.content.map((professor) => (
              <Link className="block rounded-lg border border-slate-200 bg-white p-4 shadow-sm transition hover:border-campushub-teal focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href={`/professors/${professor.id}`} key={professor.id}>
                <div className="flex flex-col gap-2 sm:flex-row sm:items-start sm:justify-between">
                  <div>
                    <h3 className="font-semibold text-slate-950">{professor.fullName}</h3>
                    <p className="mt-1 text-sm text-slate-600">{[professor.designation, professor.department].filter(Boolean).join(" - ") || "Professor"}</p>
                    {professor.bio ? <p className="mt-2 text-sm text-slate-600">{professor.bio}</p> : null}
                  </div>
                  <span className="rounded-full border border-slate-200 px-3 py-1 text-xs font-medium text-slate-700">{professor.active ? "Active" : "Inactive"}</span>
                </div>
              </Link>
            ))}
            <nav aria-label="Associated professor pagination" className="flex items-center justify-between border-t border-slate-200 pt-4">
              <span className="text-sm text-slate-600">Page {professors.data.page + 1} of {Math.max(professors.data.totalPages, 1)}</span>
              <div className="flex gap-2">
                <button className="rounded-md border border-slate-300 bg-white px-3 py-2 text-sm font-semibold text-slate-800 disabled:cursor-not-allowed disabled:opacity-50" disabled={professors.data.first} onClick={() => setProfessorPage((current) => Math.max(0, current - 1))} type="button">
                  Previous
                </button>
                <button className="rounded-md border border-slate-300 bg-white px-3 py-2 text-sm font-semibold text-slate-800 disabled:cursor-not-allowed disabled:opacity-50" disabled={professors.data.last} onClick={() => setProfessorPage((current) => current + 1)} type="button">
                  Next
                </button>
              </div>
            </nav>
          </div>
        ) : null}
      </section>
    </div>
  );
}

function messageFor(error: unknown): string {
  if (error instanceof ApiClientError) {
    return error.message;
  }
  return error instanceof Error ? error.message : "Unable to load course";
}

function statusFor(error: unknown): number | undefined {
  return error instanceof ApiClientError ? error.status : undefined;
}
