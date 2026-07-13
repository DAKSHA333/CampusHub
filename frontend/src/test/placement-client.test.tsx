import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import type React from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { CompanyDetailClient } from "@/features/placement/company-detail-client";
import { EntryDetailClient } from "@/features/placement/entry-detail-client";
import { PlacementEntryFormClient } from "@/features/placement/entry-form-client";
import { PlacementHubClient } from "@/features/placement/placement-hub-client";
import { AuthProvider } from "@/lib/auth/auth-context";
import { tokenAdapter } from "@/lib/auth/token-adapter";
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
import { createReport } from "@/lib/api/reports";
import { ApiClientError } from "@/types/api";

const replace = vi.fn();
let currentPath = "/placement";
let currentSearch = "";

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace }),
  usePathname: () => currentPath,
  useSearchParams: () => new URLSearchParams(currentSearch)
}));

vi.mock("@/lib/api/placement", () => ({
  listCompanies: vi.fn(),
  getCompany: vi.fn(),
  createPlacementEntry: vi.fn(),
  listCompanyPlacementEntries: vi.fn(),
  getPlacementEntry: vi.fn(),
  updatePlacementEntry: vi.fn(),
  deletePlacementEntry: vi.fn(),
  getHelpfulVoteState: vi.fn(),
  addHelpfulVote: vi.fn(),
  removeHelpfulVote: vi.fn()
}));

vi.mock("@/lib/api/reports", () => ({
  createReport: vi.fn()
}));

describe("placement frontend", () => {
  beforeEach(() => {
    replace.mockClear();
    currentPath = "/placement";
    currentSearch = "";
    tokenAdapter.clearSession();
    vi.mocked(listCompanies).mockResolvedValue(page([company()]));
    vi.mocked(getCompany).mockResolvedValue(company());
    vi.mocked(listCompanyPlacementEntries).mockResolvedValue(page([entry()]));
    vi.mocked(getPlacementEntry).mockResolvedValue(entry());
    vi.mocked(getHelpfulVoteState).mockResolvedValue({ entryId: 9, helpfulCount: 2, votedByCurrentUser: false });
    vi.mocked(createPlacementEntry).mockResolvedValue(entry({ id: 10 }));
    vi.mocked(updatePlacementEntry).mockResolvedValue(entry({ title: "Updated entry" }));
    vi.mocked(deletePlacementEntry).mockResolvedValue(undefined);
    vi.mocked(addHelpfulVote).mockResolvedValue({ entryId: 9, helpfulCount: 3, votedByCurrentUser: true });
    vi.mocked(removeHelpfulVote).mockResolvedValue({ entryId: 9, helpfulCount: 2, votedByCurrentUser: false });
    vi.mocked(createReport).mockResolvedValue(reportResponse());
  });

  afterEach(() => {
    vi.clearAllMocks();
    tokenAdapter.clearSession();
  });

  it("lists companies with URL-backed search and pagination", async () => {
    currentSearch = "search=goo&page=1";
    renderPublic(<PlacementHubClient />);

    expect(await screen.findByText("Google")).toBeInTheDocument();
    expect(listCompanies).toHaveBeenCalledWith(expect.objectContaining({ search: "goo", page: 1, size: 20 }), expect.any(AbortSignal));

    fireEvent.change(screen.getByLabelText("Search companies"), { target: { value: "Infosys" } });
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/placement?search=Infosys", { scroll: false }));
  });

  it("shows company detail, placement filters, and not-found states", async () => {
    currentPath = "/placement/companies/2";
    currentSearch = "type=OA&role=intern&graduationYear=2026&difficulty=3&page=1";
    renderPublic(<CompanyDetailClient companyId={2} />);

    expect(await screen.findByRole("heading", { name: "Google" })).toBeInTheDocument();
    expect(screen.getByText("Online assessment")).toBeInTheDocument();
    expect(listCompanyPlacementEntries).toHaveBeenCalledWith(2, expect.objectContaining({ type: "OA", role: "intern", graduationYear: 2026, difficulty: 3, page: 1 }), expect.any(AbortSignal));

    vi.mocked(getCompany).mockRejectedValueOnce(new ApiClientError("Company not found", 404));
    renderPublic(<CompanyDetailClient companyId={404} />);
    expect(await screen.findByRole("heading", { name: "Company not found" })).toBeInTheDocument();
  });

  it("shows entry detail, helpful count, anonymous vote redirect, and no owner controls", async () => {
    currentPath = "/placement/entries/9";
    renderPublic(<EntryDetailClient entryId={9} />);

    expect(await screen.findByRole("heading", { name: "Online assessment" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Mark helpful (2)" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Report placement entry 9" })).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: /edit/i })).not.toBeInTheDocument();
    expect(document.body).not.toHaveTextContent("student@example.com");

    fireEvent.click(screen.getByRole("button", { name: "Mark helpful (2)" }));
    expect(replace).toHaveBeenCalledWith("/login?returnTo=%2Fplacement%2Fentries%2F9");
  });

  it("reports a placement entry and keeps the entry visible", async () => {
    tokenAdapter.setSession(session());
    currentPath = "/placement/entries/9";
    renderPublic(<EntryDetailClient entryId={9} />);

    await screen.findByRole("heading", { name: "Online assessment" });
    fireEvent.click(screen.getByRole("button", { name: "Report placement entry 9" }));
    const form = await screen.findByRole("form", { name: "Report content form" });
    fireEvent.change(within(form).getAllByRole("textbox")[0], { target: { value: "Spam" } });
    fireEvent.click(screen.getByRole("button", { name: "Submit report" }));

    await waitFor(() => expect(createReport).toHaveBeenCalledWith(expect.objectContaining({ targetType: "PLACEMENT_ENTRY", targetId: 9, reason: "Spam" })));
    expect(await screen.findByText("Report submitted. The content remains visible while moderators review it.")).toBeInTheDocument();
    expect(screen.getByText("Arrays and aptitude.")).toBeInTheDocument();
    expect(document.body).not.toHaveTextContent("reporter");
  });

  it("votes and unvotes when authenticated", async () => {
    tokenAdapter.setSession(session());
    renderPublic(<EntryDetailClient entryId={9} />);

    fireEvent.click(await screen.findByRole("button", { name: "Mark helpful (2)" }));
    expect(await screen.findByText("Marked helpful")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Remove helpful (3)" })).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Remove helpful (3)" }));
    expect(await screen.findByText("Helpful vote removed")).toBeInTheDocument();
  });

  it("creates a placement entry with validation and preserves backend errors", async () => {
    tokenAdapter.setSession(session());
    currentPath = "/placement/new";
    renderPublic(<PlacementEntryFormClient mode="create" />);

    await screen.findByText("Google");
    fireEvent.click(screen.getByRole("button", { name: "Create entry" }));
    expect(await screen.findByText("Company is required")).toBeInTheDocument();
    expect(createPlacementEntry).not.toHaveBeenCalled();

    fillForm();
    fireEvent.click(screen.getByRole("button", { name: "Create entry" }));
    await waitFor(() => expect(createPlacementEntry).toHaveBeenCalledWith(2, expect.objectContaining({ entryType: "OA", role: "Software Engineer Intern" })));
    expect(replace).toHaveBeenCalledWith("/placement/entries/10");
  });

  it("handles edit, 403, delete cancellation, and delete success", async () => {
    tokenAdapter.setSession(session());
    currentPath = "/placement/entries/9/edit";
    vi.mocked(updatePlacementEntry).mockRejectedValueOnce(new ApiClientError("Only the contributor can update the entry", 403));
    renderPublic(<PlacementEntryFormClient entryId={9} mode="edit" />);

    expect(await screen.findByDisplayValue("Online assessment")).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Title"), { target: { value: "Updated entry" } });
    fireEvent.click(screen.getByRole("button", { name: "Save changes" }));
    expect(await screen.findByText("Only the contributor can update the entry")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Delete entry" }));
    expect(screen.getByRole("dialog", { name: "Delete placement entry?" })).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Cancel" }));
    expect(screen.queryByRole("dialog", { name: "Delete placement entry?" })).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Delete entry" }));
    fireEvent.click(within(screen.getByRole("dialog", { name: "Delete placement entry?" })).getByRole("button", { name: "Delete" }));
    await waitFor(() => expect(deletePlacementEntry).toHaveBeenCalledWith(9));
    expect(replace).toHaveBeenCalledWith("/placement/companies/2");
  });
});

function renderPublic(ui: React.ReactElement) {
  return render(<AuthProvider>{ui}</AuthProvider>);
}

function fillForm() {
  const form = screen.getByRole("form", { name: "Placement entry form" });
  fireEvent.change(within(form).getAllByRole("combobox")[0], { target: { value: "2" } });
  fireEvent.change(within(form).getAllByRole("combobox")[1], { target: { value: "OA" } });
  fireEvent.change(within(form).getAllByRole("textbox")[0], { target: { value: "Software Engineer Intern" } });
  fireEvent.change(within(form).getByPlaceholderText("2026"), { target: { value: "2026" } });
  fireEvent.change(within(form).getAllByRole("combobox")[2], { target: { value: "3" } });
  fireEvent.change(within(form).getAllByRole("textbox")[1], { target: { value: "Online assessment" } });
  fireEvent.change(within(form).getAllByRole("textbox")[2], { target: { value: "Arrays and aptitude." } });
}

function company(overrides = {}) {
  return {
    id: 2,
    name: "Google",
    website: "https://google.com",
    industry: "Technology",
    description: "Search and cloud company",
    active: true,
    createdAt: "2026-07-12T00:00:00Z",
    updatedAt: "2026-07-12T00:00:00Z",
    ...overrides
  };
}

function entry(overrides = {}) {
  return {
    id: 9,
    company: { id: 2, name: "Google", industry: "Technology" },
    entryType: "OA" as const,
    role: "Software Engineer Intern",
    graduationYear: 2026,
    difficulty: 3,
    title: "Online assessment",
    content: "Arrays and aptitude.",
    status: "APPROVED" as const,
    helpfulCount: 2,
    createdAt: "2026-07-12T00:00:00Z",
    updatedAt: "2026-07-12T00:00:00Z",
    ...overrides
  };
}

function page<T>(content: T[]) {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages: content.length ? 1 : 0, first: true, last: true };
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

function reportResponse() {
  return {
    reportId: 1,
    targetType: "PLACEMENT_ENTRY" as const,
    targetId: 9,
    reason: "Spam",
    details: null,
    status: "OPEN" as const,
    createdAt: "2026-07-12T00:00:00Z"
  };
}
