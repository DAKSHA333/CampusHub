import { afterEach, describe, expect, it, vi } from "vitest";
import {
  addHelpfulVote,
  createPlacementEntry,
  deletePlacementEntry,
  getCompany,
  getHelpfulVoteState,
  getPlacementEntry,
  listCompanies,
  listCompanyPlacementEntries,
  removeHelpfulVote,
  updatePlacementEntry
} from "@/lib/api/placement";
import { tokenAdapter } from "@/lib/auth/token-adapter";

describe("placement API", () => {
  afterEach(() => {
    vi.restoreAllMocks();
    tokenAdapter.clearSession();
  });

  it("uses public company and placement-entry browsing endpoints", async () => {
    const fetchMock = vi.spyOn(globalThis, "fetch").mockImplementation(() => Promise.resolve(jsonResponse(page([]))));

    await listCompanies({ search: " google ", page: 1, size: 50 });
    await getCompany(2);
    await listCompanyPlacementEntries(2, { type: "OA", role: " intern ", graduationYear: 2026, difficulty: 3, page: 1, size: 20 });
    await getPlacementEntry(9);
    await getHelpfulVoteState(9, false);

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/v1\/placement\/companies\?search=google&page=1&size=50$/);
    expect(fetchMock.mock.calls[1][0]).toMatch(/\/api\/v1\/placement\/companies\/2$/);
    expect(fetchMock.mock.calls[2][0]).toMatch(/\/api\/v1\/placement\/companies\/2\/entries\?type=OA&role=intern&graduationYear=2026&difficulty=3&page=1&size=20$/);
    expect(fetchMock.mock.calls[3][0]).toMatch(/\/api\/v1\/placement\/entries\/9$/);
    expect(fetchMock.mock.calls[4][0]).toMatch(/\/api\/v1\/placement\/entries\/9\/helpful$/);
  });

  it("uses authenticated create, update, delete, and helpful endpoints", async () => {
    tokenAdapter.setSession(session());
    const fetchMock = vi.spyOn(globalThis, "fetch").mockImplementation(() => Promise.resolve(jsonResponse({})));

    await createPlacementEntry(2, payload());
    await updatePlacementEntry(9, payload({ role: " Software Engineer " }));
    await deletePlacementEntry(9);
    await getHelpfulVoteState(9, true);
    await addHelpfulVote(9);
    await removeHelpfulVote(9);

    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/v1\/placement\/companies\/2\/entries$/);
    expect(fetchMock).toHaveBeenNthCalledWith(1, expect.any(String), expect.objectContaining({
      method: "POST",
      body: JSON.stringify(payload())
    }));
    expect(fetchMock.mock.calls[1][0]).toMatch(/\/api\/v1\/placement\/entries\/9$/);
    expect(fetchMock).toHaveBeenNthCalledWith(2, expect.any(String), expect.objectContaining({
      method: "PUT",
      body: JSON.stringify(payload({ role: "Software Engineer" }))
    }));
    expect(fetchMock).toHaveBeenNthCalledWith(3, expect.stringMatching(/\/api\/v1\/placement\/entries\/9$/), expect.objectContaining({ method: "DELETE" }));
    expect(fetchMock).toHaveBeenNthCalledWith(4, expect.stringMatching(/\/api\/v1\/placement\/entries\/9\/helpful$/), expect.objectContaining({ headers: expect.any(Headers) }));
    expect(fetchMock).toHaveBeenNthCalledWith(5, expect.stringMatching(/\/api\/v1\/placement\/entries\/9\/helpful$/), expect.objectContaining({ method: "POST" }));
    expect(fetchMock).toHaveBeenNthCalledWith(6, expect.stringMatching(/\/api\/v1\/placement\/entries\/9\/helpful$/), expect.objectContaining({ method: "DELETE" }));
  });
});

function payload(overrides = {}) {
  return {
    entryType: "OA" as const,
    role: "Software Engineer Intern",
    graduationYear: 2026,
    difficulty: 3,
    title: "Online assessment",
    content: "Arrays and aptitude.",
    ...overrides
  };
}

function page<T>(content: T[]) {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages: content.length ? 1 : 0, first: true, last: true };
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
      fullName: "Test Student",
      email: "student@example.com",
      role: "STUDENT" as const,
      verified: false,
      enabled: true
    }
  };
}
