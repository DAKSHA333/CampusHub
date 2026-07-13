import { authenticatedApiRequest } from "@/lib/api/client";
import type { SessionUser, UpdateProfilePayload } from "@/types/auth";

export function getCurrentUser(signal?: AbortSignal) {
  return authenticatedApiRequest<SessionUser>("/users/me", { signal });
}

export function updateCurrentUser(payload: UpdateProfilePayload, signal?: AbortSignal) {
  return authenticatedApiRequest<SessionUser>("/users/me", {
    method: "PUT",
    body: normalizePayload(payload),
    signal
  });
}

function normalizePayload(payload: UpdateProfilePayload): UpdateProfilePayload {
  return {
    fullName: optional(payload.fullName),
    phone: optional(payload.phone),
    department: optional(payload.department),
    year: optional(payload.year),
    profileImageUrl: optional(payload.profileImageUrl)
  };
}

function optional(value: string | undefined): string | undefined {
  if (value === undefined) {
    return undefined;
  }
  return value.trim();
}
