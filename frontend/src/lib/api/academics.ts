import { apiRequest } from "@/lib/api/client";
import type { PageResponse } from "@/types/api";
import type { CatalogParams, Course, Professor } from "@/types/academics";

export function listProfessors(params: CatalogParams = {}, signal?: AbortSignal) {
  return apiRequest<PageResponse<Professor>>(`/api/v1/professors${queryString(params)}`, { signal });
}

export function getProfessor(professorId: number, signal?: AbortSignal) {
  return apiRequest<Professor>(`/api/v1/professors/${professorId}`, { signal });
}

export function listProfessorCourses(professorId: number, params: Pick<CatalogParams, "page" | "size"> = {}, signal?: AbortSignal) {
  return apiRequest<PageResponse<Course>>(`/api/v1/professors/${professorId}/courses${queryString(params)}`, { signal });
}

export function listCourseProfessors(courseId: number, params: Pick<CatalogParams, "page" | "size"> = {}, signal?: AbortSignal) {
  return apiRequest<PageResponse<Professor>>(`/api/v1/courses/${courseId}/professors${queryString(params)}`, { signal });
}

export function listCourses(params: CatalogParams = {}, signal?: AbortSignal) {
  return apiRequest<PageResponse<Course>>(`/api/v1/courses${queryString(params)}`, { signal });
}

export function getCourse(courseId: number, signal?: AbortSignal) {
  return apiRequest<Course>(`/api/v1/courses/${courseId}`, { signal });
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
