import { authenticatedApiRequest } from "@/lib/api/client";
import type { ReportCreatePayload, ReportResponse } from "@/types/reports";

export function createReport(payload: ReportCreatePayload, signal?: AbortSignal) {
  return authenticatedApiRequest<ReportResponse>("/api/v1/reports", {
    method: "POST",
    body: normalizePayload(payload),
    signal
  });
}

function normalizePayload(payload: ReportCreatePayload): ReportCreatePayload {
  const details = payload.details?.trim();
  return {
    targetType: payload.targetType,
    targetId: payload.targetId,
    reason: payload.reason.trim(),
    details: details || undefined
  };
}
