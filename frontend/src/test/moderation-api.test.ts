import { afterEach, describe, expect, it, vi } from "vitest";
import { getModerationReport, listModerationReports, resolveModerationReport } from "@/lib/api/moderation";
import { tokenAdapter } from "@/lib/auth/token-adapter";

describe("moderation API", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    tokenAdapter.clearSession();
  });

  it("uses the moderation queue and detail endpoints with confirmed filters", async () => {
    tokenAdapter.setSession(session("MODERATOR"));
    const fetchMock = vi.spyOn(globalThis, "fetch").mockImplementation(() => Promise.resolve(jsonResponse(page([]))));

    await listModerationReports({
      status: "OPEN",
      targetType: "REVIEW",
      createdFrom: "2026-07-12T00:00:00Z",
      createdTo: "2026-07-13T00:00:00Z",
      page: 1,
      size: 50
    });
    await getModerationReport(7);

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/v1\/admin\/moderation\/reports\?status=OPEN&targetType=REVIEW&createdFrom=2026-07-12T00%3A00%3A00Z&createdTo=2026-07-13T00%3A00%3A00Z&page=1&size=50$/);
    expect(fetchMock.mock.calls[1][0]).toMatch(/\/api\/v1\/admin\/moderation\/reports\/7$/);
  });

  it("patches moderation resolution actions with trimmed moderator notes", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    const fetchMock = vi.spyOn(globalThis, "fetch").mockResolvedValue(jsonResponse(detail()));

    await resolveModerationReport(7, { action: "RESOLVE_REMOVE_CONTENT", moderatorNote: " Reviewed and removed. " });

    expect(fetchMock).toHaveBeenCalledWith(expect.stringMatching(/\/api\/v1\/admin\/moderation\/reports\/7$/), expect.objectContaining({
      method: "PATCH",
      body: JSON.stringify({ action: "RESOLVE_REMOVE_CONTENT", moderatorNote: "Reviewed and removed." })
    }));
  });
});

function page<T>(content: T[]) {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages: content.length ? 1 : 0, first: true, last: true };
}

function detail() {
  return {
    reportId: 7,
    targetType: "REVIEW",
    targetId: 10,
    reason: "Harassment",
    details: null,
    status: "OPEN",
    createdAt: "2026-07-12T00:00:00Z",
    resolvedAt: null,
    target: {
      available: true,
      targetKind: "REVIEW",
      title: "Great lectures",
      content: "Clear explanations.",
      status: "APPROVED",
      professorId: 1,
      courseId: 2,
      companyId: null
    }
  };
}

function jsonResponse<T>(data: T) {
  return new Response(JSON.stringify({ success: true, message: "ok", data, errors: [], timestamp: "2026-07-12T00:00:00Z" }), {
    status: 200,
    headers: { "Content-Type": "application/json" }
  });
}

function session(role: "MODERATOR" | "ADMIN") {
  return {
    accessToken: "access-token",
    refreshToken: "refresh-token",
    tokenType: "Bearer" as const,
    expiresInSeconds: 900,
    user: {
      uuid: "11111111-1111-1111-1111-111111111111",
      fullName: "Moderator",
      email: "mod@example.com",
      role,
      verified: true,
      enabled: true
    }
  };
}
