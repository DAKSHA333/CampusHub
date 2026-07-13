import Link from "next/link";
import type React from "react";
import type { ModerationReportStatus, ModerationTargetType } from "@/types/moderation";

export const moderationStatuses: ModerationReportStatus[] = ["OPEN", "IN_REVIEW", "RESOLVED", "REJECTED"];
export const moderationTargetTypes: ModerationTargetType[] = ["REVIEW", "PLACEMENT_ENTRY", "PROFESSOR", "COURSE", "COMPANY", "USER"];

export function StatusBadge({ status }: { status: string }) {
  return <span className="w-fit rounded-full border border-slate-200 px-3 py-1 text-xs font-semibold text-slate-700">{status}</span>;
}

export function DetailLink({ href, children }: { href: string; children: React.ReactNode }) {
  return <Link className="rounded-sm font-semibold text-campushub-teal hover:underline focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href={href}>{children}</Link>;
}

export function formatDateTime(value: string | null): string {
  if (!value) return "Not available";
  return new Intl.DateTimeFormat("en", { dateStyle: "medium", timeStyle: "short" }).format(new Date(value));
}
