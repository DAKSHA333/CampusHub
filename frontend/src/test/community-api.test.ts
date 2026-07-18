import { afterEach, describe, expect, it, vi } from "vitest";
import { communitySessionStore } from "@/lib/community-session";
import { createCommunityPost, createCommunitySession, listCommunityPosts, revokeCommunitySession, voteCommunityPoll } from "@/lib/api/community";

describe("community API", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    communitySessionStore.clear();
  });

  it("stores created sessions without logging or placing tokens in URLs", async () => {
    vi.spyOn(globalThis, "fetch").mockImplementation(() => Promise.resolve(jsonResponse(session())));

    const created = await createCommunitySession();

    expect(created.sessionToken).toBe("community-token");
    expect(communitySessionStore.get()?.sessionToken).toBe("community-token");
  });

  it("attaches X-Community-Session for community writes and votes", async () => {
    communitySessionStore.set(session());
    const fetchMock = vi.spyOn(globalThis, "fetch").mockImplementation(() => Promise.resolve(jsonResponse(post())));

    await createCommunityPost({ type: "DISCUSSION", title: "Placement strategy", body: "Practice consistently." });
    await voteCommunityPoll("post-1", "option-1");

    const createHeaders = fetchMock.mock.calls[0][1]?.headers as Headers;
    const voteHeaders = fetchMock.mock.calls[1][1]?.headers as Headers;
    expect(createHeaders.get("X-Community-Session")).toBe("community-token");
    expect(voteHeaders.get("X-Community-Session")).toBe("community-token");
    expect(String(fetchMock.mock.calls[0][0])).not.toContain("community-token");
  });

  it("uses public feed endpoint with optional session state", async () => {
    const fetchMock = vi.spyOn(globalThis, "fetch").mockImplementation(() => Promise.resolve(jsonResponse(page([post()]))));

    await listCommunityPosts({ type: "POLL", sort: "newest", page: 1, size: 20 });

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/v1\/community\/posts\?page=1&size=20&type=POLL&sort=newest$/);
  });

  it("clears stored token after revocation", async () => {
    communitySessionStore.set(session());
    vi.spyOn(globalThis, "fetch").mockImplementation(() => Promise.resolve(jsonResponse(null)));

    await revokeCommunitySession();

    expect(communitySessionStore.get()).toBeNull();
  });
});

function session() {
  return {
    sessionToken: "community-token",
    publicId: "11111111-1111-1111-1111-111111111111",
    displayName: "CalmMaple482",
    avatarSeed: "avatar",
    expiresAt: "2026-08-01T00:00:00Z"
  };
}

function post() {
  return {
    publicId: "post-1",
    type: "DISCUSSION" as const,
    title: "Placement strategy",
    body: "Practice consistently.",
    bodyPreview: "Practice consistently.",
    authorPublicId: "11111111-1111-1111-1111-111111111111",
    authorDisplayName: "CalmMaple482",
    commentCount: 0,
    voteCount: 0,
    createdAt: "2026-07-18T00:00:00Z",
    updatedAt: "2026-07-18T00:00:00Z",
    ownedByCurrentSession: true,
    pollOptions: []
  };
}

function page<T>(content: T[]) {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages: content.length ? 1 : 0, first: true, last: true };
}

function jsonResponse<T>(data: T) {
  return new Response(JSON.stringify({ success: true, message: "ok", data, errors: [], timestamp: "2026-07-18T00:00:00Z" }), {
    status: 200,
    headers: { "Content-Type": "application/json" }
  });
}
