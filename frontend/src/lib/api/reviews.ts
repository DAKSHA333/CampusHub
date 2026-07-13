import { apiRequest, authenticatedApiRequest } from "@/lib/api/client";
import type { PageResponse } from "@/types/api";
import type { RatingSummary, Review, ReviewCreatePayload, ReviewListParams, ReviewUpdatePayload } from "@/types/academics";

export function listProfessorReviews(professorId: number, params: ReviewListParams = {}, signal?: AbortSignal) {
  return apiRequest<PageResponse<Review>>(`/api/v1/professors/${professorId}/reviews${queryString(params)}`, { signal });
}

export function getProfessorRatingSummary(professorId: number, signal?: AbortSignal) {
  return apiRequest<RatingSummary>(`/api/v1/professors/${professorId}/rating-summary`, { signal });
}

export function createProfessorReview(professorId: number, payload: ReviewCreatePayload, signal?: AbortSignal) {
  return authenticatedApiRequest<Review>(`/api/v1/professors/${professorId}/reviews`, {
    method: "POST",
    body: normalizeCreate(payload),
    signal
  });
}

export function updateReview(reviewId: number, payload: ReviewUpdatePayload, signal?: AbortSignal) {
  return authenticatedApiRequest<Review>(`/api/v1/reviews/${reviewId}`, {
    method: "PUT",
    body: normalizeUpdate(payload),
    signal
  });
}

export function deleteReview(reviewId: number, signal?: AbortSignal) {
  return authenticatedApiRequest<void>(`/api/v1/reviews/${reviewId}`, {
    method: "DELETE",
    signal
  });
}

function normalizeCreate(payload: ReviewCreatePayload): ReviewCreatePayload {
  return {
    courseId: payload.courseId,
    semester: payload.semester.trim(),
    rating: payload.rating,
    difficulty: payload.difficulty,
    title: optional(payload.title),
    content: payload.content.trim(),
    anonymous: payload.anonymous
  };
}

function normalizeUpdate(payload: ReviewUpdatePayload): ReviewUpdatePayload {
  return {
    rating: payload.rating,
    difficulty: payload.difficulty,
    title: optional(payload.title),
    content: payload.content.trim(),
    anonymous: payload.anonymous
  };
}

function optional(value: string | undefined): string | undefined {
  if (value === undefined) {
    return undefined;
  }
  const trimmed = value.trim();
  return trimmed || undefined;
}

function queryString(params: Record<string, string | number | undefined>): string {
  const searchParams = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value === undefined || value === null) {
      return;
    }
    if (typeof value === "string" && value.trim() === "") {
      return;
    }
    searchParams.set(key, typeof value === "string" ? value.trim() : String(value));
  });
  const value = searchParams.toString();
  return value ? `?${value}` : "";
}
