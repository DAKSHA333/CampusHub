import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import type React from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { CourseCatalogClient, ProfessorCatalogClient } from "@/features/academics/catalog-client";
import { AuthProvider } from "@/lib/auth/auth-context";
import { tokenAdapter } from "@/lib/auth/token-adapter";
import { listCourses, listProfessors } from "@/lib/api/academics";
import type { PageResponse } from "@/types/api";
import type { Professor } from "@/types/academics";

const replace = vi.fn();
let currentPath = "/professors";
let currentSearch = "";

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace }),
  usePathname: () => currentPath,
  useSearchParams: () => new URLSearchParams(currentSearch)
}));

vi.mock("@/lib/api/academics", () => ({
  listProfessors: vi.fn(),
  listCourses: vi.fn()
}));

describe("catalog clients", () => {
  beforeEach(() => {
    replace.mockClear();
    currentPath = "/professors";
    currentSearch = "";
    tokenAdapter.clearSession();
    vi.mocked(listProfessors).mockResolvedValue(page([professor()]));
    vi.mocked(listCourses).mockResolvedValue(page([course()]));
  });

  afterEach(() => {
    vi.clearAllMocks();
    tokenAdapter.clearSession();
  });

  it("renders professor catalog publicly with backend default pagination", async () => {
    renderPublic(<ProfessorCatalogClient />);

    expect(await screen.findByText("Ada Lovelace")).toBeInTheDocument();
    expect(screen.getByText("Professor - Computer Engineering")).toBeInTheDocument();
    expect(listProfessors).toHaveBeenCalledWith(
      expect.objectContaining({ page: 0, size: 20 }),
      expect.any(AbortSignal)
    );
    expect(document.body).not.toHaveTextContent("access-token");
  });

  it("supports professor search, department filtering, URL sync, and combined filters", async () => {
    renderPublic(<ProfessorCatalogClient />);
    await screen.findByText("Ada Lovelace");

    fireEvent.change(screen.getByLabelText("Search by professor name"), { target: { value: "  Ada  " } });
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/professors?name=Ada", { scroll: false }));
    await waitFor(() => expect(listProfessors).toHaveBeenLastCalledWith(
      expect.objectContaining({ name: "Ada", page: 0, size: 20 }),
      expect.any(AbortSignal)
    ));

    const department = screen.getByLabelText("Department");
    expect(department).toHaveDisplayValue("All departments");
    expect(screen.getByRole("option", { name: "Computer Engineering" })).toBeInTheDocument();
    fireEvent.change(department, { target: { value: "Computer Engineering" } });
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/professors?name=Ada&department=Computer+Engineering", { scroll: false }));
    await waitFor(() => expect(listProfessors).toHaveBeenLastCalledWith(
      expect.objectContaining({ name: "Ada", department: "Computer Engineering", page: 0, size: 20 }),
      expect.any(AbortSignal)
    ));
  });

  it("preserves filters while paging and clears only search filters", async () => {
    currentSearch = "name=Ada&department=Computer%20Engineering&page=1&size=50";
    vi.mocked(listProfessors).mockResolvedValueOnce(page([professor()], { page: 1, size: 50, first: false, last: false, totalPages: 3 }));
    renderPublic(<ProfessorCatalogClient />);

    expect(await screen.findByText("Ada Lovelace")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Go to page 3" }));
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/professors?name=Ada&department=Computer+Engineering&page=2&size=50", { scroll: false }));

    fireEvent.click(screen.getByText("Clear filters"));
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/professors?size=50", { scroll: false }));
  });

  it("handles no catalog data, no matches, backend errors, and retry", async () => {
    vi.mocked(listProfessors)
      .mockResolvedValueOnce(page([], { totalElements: 0, totalPages: 0 }))
      .mockResolvedValueOnce(page([], { totalElements: 0, totalPages: 0 }))
      .mockRejectedValueOnce(new Error("Backend down"))
      .mockResolvedValueOnce(page([professor({ fullName: "Grace Hopper" })]));

    renderPublic(<ProfessorCatalogClient />);
    expect(await screen.findByText("No professors available")).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText("Search by professor name"), { target: { value: "Grace" } });
    expect(await screen.findByText("No matching professors")).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText("Search by professor name"), { target: { value: "Grace Hopper" } });
    expect(await screen.findByText("Could not load professor catalog")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Retry" }));
    expect(await screen.findByText("Grace Hopper")).toBeInTheDocument();
  });

  it("does not let stale professor search responses replace newer results", async () => {
    const first = deferred<PageResponse<Professor>>();
    const second = deferred<PageResponse<Professor>>();
    vi.mocked(listProfessors)
      .mockReturnValueOnce(first.promise)
      .mockReturnValueOnce(second.promise);

    renderPublic(<ProfessorCatalogClient />);
    fireEvent.change(screen.getByLabelText("Search by professor name"), { target: { value: "Grace" } });
    await waitFor(() => expect(listProfessors).toHaveBeenCalledTimes(2));

    second.resolve(pageShape([professor({ fullName: "Grace Hopper" })]));
    expect(await screen.findByText("Grace Hopper")).toBeInTheDocument();
    first.resolve(pageShape([professor({ fullName: "Ada Lovelace" })]));

    await waitFor(() => expect(screen.queryByText("Ada Lovelace")).not.toBeInTheDocument());
  });

  it("clamps oversized backend page-size URL values to 100", async () => {
    currentSearch = "size=500";
    renderPublic(<ProfessorCatalogClient />);

    await screen.findByText("Ada Lovelace");
    expect(listProfessors).toHaveBeenCalledWith(
      expect.objectContaining({ size: 100 }),
      expect.any(AbortSignal)
    );
    expect(screen.getByLabelText("Page size")).toHaveValue("100");
  });

  it("renders course catalog with search, department filtering, and public access", async () => {
    currentPath = "/courses";
    renderPublic(<CourseCatalogClient />);

    expect(await screen.findByText("Data Structures")).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Search by course code or title"), { target: { value: " CS101 " } });
    fireEvent.change(screen.getByLabelText("Department"), { target: { value: "Computer Engineering" } });

    await waitFor(() => expect(replace).toHaveBeenCalledWith("/courses?search=CS101&department=Computer+Engineering", { scroll: false }));
    await waitFor(() => expect(listCourses).toHaveBeenLastCalledWith(
      expect.objectContaining({ search: "CS101", department: "Computer Engineering", page: 0, size: 20 }),
      expect.any(AbortSignal)
    ));
    expect(tokenAdapter.getSession()).toBeNull();
  });
});

function renderPublic(ui: React.ReactElement) {
  return render(<AuthProvider>{ui}</AuthProvider>);
}

function page<T>(content: T[], overrides: Partial<ReturnType<typeof pageShape<T>>> = {}) {
  return { ...pageShape(content), ...overrides };
}

function pageShape<T>(content: T[]) {
  return {
    content,
    page: 0,
    size: 20,
    totalElements: content.length,
    totalPages: content.length ? 1 : 0,
    first: true,
    last: true
  };
}

function professor(overrides: Partial<ReturnType<typeof professorShape>> = {}) {
  return {
    ...professorShape(),
    ...overrides
  };
}

function professorShape() {
  return {
    id: 1,
    fullName: "Ada Lovelace",
    department: "Computer Engineering",
    designation: "Professor",
    email: "ada@example.com",
    bio: "Algorithms",
    averageRating: "4.50",
    reviewCount: 2,
    active: true,
    createdAt: "2026-07-12T00:00:00Z",
    updatedAt: "2026-07-12T00:00:00Z"
  };
}

function course() {
  return {
    id: 2,
    code: "CS101",
    title: "Data Structures",
    department: "Computer Engineering",
    credits: 4,
    active: true,
    createdAt: "2026-07-12T00:00:00Z",
    updatedAt: "2026-07-12T00:00:00Z"
  };
}

function deferred<T>() {
  let resolve!: (value: T) => void;
  const promise = new Promise<T>((res) => {
    resolve = res;
  });
  return { promise, resolve };
}
