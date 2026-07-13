import { afterEach, describe, expect, it, vi } from "vitest";
import { apiRequest } from "@/lib/api/client";
import { authenticatedApiRequest } from "@/lib/api/client";
import { tokenAdapter } from "@/lib/auth/token-adapter";
import { ApiClientError } from "@/types/api";

describe("apiRequest", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    tokenAdapter.clearSession();
  });

  it("returns data from a successful ApiResponse", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(jsonResponse(200, {
      success: true,
      message: "ok",
      data: { id: 1 },
      errors: [],
      timestamp: "2026-07-12T00:00:00Z"
    })));

    await expect(apiRequest<{ id: number }>("/api/v1/professors/1")).resolves.toEqual({ id: 1 });
  });

  it("supports 204 responses", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(new Response(null, { status: 204 })));

    await expect(apiRequest<void>("/api/v1/reviews/1", { method: "DELETE" })).resolves.toBeUndefined();
  });

  it("throws stable errors for backend envelopes", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(jsonResponse(409, {
      success: false,
      message: "Duplicate",
      data: null,
      errors: ["Already exists"],
      timestamp: "2026-07-12T00:00:00Z"
    })));

    await expect(apiRequest("/api/v1/reports", { method: "POST" })).rejects.toMatchObject({
      status: 409,
      message: "Duplicate",
      errors: ["Already exists"]
    } satisfies Partial<ApiClientError>);
  });

  it("maps network failures to an unavailable backend error", async () => {
    vi.stubGlobal("fetch", vi.fn().mockRejectedValue(new TypeError("failed")));

    await expect(apiRequest("/api/v1/courses")).rejects.toMatchObject({
      status: 0,
      message: "Backend is unavailable"
    });
  });

  it("passes abort signals and bearer tokens to fetch", async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse(200, {
      success: true,
      message: "ok",
      data: null,
      errors: [],
      timestamp: "2026-07-12T00:00:00Z"
    }));
    vi.stubGlobal("fetch", fetchMock);
    const controller = new AbortController();

    await apiRequest("/users/me", { signal: controller.signal, accessToken: "token" });

    const init = fetchMock.mock.calls[0][1] as RequestInit;
    expect(init.signal).toBe(controller.signal);
    expect((init.headers as Headers).get("Authorization")).toBe("Bearer token");
  });

  it("refreshes once for simultaneous 401 responses and retries each request once", async () => {
    tokenAdapter.setSession(session("old-access", "refresh-token"));
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(jsonResponse(401, errorEnvelope("Unauthorized")))
      .mockResolvedValueOnce(jsonResponse(401, errorEnvelope("Unauthorized")))
      .mockResolvedValueOnce(jsonResponse(200, successEnvelope(session("new-access", "new-refresh"))))
      .mockResolvedValueOnce(jsonResponse(200, successEnvelope({ value: "first" })))
      .mockResolvedValueOnce(jsonResponse(200, successEnvelope({ value: "second" })));
    vi.stubGlobal("fetch", fetchMock);

    await expect(Promise.all([
      authenticatedApiRequest<{ value: string }>("/users/me"),
      authenticatedApiRequest<{ value: string }>("/api/v1/admin/users")
    ])).resolves.toEqual([{ value: "first" }, { value: "second" }]);

    expect(fetchMock.mock.calls.filter(([url]) => String(url).includes("/auth/refresh"))).toHaveLength(1);
    expect(tokenAdapter.getAccessToken()).toBe("new-access");
  });

  it("clears the session when refresh fails", async () => {
    tokenAdapter.setSession(session("old-access", "refresh-token"));
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(jsonResponse(401, errorEnvelope("Unauthorized")))
      .mockResolvedValueOnce(jsonResponse(400, errorEnvelope("Refresh token is revoked")));
    vi.stubGlobal("fetch", fetchMock);

    await expect(authenticatedApiRequest("/users/me")).rejects.toMatchObject({ message: "Refresh token is revoked" });
    expect(tokenAdapter.getSession()).toBeNull();
  });
});

function jsonResponse(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json"
    }
  });
}

function successEnvelope(data: unknown) {
  return {
    success: true,
    message: "ok",
    data,
    errors: [],
    timestamp: "2026-07-12T00:00:00Z"
  };
}

function errorEnvelope(message: string) {
  return {
    success: false,
    message,
    data: null,
    errors: [message],
    timestamp: "2026-07-12T00:00:00Z"
  };
}

function session(accessToken: string, refreshToken: string) {
  return {
    accessToken,
    refreshToken,
    tokenType: "Bearer" as const,
    expiresInSeconds: 900,
    user: {
      uuid: "11111111-1111-1111-1111-111111111111",
      fullName: "Test User",
      email: "test@example.com",
      role: "STUDENT" as const,
      verified: false,
      enabled: true
    }
  };
}
