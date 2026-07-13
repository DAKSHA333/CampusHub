import { afterEach, describe, expect, it, vi } from "vitest";
import { getAdminAnalyticsSummary } from "@/lib/api/admin-analytics";
import { tokenAdapter } from "@/lib/auth/token-adapter";

describe("admin analytics API", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    tokenAdapter.clearSession();
  });

  it("uses the admin analytics summary endpoint with ISO date params", async () => {
    tokenAdapter.setSession(session());
    const fetchMock = vi.spyOn(globalThis, "fetch").mockImplementation(() => Promise.resolve(jsonResponse(summary())));

    await getAdminAnalyticsSummary({ from: "2026-07-01", to: "2026-07-12" });

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/v1\/admin\/analytics\/summary\?from=2026-07-01&to=2026-07-12$/);
    expect(fetchMock.mock.calls[0][1]).toEqual(expect.objectContaining({
      headers: expect.any(Headers)
    }));
    expect((fetchMock.mock.calls[0][1]?.headers as Headers).get("Authorization")).toBe("Bearer access-token");
  });

  it("omits blank analytics params", async () => {
    tokenAdapter.setSession(session());
    const fetchMock = vi.spyOn(globalThis, "fetch").mockImplementation(() => Promise.resolve(jsonResponse(summary())));

    await getAdminAnalyticsSummary({ from: " ", to: "" });

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/v1\/admin\/analytics\/summary$/);
  });
});

function summary() {
  return {
    from: "2026-07-01",
    to: "2026-07-12",
    generatedAt: "2026-07-12T00:00:00Z"
  };
}

function jsonResponse<T>(data: T) {
  return new Response(JSON.stringify({ success: true, message: "ok", data, errors: [], timestamp: "2026-07-12T00:00:00Z" }), {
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
      fullName: "Root Admin",
      email: "root@example.com",
      role: "ADMIN" as const,
      verified: true,
      enabled: true
    }
  };
}
