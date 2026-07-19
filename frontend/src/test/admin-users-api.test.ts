import { afterEach, describe, expect, it, vi } from "vitest";
import { getAdminUser, listAdminUsers, updateAdminUserRole, updateAdminUserStatus, updateAdminUserVerification } from "@/lib/api/admin-users";
import { tokenAdapter } from "@/lib/auth/token-adapter";

describe("admin users API", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    tokenAdapter.clearSession();
  });

  it("uses admin user directory and detail endpoints with filters", async () => {
    tokenAdapter.setSession(session());
    const fetchMock = vi.spyOn(globalThis, "fetch").mockImplementation(() => Promise.resolve(jsonResponse(page([]))));

    await listAdminUsers({ role: "ADMIN", status: "ACTIVE", search: " ada ", page: 1, size: 50, sort: "email,asc" });
    await getAdminUser(7);

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/v1\/admin\/users\?role=ADMIN&status=ACTIVE&search=ada&page=1&size=50&sort=email%2Casc$/);
    expect(fetchMock.mock.calls[1][0]).toMatch(/\/api\/v1\/admin\/users\/7$/);
  });

  it("patches role, status, and verification endpoints", async () => {
    tokenAdapter.setSession(session());
    const fetchMock = vi.spyOn(globalThis, "fetch").mockImplementation(() => Promise.resolve(jsonResponse(user())));

    await updateAdminUserRole(7, "MODERATOR");
    await updateAdminUserStatus(7, "SUSPENDED");
    await updateAdminUserVerification(7, true);

    expect(fetchMock).toHaveBeenNthCalledWith(1, expect.stringMatching(/\/api\/v1\/admin\/users\/7\/role$/), expect.objectContaining({
      method: "PATCH",
      body: JSON.stringify({ role: "MODERATOR" })
    }));
    expect(fetchMock).toHaveBeenNthCalledWith(2, expect.stringMatching(/\/api\/v1\/admin\/users\/7\/status$/), expect.objectContaining({
      method: "PATCH",
      body: JSON.stringify({ status: "SUSPENDED" })
    }));
    expect(fetchMock).toHaveBeenNthCalledWith(3, expect.stringMatching(/\/api\/v1\/admin\/users\/7\/verification$/), expect.objectContaining({
      method: "PATCH",
      body: JSON.stringify({ verified: true })
    }));
  });
});

function page<T>(content: T[]) {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages: content.length ? 1 : 0, first: true, last: true };
}

function user() {
  return {
    userId: 7,
    uuid: "22222222-2222-2222-2222-222222222222",
    fullName: "Ada Admin",
    email: "ada@example.com",
    phone: null,
    department: null,
    year: null,
    role: "ADMIN",
    status: "ACTIVE",
    verified: true,
    enabled: true,
    profileImageUrl: null,
    createdAt: "2026-07-12T00:00:00Z",
    updatedAt: "2026-07-12T00:00:00Z"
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
