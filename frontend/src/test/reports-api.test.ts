import { afterEach, describe, expect, it, vi } from "vitest";
import { createReport } from "@/lib/api/reports";
import { tokenAdapter } from "@/lib/auth/token-adapter";

describe("reports API", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    tokenAdapter.clearSession();
  });

  it("posts authenticated reports with trimmed free-text reason and details", async () => {
    tokenAdapter.setSession(session());
    const fetchMock = vi.spyOn(globalThis, "fetch").mockResolvedValue(jsonResponse({ reportId: 1 }));

    await createReport({
      targetType: "REVIEW",
      targetId: 10,
      reason: " Harassment ",
      details: " Personal attacks "
    });

    expect(fetchMock).toHaveBeenCalledWith(expect.stringMatching(/\/api\/v1\/reports$/), expect.objectContaining({
      method: "POST",
      body: JSON.stringify({
        targetType: "REVIEW",
        targetId: 10,
        reason: "Harassment",
        details: "Personal attacks"
      })
    }));
  });

  it("omits empty optional details", async () => {
    tokenAdapter.setSession(session());
    const fetchMock = vi.spyOn(globalThis, "fetch").mockResolvedValue(jsonResponse({ reportId: 2 }));

    await createReport({
      targetType: "PLACEMENT_ENTRY",
      targetId: 9,
      reason: "Spam",
      details: "   "
    });

    expect(fetchMock).toHaveBeenCalledWith(expect.any(String), expect.objectContaining({
      body: JSON.stringify({
        targetType: "PLACEMENT_ENTRY",
        targetId: 9,
        reason: "Spam"
      })
    }));
  });
});

function jsonResponse<T>(data: T) {
  return new Response(JSON.stringify({ success: true, message: "ok", data, errors: [], timestamp: "2026-07-12T00:00:00Z" }), {
    status: 201,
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
