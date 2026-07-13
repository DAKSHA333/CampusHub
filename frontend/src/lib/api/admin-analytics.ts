import { authenticatedApiRequest } from "@/lib/api/client";
import type { AdminAnalyticsParams, AdminAnalyticsSummary } from "@/types/admin";

const basePath = "/api/v1/admin/analytics/summary";

export function getAdminAnalyticsSummary(params: AdminAnalyticsParams = {}, signal?: AbortSignal) {
  return authenticatedApiRequest<AdminAnalyticsSummary>(`${basePath}${queryString(params)}`, { signal });
}

function queryString(params: AdminAnalyticsParams): string {
  const searchParams = new URLSearchParams();
  if (params.from?.trim()) searchParams.set("from", params.from.trim());
  if (params.to?.trim()) searchParams.set("to", params.to.trim());
  const value = searchParams.toString();
  return value ? `?${value}` : "";
}
