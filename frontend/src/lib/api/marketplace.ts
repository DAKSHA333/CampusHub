import { apiRequest, authenticatedApiRequest } from "@/lib/api/client";
import type { PageResponse } from "@/types/api";
import type { MarketplaceListing, MarketplaceListingStatus, MarketplacePayload } from "@/types/release1";

export function listMarketplaceListings(params: Record<string, string | number | undefined> = {}, signal?: AbortSignal) {
  return apiRequest<PageResponse<MarketplaceListing>>(`/api/v1/marketplace/listings${queryString(params)}`, { signal });
}

export function getMarketplaceListing(id: number, authenticated: boolean, signal?: AbortSignal) {
  const path = `/api/v1/marketplace/listings/${id}`;
  return authenticated ? authenticatedApiRequest<MarketplaceListing>(path, { signal }) : apiRequest<MarketplaceListing>(path, { signal });
}

export function createMarketplaceListing(payload: MarketplacePayload, signal?: AbortSignal) {
  return authenticatedApiRequest<MarketplaceListing>("/api/v1/marketplace/listings", { method: "POST", body: normalize(payload), signal });
}

export function updateMarketplaceListing(id: number, payload: MarketplacePayload, signal?: AbortSignal) {
  return authenticatedApiRequest<MarketplaceListing>(`/api/v1/marketplace/listings/${id}`, { method: "PUT", body: normalize(payload), signal });
}

export function updateMarketplaceStatus(id: number, status: MarketplaceListingStatus, signal?: AbortSignal) {
  return authenticatedApiRequest<MarketplaceListing>(`/api/v1/marketplace/listings/${id}/status`, { method: "PATCH", body: { status }, signal });
}

export function favoriteMarketplaceListing(id: number, signal?: AbortSignal) {
  return authenticatedApiRequest<MarketplaceListing>(`/api/v1/marketplace/listings/${id}/favorites`, { method: "POST", signal });
}

export function removeMarketplaceFavorite(id: number, signal?: AbortSignal) {
  return authenticatedApiRequest<void>(`/api/v1/marketplace/listings/${id}/favorites`, { method: "DELETE", signal });
}

export function listMyMarketplaceListings(params: Record<string, string | number | undefined> = {}, signal?: AbortSignal) {
  return authenticatedApiRequest<PageResponse<MarketplaceListing>>(`/api/v1/users/me/marketplace-listings${queryString(params)}`, { signal });
}

export function listMyMarketplaceFavorites(params: Record<string, string | number | undefined> = {}, signal?: AbortSignal) {
  return authenticatedApiRequest<PageResponse<MarketplaceListing>>(`/api/v1/users/me/marketplace-favorites${queryString(params)}`, { signal });
}

function normalize(payload: MarketplacePayload): MarketplacePayload {
  return {
    ...payload,
    title: payload.title.trim(),
    description: payload.description.trim(),
    currency: payload.currency?.trim() || "INR",
    location: payload.location?.trim(),
    contactValue: payload.contactValue.trim(),
    imageUrls: payload.imageUrls?.map((url) => url.trim()).filter(Boolean)
  };
}

function queryString(params: Record<string, string | number | undefined>): string {
  const searchParams = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== "" && value !== null) searchParams.set(key, String(value));
  });
  const value = searchParams.toString();
  return value ? `?${value}` : "";
}
