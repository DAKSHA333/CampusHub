import { apiRequest, authenticatedApiRequest } from "@/lib/api/client";
import type { PageResponse } from "@/types/api";
import type {
  Company,
  CompanyListParams,
  HelpfulVoteState,
  PlacementEntry,
  PlacementEntryListParams,
  PlacementEntryPayload
} from "@/types/placement";

export function listCompanies(params: CompanyListParams = {}, signal?: AbortSignal) {
  return apiRequest<PageResponse<Company>>(`/api/v1/placement/companies${queryString(params)}`, { signal });
}

export function getCompany(companyId: number, signal?: AbortSignal) {
  return apiRequest<Company>(`/api/v1/placement/companies/${companyId}`, { signal });
}

export function createPlacementEntry(companyId: number, payload: PlacementEntryPayload, signal?: AbortSignal) {
  return authenticatedApiRequest<PlacementEntry>(`/api/v1/placement/companies/${companyId}/entries`, {
    method: "POST",
    body: normalizePayload(payload),
    signal
  });
}

export function listCompanyPlacementEntries(companyId: number, params: PlacementEntryListParams = {}, signal?: AbortSignal) {
  return apiRequest<PageResponse<PlacementEntry>>(`/api/v1/placement/companies/${companyId}/entries${queryString(params)}`, { signal });
}

export function getPlacementEntry(entryId: number, signal?: AbortSignal) {
  return apiRequest<PlacementEntry>(`/api/v1/placement/entries/${entryId}`, { signal });
}

export function updatePlacementEntry(entryId: number, payload: PlacementEntryPayload, signal?: AbortSignal) {
  return authenticatedApiRequest<PlacementEntry>(`/api/v1/placement/entries/${entryId}`, {
    method: "PUT",
    body: normalizePayload(payload),
    signal
  });
}

export function deletePlacementEntry(entryId: number, signal?: AbortSignal) {
  return authenticatedApiRequest<void>(`/api/v1/placement/entries/${entryId}`, { method: "DELETE", signal });
}

export function getHelpfulVoteState(entryId: number, authenticated: boolean, signal?: AbortSignal) {
  const path = `/api/v1/placement/entries/${entryId}/helpful`;
  return authenticated ? authenticatedApiRequest<HelpfulVoteState>(path, { signal }) : apiRequest<HelpfulVoteState>(path, { signal });
}

export function addHelpfulVote(entryId: number, signal?: AbortSignal) {
  return authenticatedApiRequest<HelpfulVoteState>(`/api/v1/placement/entries/${entryId}/helpful`, { method: "POST", signal });
}

export function removeHelpfulVote(entryId: number, signal?: AbortSignal) {
  return authenticatedApiRequest<HelpfulVoteState>(`/api/v1/placement/entries/${entryId}/helpful`, { method: "DELETE", signal });
}

function normalizePayload(payload: PlacementEntryPayload): PlacementEntryPayload {
  return {
    entryType: payload.entryType,
    role: payload.role.trim(),
    graduationYear: payload.graduationYear,
    difficulty: payload.difficulty,
    title: payload.title.trim(),
    content: payload.content.trim()
  };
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
