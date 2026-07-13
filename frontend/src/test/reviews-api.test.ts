import { afterEach, describe, expect, it, vi } from "vitest";
import { createProfessorReview, deleteReview, getProfessorRatingSummary, listProfessorReviews, updateReview } from "@/lib/api/reviews";
import { tokenAdapter } from "@/lib/auth/token-adapter";

describe("reviews API", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    tokenAdapter.clearSession();
  });

  it("uses public review browsing and rating summary endpoints exactly", async () => {
    const fetchMock = vi.fn().mockImplementation(() => Promise.resolve(jsonResponse({})));
    vi.stubGlobal("fetch", fetchMock);

    await listProfessorReviews(7, { courseId: 2, semester: " Fall 2026 ", sort: "newest", page: 1, size: 20 });
    await getProfessorRatingSummary(7);

    expect(fetchMock.mock.calls[0][0]).toContain("/api/v1/professors/7/reviews?courseId=2&semester=Fall+2026&sort=newest&page=1&size=20");
    expect(fetchMock.mock.calls[1][0]).toContain("/api/v1/professors/7/rating-summary");
  });

  it("uses authenticated create, update, and delete endpoints with trimmed payloads", async () => {
    tokenAdapter.setSession(session());
    const fetchMock = vi.fn().mockImplementation(() => Promise.resolve(jsonResponse({})));
    vi.stubGlobal("fetch", fetchMock);

    await createProfessorReview(7, {
      courseId: 2,
      semester: " Fall 2026 ",
      rating: 5,
      difficulty: 3,
      title: " Helpful ",
      content: " Clear lectures ",
      anonymous: true
    });
    await updateReview(9, {
      rating: 4,
      difficulty: undefined,
      title: " Updated ",
      content: " Updated content ",
      anonymous: false
    });
    await deleteReview(9);

    expect(fetchMock.mock.calls[0][0]).toContain("/api/v1/professors/7/reviews");
    expect(fetchMock.mock.calls[0][1].method).toBe("POST");
    expect(JSON.parse(fetchMock.mock.calls[0][1].body)).toEqual({
      courseId: 2,
      semester: "Fall 2026",
      rating: 5,
      difficulty: 3,
      title: "Helpful",
      content: "Clear lectures",
      anonymous: true
    });
    expect(fetchMock.mock.calls[1][0]).toContain("/api/v1/reviews/9");
    expect(fetchMock.mock.calls[1][1].method).toBe("PUT");
    expect(JSON.parse(fetchMock.mock.calls[1][1].body)).toEqual({
      rating: 4,
      title: "Updated",
      content: "Updated content",
      anonymous: false
    });
    expect(fetchMock.mock.calls[2][0]).toContain("/api/v1/reviews/9");
    expect(fetchMock.mock.calls[2][1].method).toBe("DELETE");
  });
});

function jsonResponse(data: unknown): Response {
  return new Response(JSON.stringify({
    success: true,
    message: "ok",
    data,
    errors: [],
    timestamp: "2026-07-12T00:00:00Z"
  }), {
    status: 200,
    headers: { "Content-Type": "application/json" }
  });
}

function session() {
  return {
    accessToken: "access-token",
    refreshToken: "refresh-token",
    tokenType: "Bearer" as const,
    expiresInSeconds: 900,
    user: {
      uuid: "11111111-1111-1111-1111-111111111111",
      fullName: "Test Student",
      email: "student@example.com",
      role: "STUDENT" as const,
      verified: false,
      enabled: true
    }
  };
}
