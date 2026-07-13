import type { UserRole } from "@/types/auth";

export function isAdmin(role?: UserRole): boolean {
  return role === "ADMIN";
}

export function isModerator(role?: UserRole): boolean {
  return role === "MODERATOR" || role === "ADMIN";
}

export function hasAnyRole(role: UserRole | undefined, allowedRoles: UserRole[]): boolean {
  return role !== undefined && allowedRoles.includes(role);
}
