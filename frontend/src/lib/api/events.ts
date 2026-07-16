import { apiRequest, authenticatedApiRequest } from "@/lib/api/client";
import type { PageResponse } from "@/types/api";
import type { EventItem, EventPayload } from "@/types/release1";

export function listEvents(params: Record<string, string | number | undefined> = {}, signal?: AbortSignal) {
  return apiRequest<PageResponse<EventItem>>(`/api/v1/events${queryString(params)}`, { signal });
}

export function getEvent(id: number, authenticated: boolean, signal?: AbortSignal) {
  const path = `/api/v1/events/${id}`;
  return authenticated ? authenticatedApiRequest<EventItem>(path, { signal }) : apiRequest<EventItem>(path, { signal });
}

export function createEvent(payload: EventPayload, signal?: AbortSignal) {
  return authenticatedApiRequest<EventItem>("/api/v1/events", { method: "POST", body: normalize(payload), signal });
}

export function updateEvent(id: number, payload: EventPayload, signal?: AbortSignal) {
  return authenticatedApiRequest<EventItem>(`/api/v1/events/${id}`, { method: "PUT", body: normalize(payload), signal });
}

export function rsvpEvent(id: number, signal?: AbortSignal) {
  return authenticatedApiRequest<EventItem>(`/api/v1/events/${id}/rsvps`, { method: "POST", signal });
}

export function cancelEventRsvp(id: number, signal?: AbortSignal) {
  return authenticatedApiRequest<EventItem>(`/api/v1/events/${id}/rsvps/me`, { method: "DELETE", signal });
}

function normalize(payload: EventPayload): EventPayload {
  return { ...payload, title: payload.title.trim(), description: payload.description?.trim(), location: payload.location.trim() };
}

function queryString(params: Record<string, string | number | undefined>): string {
  const searchParams = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== "" && value !== null) searchParams.set(key, String(value));
  });
  const value = searchParams.toString();
  return value ? `?${value}` : "";
}
