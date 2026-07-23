import { afterEach, describe, expect, it, vi } from "vitest";
import { getCourse, getProfessor, listCourseProfessors, listCourses, listProfessorCourses, listProfessors } from "@/lib/api/academics";

describe("academics API", () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("uses real backend paths and normalizes blank filters", async () => {
    const fetchMock = vi.fn().mockImplementation(() => Promise.resolve(jsonResponse({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0, first: true, last: true })));
    vi.stubGlobal("fetch", fetchMock);

    await listProfessors({ name: " Ada ", department: " ", page: 2, size: 20 });
    await listCourses({ search: " CS101 ", department: "Engineering", page: 0, size: 20 });

    expect(fetchMock.mock.calls[0][0]).toContain("/api/v1/professors?name=Ada&page=2&size=20");
    expect(fetchMock.mock.calls[1][0]).toContain("/api/v1/courses?search=CS101&department=Engineering&page=0&size=20");
  });

  it("uses detail, professor-course, and course-professor endpoints exactly", async () => {
    const fetchMock = vi.fn().mockImplementation(() => Promise.resolve(jsonResponse({})));
    vi.stubGlobal("fetch", fetchMock);

    await getProfessor(7);
    await getCourse(9);
    await listProfessorCourses(7, { page: 1, size: 20 });
    await listCourseProfessors(9, { page: 2, size: 20 });

    expect(fetchMock.mock.calls[0][0]).toContain("/api/v1/professors/7");
    expect(fetchMock.mock.calls[1][0]).toContain("/api/v1/courses/9");
    expect(fetchMock.mock.calls[2][0]).toContain("/api/v1/professors/7/courses?page=1&size=20");
    expect(fetchMock.mock.calls[3][0]).toContain("/api/v1/courses/9/professors?page=2&size=20");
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
