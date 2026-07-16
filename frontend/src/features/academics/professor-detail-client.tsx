"use client";

import Link from "next/link";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useEffect, useMemo, useRef, useState } from "react";
import type React from "react";
import { getProfessor, listProfessorCourses } from "@/lib/api/academics";
import { createProfessorReview, getProfessorRatingSummary, listProfessorReviews } from "@/lib/api/reviews";
import { useAuth } from "@/lib/auth/auth-context";
import { CourseCard, PaginationControls } from "@/features/academics/components";
import { ReportAction } from "@/features/reports/report-action";
import { ErrorState, LoadingState } from "@/components/ui/status";
import { ApiClientError } from "@/types/api";
import type { PageResponse } from "@/types/api";
import type { Course, Professor, RatingSummary, Review, ReviewCreatePayload } from "@/types/academics";

const pageSize = 20;
const reviewPageParam = "reviewPage";

type PanelState<T> = {
  loading: boolean;
  error: string | null;
  status?: number;
  data: T | null;
};

type ReviewFormState = {
  courseId: string;
  semester: string;
  rating: string;
  difficulty: string;
  title: string;
  content: string;
  anonymous: boolean;
};

type FieldErrors = Record<string, string>;

export function ProfessorDetailClient({ professorId }: { professorId: number }) {
  const auth = useAuth();
  const authRef = useRef(auth);
  const { replace } = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const searchParamsSnapshot = searchParams.toString();
  const [professor, setProfessor] = useState<PanelState<Professor>>({ loading: true, error: null, data: null });
  const [courses, setCourses] = useState<PanelState<PageResponse<Course>>>({ loading: true, error: null, data: null });
  const [rating, setRating] = useState<PanelState<RatingSummary>>({ loading: true, error: null, data: null });
  const [reviews, setReviews] = useState<PanelState<PageResponse<Review>>>({ loading: true, error: null, data: null });
  const [coursePage, setCoursePage] = useState(0);
  const [reviewPage, setReviewPage] = useState(() => parsePage(searchParams.get(reviewPageParam)));
  const [reviewCourseId, setReviewCourseId] = useState(() => searchParams.get("courseId") ?? "");
  const [semester, setSemester] = useState(() => searchParams.get("semester") ?? "");
  const [profileReloadKey, setProfileReloadKey] = useState(0);
  const [courseReloadKey, setCourseReloadKey] = useState(0);
  const [reviewReloadKey, setReviewReloadKey] = useState(0);
  const [ratingReloadKey, setRatingReloadKey] = useState(0);
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState<ReviewFormState>(() => emptyForm());
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const [formMessage, setFormMessage] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const courseRequest = useRef(0);
  const reviewRequest = useRef(0);
  const ratingRequest = useRef(0);
  const formStatusRef = useRef<HTMLParagraphElement>(null);
  const coursesById = useMemo(() => new Map((courses.data?.content ?? []).map((course) => [course.id, course])), [courses.data]);
  const hasReviewFilters = Boolean(reviewCourseId || semester.trim());

  useEffect(() => {
    authRef.current = auth;
  }, [auth]);

  useEffect(() => {
    const params = new URLSearchParams(searchParamsSnapshot);
    setReviewPage(parsePage(params.get(reviewPageParam)));
    setReviewCourseId(params.get("courseId") ?? "");
    setSemester(params.get("semester") ?? "");
  }, [searchParamsSnapshot]);

  useEffect(() => {
    const params = new URLSearchParams(searchParamsSnapshot);
    const normalizedSemester = semester.trim();
    if (reviewCourseId) {
      params.set("courseId", reviewCourseId);
    } else {
      params.delete("courseId");
    }
    if (normalizedSemester) {
      params.set("semester", normalizedSemester);
    } else {
      params.delete("semester");
    }
    if (reviewPage > 0) {
      params.set(reviewPageParam, String(reviewPage));
    } else {
      params.delete(reviewPageParam);
    }
    const nextUrl = `${pathname}${params.toString() ? `?${params.toString()}` : ""}`;
    const currentUrl = `${pathname}${searchParamsSnapshot ? `?${searchParamsSnapshot}` : ""}`;
    if (nextUrl !== currentUrl) {
      replace(nextUrl, { scroll: false });
    }
  }, [pathname, replace, reviewCourseId, reviewPage, searchParamsSnapshot, semester]);

  useEffect(() => {
    const controller = new AbortController();
    setProfessor({ loading: true, error: null, data: null });
    getProfessor(professorId, controller.signal)
      .then((data) => setProfessor({ loading: false, error: null, data }))
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          setProfessor({ loading: false, error: messageFor(error), status: statusFor(error), data: null });
        }
      });
    return () => controller.abort();
  }, [professorId, profileReloadKey]);

  useEffect(() => {
    const requestId = courseRequest.current + 1;
    courseRequest.current = requestId;
    const controller = new AbortController();
    setCourses({ loading: true, error: null, data: null });
    listProfessorCourses(professorId, { page: coursePage, size: pageSize }, controller.signal)
      .then((data) => {
        if (courseRequest.current === requestId) {
          setCourses({ loading: false, error: null, data });
        }
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted && courseRequest.current === requestId) {
          setCourses({ loading: false, error: messageFor(error), data: null });
        }
      });
    return () => controller.abort();
  }, [coursePage, courseReloadKey, professorId]);

  useEffect(() => {
    const requestId = ratingRequest.current + 1;
    ratingRequest.current = requestId;
    const controller = new AbortController();
    setRating({ loading: true, error: null, data: null });
    getProfessorRatingSummary(professorId, controller.signal)
      .then((data) => {
        if (ratingRequest.current === requestId) {
          setRating({ loading: false, error: null, data });
        }
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted && ratingRequest.current === requestId) {
          setRating({ loading: false, error: messageFor(error), data: null });
        }
      });
    return () => controller.abort();
  }, [professorId, ratingReloadKey]);

  useEffect(() => {
    const requestId = reviewRequest.current + 1;
    reviewRequest.current = requestId;
    const controller = new AbortController();
    setReviews((current) => ({ ...current, loading: true, error: null }));
    listProfessorReviews(
      professorId,
      {
        page: reviewPage,
        size: pageSize,
        sort: "newest",
        courseId: reviewCourseId ? Number(reviewCourseId) : undefined,
        semester: semester.trim() || undefined
      },
      controller.signal
    )
      .then((data) => {
        if (reviewRequest.current === requestId) {
          setReviews({ loading: false, error: null, data });
        }
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted && reviewRequest.current === requestId) {
          setReviews({ loading: false, error: messageFor(error), data: null });
        }
      });
    return () => controller.abort();
  }, [professorId, reviewCourseId, reviewPage, reviewReloadKey, semester]);

  if (professor.loading) {
    return <LoadingState label="Loading professor profile" />;
  }

  if (!Number.isFinite(professorId) || professor.error || !professor.data) {
    const notFound = !Number.isFinite(professorId) || professor.status === 404;
    return (
      <section className="mx-auto max-w-2xl py-12">
        <ErrorState title={notFound ? "Professor not found" : "Could not load professor"} description={professor.error ?? "The requested professor could not be loaded."} />
        <div className="mt-6 flex flex-wrap gap-3">
          <Link className="inline-flex rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href="/professors">
            Back to professors
          </Link>
          {!notFound ? (
            <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" onClick={() => setProfileReloadKey((current) => current + 1)} type="button">
              Retry
            </button>
          ) : null}
        </div>
      </section>
    );
  }

  function openReviewForm() {
    if (!authRef.current.session) {
      const currentPath = `${pathname}${searchParamsSnapshot ? `?${searchParamsSnapshot}` : ""}`;
      replace(`/login?returnTo=${encodeURIComponent(currentPath)}`);
      return;
    }
    setShowForm(true);
    setSuccessMessage("");
    setFieldErrors({});
    setFormMessage("");
  }

  async function submitReview(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (submitting) {
      return;
    }
    const errors = validateReviewForm(form);
    setFieldErrors(errors);
    setFormMessage("");
    setSuccessMessage("");
    if (Object.keys(errors).length > 0) {
      focusFormStatus();
      return;
    }
    setSubmitting(true);
    try {
      await createProfessorReview(professorId, toCreatePayload(form));
      setForm(emptyForm());
      setShowForm(false);
      setReviewPage(0);
      setReviewReloadKey((current) => current + 1);
      setRatingReloadKey((current) => current + 1);
      setSuccessMessage("Review submitted successfully");
    } catch (error) {
      if (error instanceof ApiClientError && error.status === 401) {
        authRef.current.clearSession();
        replace(`/login?returnTo=${encodeURIComponent(pathname)}`);
        return;
      }
      const parsed = parseFieldErrors(error);
      setFieldErrors(parsed.fields);
      setFormMessage(parsed.message);
      focusFormStatus();
    } finally {
      setSubmitting(false);
    }
  }

  function updateReviewFilterCourse(value: string) {
    setReviewCourseId(value);
    setReviewPage(0);
  }

  function updateReviewFilterSemester(value: string) {
    setSemester(value);
    setReviewPage(0);
  }

  function clearReviewFilters() {
    setReviewCourseId("");
    setSemester("");
    setReviewPage(0);
  }

  function updateForm(name: keyof ReviewFormState, value: string | boolean) {
    setForm((current) => ({ ...current, [name]: value }));
    setSuccessMessage("");
  }

  return (
    <div className="space-y-8">
      <header className="rounded-lg border border-slate-200 bg-white p-6 shadow-sm">
        <Link className="text-sm font-semibold text-campushub-teal hover:underline focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href="/professors">
          Back to professors
        </Link>
        <div className="mt-5 grid gap-4 lg:grid-cols-[1fr_auto] lg:items-start">
          <div>
            <h1 className="text-3xl font-semibold text-slate-950">{professor.data.fullName}</h1>
            <p className="mt-2 text-slate-600">{[professor.data.designation, professor.data.department].filter(Boolean).join(" - ") || "Details not available"}</p>
            {professor.data.bio ? <p className="mt-4 max-w-3xl text-sm leading-6 text-slate-700">{professor.data.bio}</p> : null}
          </div>
          <div className="rounded-md bg-slate-50 p-4 text-sm text-slate-600">
            <p><span className="font-medium text-slate-950">Email:</span> {professor.data.email ?? "Not available"}</p>
            <p className="mt-2"><span className="font-medium text-slate-950">Status:</span> {professor.data.active ? "Active" : "Inactive"}</p>
          </div>
        </div>
      </header>

      <section className="space-y-4" aria-labelledby="rating-summary-title">
        <h2 id="rating-summary-title" className="text-xl font-semibold text-slate-950">Rating summary</h2>
        {rating.loading ? <LoadingState label="Loading rating summary" /> : null}
        {rating.error ? (
          <div className="space-y-4">
            <ErrorState title="Could not load rating summary" description={rating.error} />
            <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" onClick={() => setRatingReloadKey((current) => current + 1)} type="button">
              Retry rating summary
            </button>
          </div>
        ) : null}
        {!rating.loading && !rating.error && rating.data ? <RatingSummaryPanel summary={rating.data} /> : null}
      </section>

      <section className="space-y-4" aria-labelledby="professor-courses-title">
        <div>
          <h2 id="professor-courses-title" className="text-xl font-semibold text-slate-950">Associated courses</h2>
          <p className="mt-1 text-sm text-slate-600">Only these courses can be selected when writing a review.</p>
        </div>
        {courses.loading ? <LoadingState label="Loading associated courses" /> : null}
        {courses.error ? (
          <div className="space-y-4">
            <ErrorState title="Could not load courses" description={courses.error} />
            <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" onClick={() => setCourseReloadKey((current) => current + 1)} type="button">
              Retry courses
            </button>
          </div>
        ) : null}
        {!courses.loading && !courses.error && courses.data?.content.length === 0 ? <p className="rounded-lg border border-dashed border-slate-300 bg-white p-6 text-sm text-slate-600">No associated courses returned by the backend.</p> : null}
        {!courses.loading && !courses.error && courses.data ? (
          <div className="grid gap-3">
            {courses.data.content.map((course) => <CourseCard course={course} key={course.id} />)}
            <PaginationControls page={courses.data.page} totalPages={courses.data.totalPages} first={courses.data.first} last={courses.data.last} onPageChange={setCoursePage} label="Associated course pagination" />
          </div>
        ) : null}
      </section>

      <section className="space-y-4" aria-labelledby="reviews-title">
        <div className="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
          <div>
            <h2 id="reviews-title" className="text-xl font-semibold text-slate-950">Reviews</h2>
            <p className="mt-1 text-sm text-slate-600">Public approved reviews are newest first by backend default.</p>
          </div>
          <button className="w-fit rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" onClick={openReviewForm} type="button">
            Write a review
          </button>
        </div>

        {successMessage ? <p className="rounded-md border border-emerald-200 bg-emerald-50 px-3 py-2 text-sm text-emerald-700" role="status">{successMessage}</p> : null}

        {showForm ? (
          <form aria-label="Review form" className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm" onSubmit={submitReview} noValidate>
            <div className="flex flex-col gap-2 sm:flex-row sm:items-start sm:justify-between">
              <div>
                <h3 className="text-lg font-semibold text-slate-950">Write a review</h3>
                <p className="mt-1 text-sm text-slate-600">Ratings use the backend range of 1 to 5. Difficulty is neutral, not a quality score.</p>
              </div>
              <button className="w-fit rounded-md border border-slate-300 bg-white px-3 py-2 text-sm font-semibold text-slate-800" onClick={() => setShowForm(false)} type="button">
                Cancel
              </button>
            </div>
            <ReviewFormFields
              courses={courses.data?.content ?? []}
              errors={fieldErrors}
              form={form}
              message={formMessage}
              onChange={updateForm}
              statusRef={formStatusRef}
            />
            <button className="mt-5 rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white disabled:cursor-not-allowed disabled:opacity-60 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" disabled={submitting} type="submit">
              {submitting ? "Submitting..." : "Submit review"}
            </button>
          </form>
        ) : null}

        <div className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm">
          <div className="grid gap-4 md:grid-cols-[220px_1fr_auto] md:items-end">
            <label>
              <span className="text-sm font-medium text-slate-800">Course</span>
              <select className="mt-2 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm focus:border-campushub-teal focus:outline-none focus:ring-2 focus:ring-campushub-teal/20" onChange={(event) => updateReviewFilterCourse(event.target.value)} value={reviewCourseId}>
                <option value="">All courses</option>
                {(courses.data?.content ?? []).map((course) => <option key={course.id} value={course.id}>{course.code}</option>)}
              </select>
            </label>
            <label>
              <span className="text-sm font-medium text-slate-800">Semester</span>
              <input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-campushub-teal focus:outline-none focus:ring-2 focus:ring-campushub-teal/20" onChange={(event) => updateReviewFilterSemester(event.target.value)} placeholder="Fall 2026" value={semester} />
            </label>
            <button className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-800 hover:bg-slate-50 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" onClick={clearReviewFilters} type="button">
              Clear review filters
            </button>
          </div>
        </div>

        {reviews.loading ? <LoadingState label="Loading reviews" /> : null}
        {reviews.error ? (
          <div className="space-y-4">
            <ErrorState title="Could not load reviews" description={reviews.error} />
            <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" onClick={() => setReviewReloadKey((current) => current + 1)} type="button">
              Retry reviews
            </button>
          </div>
        ) : null}
        {!reviews.loading && !reviews.error && reviews.data ? (
          <ReviewsPanel coursesById={coursesById} hasFilters={hasReviewFilters} onPageChange={setReviewPage} reviews={reviews.data} />
        ) : null}
      </section>
    </div>
  );

  function focusFormStatus() {
    window.setTimeout(() => formStatusRef.current?.focus(), 0);
  }
}

function RatingSummaryPanel({ summary }: { summary: RatingSummary }) {
  const hasReviews = summary.totalReviewCount > 0;
  return (
    <div className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
      {!hasReviews ? <p className="text-sm text-slate-600">No approved reviews yet.</p> : null}
      {hasReviews && !summary.ratingsAvailable ? <p className="text-sm text-slate-600">Not enough data yet. Public aggregate scores appear after 5 approved reviews.</p> : null}
      <div className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <RatingMetric label="Overall rating" tone="positive" unavailableLabel="Not enough data yet" value={summary.averageOverallRating} />
        <RatingMetric label="Difficulty" tone="neutral" unavailableLabel="Not enough data yet" value={summary.averageDifficulty} />
        <RatingMetric label="Teaching quality" tone="unavailable" value={summary.averageTeachingQuality} />
        <RatingMetric label="Attendance strictness" tone="unavailable" value={summary.averageAttendanceStrictness} />
      </div>
      <p className="mt-4 text-sm text-slate-600">{summary.totalReviewCount} approved reviews</p>
    </div>
  );
}

function RatingMetric({ label, value, tone, unavailableLabel = "Not tracked by current schema" }: { label: string; value: string | number | null; tone: "positive" | "neutral" | "unavailable"; unavailableLabel?: string }) {
  if (value == null) {
    return (
      <div className="rounded-md border border-slate-200 p-4">
        <p className="text-sm font-medium text-slate-600">{label}</p>
        <p className="mt-2 text-sm text-slate-500">{unavailableLabel}</p>
      </div>
    );
  }
  const helper = tone === "positive" ? "Higher means stronger student rating." : "Higher means more demanding, not necessarily better.";
  return (
    <div className="rounded-md border border-slate-200 p-4">
      <p className="text-sm font-medium text-slate-600">{label}</p>
      <p className="mt-2 text-2xl font-semibold text-slate-950" aria-label={`${label}: ${displayNumber(value)} out of 5`}>{displayNumber(value)}</p>
      <p className="mt-2 text-xs text-slate-500">{helper}</p>
    </div>
  );
}

function ReviewsPanel({ reviews, coursesById, hasFilters, onPageChange }: { reviews: PageResponse<Review>; coursesById: Map<number, Course>; hasFilters: boolean; onPageChange: (page: number) => void }) {
  if (reviews.content.length === 0) {
    return <p className="rounded-lg border border-dashed border-slate-300 bg-white p-6 text-sm text-slate-600">{hasFilters ? "No reviews match these filters." : "No reviews have been posted for this professor yet."}</p>;
  }
  return (
    <div className="space-y-4">
      <p className="text-sm text-slate-600" aria-live="polite">Showing {reviews.content.length} of {reviews.totalElements} reviews</p>
      {reviews.content.map((review) => (
        <article className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm" key={review.id}>
          <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
            <div>
              <h3 className="font-semibold text-slate-950">{review.title || "Untitled review"}</h3>
              <p className="mt-1 text-sm text-slate-600">{coursesById.get(review.courseId)?.code ?? `Course #${review.courseId}`} - {review.semester}</p>
            </div>
            <span className="w-fit rounded-full bg-campushub-teal/10 px-3 py-1 text-sm font-semibold text-campushub-teal" aria-label={`Overall rating ${review.rating} out of 5`}>{review.rating}/5</span>
          </div>
          <p className="mt-4 text-sm leading-6 text-slate-700">{review.content}</p>
          <dl className="mt-4 grid gap-2 text-sm text-slate-600 sm:grid-cols-3">
            <div><dt className="font-medium text-slate-950">Difficulty</dt><dd>{review.difficulty ?? "Not provided"}</dd></div>
            <div><dt className="font-medium text-slate-950">Reviewer</dt><dd>{review.anonymous ? "Anonymous review" : "CampusHub student"}</dd></div>
            <div><dt className="font-medium text-slate-950">Posted</dt><dd>{formatDate(review.createdAt)}</dd></div>
          </dl>
          <div className="mt-4">
            <ReportAction
              buttonLabel={`Report review ${review.id}`}
              contextDescription={review.content}
              contextTitle={review.title || `Review for ${coursesById.get(review.courseId)?.code ?? `Course #${review.courseId}`}`}
              targetId={review.id}
              targetType="REVIEW"
            />
          </div>
        </article>
      ))}
      <PaginationControls page={reviews.page} totalPages={reviews.totalPages} first={reviews.first} last={reviews.last} onPageChange={onPageChange} label="Review pagination" />
    </div>
  );
}

function ReviewFormFields({ courses, errors, form, message, onChange, statusRef }: { courses: Course[]; errors: FieldErrors; form: ReviewFormState; message: string; onChange: (name: keyof ReviewFormState, value: string | boolean) => void; statusRef: React.RefObject<HTMLParagraphElement | null> }) {
  return (
    <div className="mt-5 grid gap-4">
      {message ? <p className="rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700" ref={statusRef} role="alert" tabIndex={-1}>{message}</p> : null}
      <label>
        <span className="text-sm font-medium text-slate-800">Course</span>
        <select aria-invalid={Boolean(errors.courseId)} className="mt-2 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm" onChange={(event) => onChange("courseId", event.target.value)} value={form.courseId}>
          <option value="">Select a course</option>
          {courses.map((course) => <option key={course.id} value={course.id}>{course.code} - {course.title}</option>)}
        </select>
        <FieldError id="courseId-error" message={errors.courseId} />
      </label>
      <label>
        <span className="text-sm font-medium text-slate-800">Semester</span>
        <input aria-invalid={Boolean(errors.semester)} className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" onChange={(event) => onChange("semester", event.target.value)} placeholder="Fall 2026" value={form.semester} />
        <FieldError id="semester-error" message={errors.semester} />
      </label>
      <fieldset className="grid gap-4 sm:grid-cols-2">
        <legend className="text-sm font-medium text-slate-800">Rating dimensions</legend>
        <RatingSelect error={errors.rating} label="Overall rating" name="rating" onChange={onChange} value={form.rating} />
        <RatingSelect error={errors.difficulty} label="Difficulty" name="difficulty" onChange={onChange} optional value={form.difficulty} />
      </fieldset>
      <label>
        <span className="text-sm font-medium text-slate-800">Title (optional)</span>
        <input aria-invalid={Boolean(errors.title)} className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" maxLength={150} onChange={(event) => onChange("title", event.target.value)} value={form.title} />
        <FieldError id="title-error" message={errors.title} />
      </label>
      <label>
        <span className="text-sm font-medium text-slate-800">Review</span>
        <textarea aria-invalid={Boolean(errors.content)} className="mt-2 min-h-32 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" onChange={(event) => onChange("content", event.target.value)} value={form.content} />
        <FieldError id="content-error" message={errors.content} />
      </label>
      <label className="flex items-center gap-2 text-sm text-slate-700">
        <input checked={form.anonymous} onChange={(event) => onChange("anonymous", event.target.checked)} type="checkbox" />
        Post as anonymous review
      </label>
    </div>
  );
}

function RatingSelect({ error, label, name, onChange, optional = false, value }: { error?: string; label: string; name: "rating" | "difficulty"; onChange: (name: keyof ReviewFormState, value: string | boolean) => void; optional?: boolean; value: string }) {
  return (
    <label>
      <span className="text-sm font-medium text-slate-800">{label}{optional ? " (optional)" : ""}</span>
      <select aria-invalid={Boolean(error)} className="mt-2 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm" onChange={(event) => onChange(name, event.target.value)} value={value}>
        <option value="">{optional ? "Not provided" : "Select rating"}</option>
        {[1, 2, 3, 4, 5].map((rating) => <option key={rating} value={rating}>{rating}</option>)}
      </select>
      <FieldError id={`${name}-error`} message={error} />
    </label>
  );
}

function FieldError({ id, message }: { id: string; message?: string }) {
  return message ? <span className="mt-1 block text-sm text-red-700" id={id}>{message}</span> : null;
}

function validateReviewForm(form: ReviewFormState): FieldErrors {
  const errors: FieldErrors = {};
  if (!form.courseId) errors.courseId = "Course is required";
  if (!form.semester.trim()) errors.semester = "Semester is required";
  if (form.semester.trim().length > 50) errors.semester = "Semester must be at most 50 characters";
  if (!isRating(form.rating)) errors.rating = "Rating must be between 1 and 5";
  if (form.difficulty && !isRating(form.difficulty)) errors.difficulty = "Difficulty must be between 1 and 5";
  if (form.title.trim().length > 150) errors.title = "Title must be at most 150 characters";
  if (!form.content.trim()) errors.content = "Content is required";
  return errors;
}

function toCreatePayload(form: ReviewFormState): ReviewCreatePayload {
  return {
    courseId: Number(form.courseId),
    semester: form.semester,
    rating: Number(form.rating),
    difficulty: form.difficulty ? Number(form.difficulty) : undefined,
    title: form.title,
    content: form.content,
    anonymous: form.anonymous
  };
}

function parseFieldErrors(error: unknown): { message: string; fields: FieldErrors } {
  if (!(error instanceof ApiClientError)) {
    return { message: "CampusHub is unavailable. Please try again.", fields: {} };
  }
  const fields: FieldErrors = {};
  for (const detail of error.errors) {
    const [field, ...rest] = detail.split(": ");
    if (field && rest.length > 0) {
      fields[field] = rest.join(": ");
    }
  }
  return { message: error.message, fields };
}

function emptyForm(): ReviewFormState {
  return { courseId: "", semester: "", rating: "", difficulty: "", title: "", content: "", anonymous: true };
}

function isRating(value: string): boolean {
  const number = Number(value);
  return Number.isInteger(number) && number >= 1 && number <= 5;
}

function parsePage(value: string | null): number {
  const parsed = Number(value);
  return Number.isInteger(parsed) && parsed > 0 ? parsed : 0;
}

function messageFor(error: unknown): string {
  if (error instanceof ApiClientError) {
    return error.message;
  }
  return error instanceof Error ? error.message : "Unable to load data";
}

function statusFor(error: unknown): number | undefined {
  return error instanceof ApiClientError ? error.status : undefined;
}

function displayNumber(value: string | number): string {
  const numeric = Number(value);
  return Number.isFinite(numeric) ? numeric.toFixed(2) : "0.00";
}

function formatDate(value: string): string {
  return new Intl.DateTimeFormat("en", { dateStyle: "medium" }).format(new Date(value));
}
