import { authenticatedApiRequest } from "@/lib/api/client";
import type { PageResponse } from "@/types/api";
import type { ModerationReportDetail, ModerationReportListParams, ModerationReportSummary, ReportResolutionPayload } from "@/types/moderation";

const basePath = "/api/v1/admin/moderation/reports";

export function listModerationReports(params: ModerationReportListParams = {}, signal?: AbortSignal) {
  return authenticatedApiRequest<PageResponse<ModerationReportSummary>>(`${basePath}${queryString(params)}`, { signal });
}

export function getModerationReport(reportId: number, signal?: AbortSignal) {
  return authenticatedApiRequest<ModerationReportDetail>(`${basePath}/${reportId}`, { signal });
}

export function resolveModerationReport(reportId: number, payload: ReportResolutionPayload, signal?: AbortSignal) {
  return authenticatedApiRequest<ModerationReportDetail>(`${basePath}/${reportId}`, {
    method: "PATCH",
    body: normalizeResolution(payload),
    signal
  });
}

function normalizeResolution(payload: ReportResolutionPayload): ReportResolutionPayload {
  const moderatorNote = payload.moderatorNote?.trim();
  return {
    action: payload.action,
    moderatorNote: moderatorNote || undefined
  };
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
