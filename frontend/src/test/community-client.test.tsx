import { render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { CommunityPostDetailClient } from "@/features/community/community-post-detail-client";
import { getCommunityPost, listCommunityComments } from "@/lib/api/community";
import { communitySessionStore } from "@/lib/community-session";

vi.mock("@/lib/api/community", () => ({
  getCommunityPost: vi.fn(),
  listCommunityComments: vi.fn(),
  createCommunityComment: vi.fn(),
  deleteCommunityPost: vi.fn(),
  reportCommunityContent: vi.fn(),
  voteCommunityPoll: vi.fn()
}));

describe("community client", () => {
  beforeEach(() => {
    communitySessionStore.clear();
    vi.mocked(listCommunityComments).mockResolvedValue(page([]));
  });

  afterEach(() => {
    vi.clearAllMocks();
    communitySessionStore.clear();
  });

  it("does not show a transient post-load error when an old request is aborted", async () => {
    vi.mocked(getCommunityPost)
      .mockImplementationOnce((_postId, signal) => rejectWhenAborted(signal))
      .mockResolvedValueOnce(post({ publicId: "post-2", title: "Loaded post" }));

    const view = render(<CommunityPostDetailClient postId="post-1" />);
    view.rerender(<CommunityPostDetailClient postId="post-2" />);

    expect(await screen.findByRole("heading", { name: "Loaded post" })).toBeInTheDocument();
    await waitFor(() => expect(screen.queryByRole("alert")).not.toBeInTheDocument());
    expect(screen.queryByText("Could not load post")).not.toBeInTheDocument();
    expect(screen.queryByText("Backend is unavailable")).not.toBeInTheDocument();
  });
});

function rejectWhenAborted(signal?: AbortSignal) {
  return new Promise<ReturnType<typeof post>>((_, reject) => {
    signal?.addEventListener("abort", () => reject(new Error("Backend is unavailable")), { once: true });
  });
}

function post(overrides = {}) {
  return {
    publicId: "post-1",
    type: "DISCUSSION" as const,
    title: "Community post",
    body: "Campus discussion",
    bodyPreview: "Campus discussion",
    authorPublicId: "11111111-1111-1111-1111-111111111111",
    authorDisplayName: "CalmMaple482",
    commentCount: 0,
    voteCount: 0,
    createdAt: "2026-07-18T00:00:00Z",
    updatedAt: "2026-07-18T00:00:00Z",
    ownedByCurrentSession: false,
    pollOptions: [],
    ...overrides
  };
}

function page<T>(content: T[]) {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages: content.length ? 1 : 0, first: true, last: true };
}
