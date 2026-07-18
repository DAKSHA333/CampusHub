import { apiRequest } from "@/lib/api/client";
import { communitySessionStore } from "@/lib/community-session";
import type { PageResponse } from "@/types/api";
import type { CommunityComment, CommunityPost, CommunityPostType, CommunityReport, CommunityReportReason, CommunitySession } from "@/types/community";

type CommunityOptions = { signal?: AbortSignal };

function tokenHeaders(): HeadersInit {
  const token = communitySessionStore.get()?.sessionToken;
  return token ? { "X-Community-Session": token } : {};
}

export async function createCommunitySession(signal?: AbortSignal) {
  const session = await apiRequest<CommunitySession>("/api/v1/community/sessions", { method: "POST", signal });
  communitySessionStore.set(session);
  return session;
}

export async function rotateCommunitySession(signal?: AbortSignal) {
  const session = await apiRequest<CommunitySession>("/api/v1/community/sessions/rotate", { method: "POST", headers: tokenHeaders(), signal });
  communitySessionStore.set(session);
  return session;
}

export async function revokeCommunitySession(signal?: AbortSignal) {
  await apiRequest<void>("/api/v1/community/sessions/current", { method: "DELETE", headers: tokenHeaders(), signal });
  communitySessionStore.clear();
}

export function listCommunityPosts(params: { page?: number; size?: number; type?: CommunityPostType; sort?: string } = {}, signal?: AbortSignal) {
  const query = new URLSearchParams();
  if (params.page) query.set("page", String(params.page));
  if (params.size) query.set("size", String(params.size));
  if (params.type) query.set("type", params.type);
  if (params.sort) query.set("sort", params.sort);
  return apiRequest<PageResponse<CommunityPost>>(`/api/v1/community/posts${query.toString() ? `?${query}` : ""}`, { headers: tokenHeaders(), signal });
}

export function getCommunityPost(postId: string, signal?: AbortSignal) {
  return apiRequest<CommunityPost>(`/api/v1/community/posts/${postId}`, { headers: tokenHeaders(), signal });
}

export function createCommunityPost(body: { type: CommunityPostType; title: string; body: string; pollOptions?: string[] }, options: CommunityOptions = {}) {
  return apiRequest<CommunityPost>("/api/v1/community/posts", { method: "POST", body, headers: tokenHeaders(), signal: options.signal });
}

export function updateCommunityPost(postId: string, body: { title: string; body: string }, options: CommunityOptions = {}) {
  return apiRequest<CommunityPost>(`/api/v1/community/posts/${postId}`, { method: "PATCH", body, headers: tokenHeaders(), signal: options.signal });
}

export function deleteCommunityPost(postId: string, signal?: AbortSignal) {
  return apiRequest<void>(`/api/v1/community/posts/${postId}`, { method: "DELETE", headers: tokenHeaders(), signal });
}

export function listCommunityComments(postId: string, signal?: AbortSignal) {
  return apiRequest<PageResponse<CommunityComment>>(`/api/v1/community/posts/${postId}/comments`, { headers: tokenHeaders(), signal });
}

export function createCommunityComment(postId: string, body: string, parentCommentId?: string, signal?: AbortSignal) {
  return apiRequest<CommunityComment>(`/api/v1/community/posts/${postId}/comments`, { method: "POST", body: { body, parentCommentId }, headers: tokenHeaders(), signal });
}

export function voteCommunityPoll(postId: string, optionPublicId: string, signal?: AbortSignal) {
  return apiRequest<CommunityPost>(`/api/v1/community/posts/${postId}/votes`, { method: "POST", body: { optionPublicId }, headers: tokenHeaders(), signal });
}

export function reportCommunityContent(targetType: "POST" | "COMMENT", targetPublicId: string, reason: CommunityReportReason, details?: string, signal?: AbortSignal) {
  return apiRequest<CommunityReport>("/api/v1/community/reports", { method: "POST", body: { targetType, targetPublicId, reason, details }, headers: tokenHeaders(), signal });
}
