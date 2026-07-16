import { apiRequest, authenticatedApiRequest } from "@/lib/api/client";
import type { PageResponse } from "@/types/api";
import type { Note, NotePayload } from "@/types/release1";

export function listNotes(params: Record<string, string | number | undefined> = {}, signal?: AbortSignal) {
  return apiRequest<PageResponse<Note>>(`/api/v1/notes${queryString(params)}`, { signal });
}

export function getNote(id: number, signal?: AbortSignal) {
  return apiRequest<Note>(`/api/v1/notes/${id}`, { signal });
}

export function createNote(payload: NotePayload, signal?: AbortSignal) {
  return authenticatedApiRequest<Note>("/api/v1/notes", { method: "POST", body: normalizeNote(payload), signal });
}

export function updateNote(id: number, payload: NotePayload, signal?: AbortSignal) {
  return authenticatedApiRequest<Note>(`/api/v1/notes/${id}`, { method: "PUT", body: normalizeNote(payload), signal });
}

export function deleteNote(id: number, signal?: AbortSignal) {
  return authenticatedApiRequest<void>(`/api/v1/notes/${id}`, { method: "DELETE", signal });
}

export function rateNote(id: number, rating: number, signal?: AbortSignal) {
  return authenticatedApiRequest<Note>(`/api/v1/notes/${id}/ratings`, { method: "POST", body: { rating }, signal });
}

export function downloadNote(id: number, signal?: AbortSignal) {
  return authenticatedApiRequest<{ noteId: number; fileUrl: string; downloadCount: number }>(`/api/v1/notes/${id}/downloads`, { method: "POST", signal });
}

function normalizeNote(payload: NotePayload): NotePayload {
  return {
    ...payload,
    title: payload.title.trim(),
    description: payload.description?.trim(),
    fileUrl: payload.fileUrl.trim(),
    originalFileName: payload.originalFileName.trim(),
    fileType: payload.fileType.trim()
  };
}

function queryString(params: Record<string, string | number | undefined>): string {
  const searchParams = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== "" && value !== null) searchParams.set(key, String(value));
  });
  const value = searchParams.toString();
  return value ? `?${value}` : "";
}
