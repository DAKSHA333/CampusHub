import { apiRequest } from "@/lib/api/client";
import type { FeatureFlags } from "@/types/features";

export function getFeatureFlags(signal?: AbortSignal) {
  return apiRequest<FeatureFlags>("/api/v1/features", { signal });
}
