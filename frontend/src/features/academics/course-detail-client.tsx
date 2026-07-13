"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { getCourse } from "@/lib/api/academics";
import { ErrorState, LoadingState } from "@/components/ui/status";
import { ApiClientError } from "@/types/api";
import type { Course } from "@/types/academics";

type CourseState = {
  loading: boolean;
  error: string | null;
  status?: number;
  data: Course | null;
};

export function CourseDetailClient({ courseId }: { courseId: number }) {
  const [course, setCourse] = useState<CourseState>({ loading: true, error: null, data: null });
  const [reloadKey, setReloadKey] = useState(0);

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

      <section className="rounded-lg border border-dashed border-slate-300 bg-white p-6">
        <h2 className="text-lg font-semibold text-slate-950">Associated professors</h2>
        <p className="mt-2 text-sm leading-6 text-slate-600">
          The backend currently exposes professor-to-course lookup at <code className="rounded bg-slate-100 px-1 py-0.5">GET /api/v1/professors/&lbrace;id&rbrace;/courses</code>, but it does not expose a course-to-professors endpoint. This page does not invent that relationship.
        </p>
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
