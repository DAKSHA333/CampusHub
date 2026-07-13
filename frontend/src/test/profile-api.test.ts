import { afterEach, describe, expect, it, vi } from "vitest";
import { getCurrentUser, updateCurrentUser } from "@/lib/api/profile";
import { tokenAdapter } from "@/lib/auth/token-adapter";

describe("profile API", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    tokenAdapter.clearSession();
  });

  it("loads the current user from the backend /users/me endpoint", async () => {
    tokenAdapter.setSession(session());
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse(200, successEnvelope(user())));
    vi.stubGlobal("fetch", fetchMock);

    await expect(getCurrentUser()).resolves.toMatchObject({ email: "student@example.com" });

    expect(fetchMock).toHaveBeenCalledTimes(1);
    expect(String(fetchMock.mock.calls[0][0])).toContain("/users/me");
    const init = fetchMock.mock.calls[0][1] as RequestInit;
    expect(init.method).toBeUndefined();
    expect((init.headers as Headers).get("Authorization")).toBe("Bearer access-token");
  });

  it("updates supported editable fields and trims string values before sending", async () => {
    tokenAdapter.setSession(session());
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse(200, successEnvelope(user({ fullName: "Updated Student" }))));
    vi.stubGlobal("fetch", fetchMock);

    await updateCurrentUser({
      fullName: "  Updated Student  ",
      phone: "  +91 9876543210  ",
      department: "  Computer Engineering  ",
      year: "  Second Year  ",
      profileImageUrl: "  https://example.com/avatar.png  "
    });

    expect(String(fetchMock.mock.calls[0][0])).toContain("/users/me");
    const init = fetchMock.mock.calls[0][1] as RequestInit;
    expect(init.method).toBe("PUT");
    expect(JSON.parse(String(init.body))).toEqual({
      fullName: "Updated Student",
      phone: "+91 9876543210",
      department: "Computer Engineering",
      year: "Second Year",
      profileImageUrl: "https://example.com/avatar.png"
    });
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

function session() {
  return {
    accessToken: "access-token",
    refreshToken: "refresh-token",
    tokenType: "Bearer" as const,
    expiresInSeconds: 900,
    user: user()
  };
}

function user(overrides: Partial<ReturnType<typeof baseUser>> = {}) {
  return {
    ...baseUser(),
    ...overrides
  };
}

function baseUser() {
  return {
    uuid: "11111111-1111-1111-1111-111111111111",
    fullName: "Test Student",
    email: "student@example.com",
    phone: "+91 9876543210",
    department: "Computer Engineering",
    year: "Second Year",
    role: "STUDENT" as const,
    verified: false,
    enabled: true,
    profileImageUrl: null,
    createdAt: "2026-07-11T09:27:36.308Z",
    updatedAt: "2026-07-11T09:27:36.308Z"
  };
}
