import Link from "next/link";
import type { AdminUserStatus, AdminUserSort } from "@/types/admin";
import type { UserRole } from "@/types/auth";

export const adminRoles: UserRole[] = ["STUDENT", "FACULTY", "MODERATOR", "ADMIN"];
export const adminStatuses: AdminUserStatus[] = ["ACTIVE", "SUSPENDED"];
export const adminSorts: AdminUserSort[] = ["createdAt,desc", "createdAt,asc", "email,asc", "email,desc", "fullName,asc", "fullName,desc", "id,asc", "id,desc"];

export function AdminBadge({ value }: { value: string }) {
  return <span className="w-fit rounded-full border border-slate-200 px-3 py-1 text-xs font-semibold text-slate-700">{value}</span>;
}

export function AdminLink({ href, children }: { href: string; children: React.ReactNode }) {
  return <Link className="rounded-sm font-semibold text-campushub-teal hover:underline focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href={href}>{children}</Link>;
}

export function formatDateTime(value: string | null | undefined): string {
  if (!value) return "Not available";
  return new Intl.DateTimeFormat("en", { dateStyle: "medium", timeStyle: "short" }).format(new Date(value));
}
