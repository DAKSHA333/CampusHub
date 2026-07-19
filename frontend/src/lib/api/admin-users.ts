import { authenticatedApiRequest } from "@/lib/api/client";
import type { PageResponse } from "@/types/api";
import type { AdminUser, AdminUserListParams, AdminUserStatus } from "@/types/admin";
import type { UserRole } from "@/types/auth";

const basePath = "/api/v1/admin/users";

export function listAdminUsers(params: AdminUserListParams = {}, signal?: AbortSignal) {
  return authenticatedApiRequest<PageResponse<AdminUser>>(`${basePath}${queryString(params)}`, { signal });
}

export function getAdminUser(userId: number, signal?: AbortSignal) {
  return authenticatedApiRequest<AdminUser>(`${basePath}/${userId}`, { signal });
}

export function updateAdminUserRole(userId: number, role: UserRole, signal?: AbortSignal) {
  return authenticatedApiRequest<AdminUser>(`${basePath}/${userId}/role`, {
    method: "PATCH",
    body: { role },
    signal
  });
}

export function updateAdminUserStatus(userId: number, status: AdminUserStatus, signal?: AbortSignal) {
  return authenticatedApiRequest<AdminUser>(`${basePath}/${userId}/status`, {
    method: "PATCH",
    body: { status },
    signal
  });
}

export function updateAdminUserVerification(userId: number, verified: boolean, signal?: AbortSignal) {
  return authenticatedApiRequest<AdminUser>(`${basePath}/${userId}/verification`, {
    method: "PATCH",
    body: { verified },
    signal
  });
}

function queryString(params: Record<string, string | number | undefined>): string {
  const searchParams = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value === undefined || value === null) return;
    if (typeof value === "string" && value.trim() === "") return;
    searchParams.set(key, typeof value === "string" ? value.trim() : String(value));
  });
  const value = searchParams.toString();
  return value ? `?${value}` : "";
}
