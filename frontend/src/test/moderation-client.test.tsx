import { cleanup, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import type React from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ModerationDetailClient } from "@/features/moderation/moderation-detail-client";
import { ModerationQueueClient } from "@/features/moderation/moderation-queue-client";
import { getModerationReport, listModerationReports, resolveModerationReport } from "@/lib/api/moderation";
import { AuthProvider } from "@/lib/auth/auth-context";
import { RouteGuard } from "@/lib/auth/route-guard";
import { tokenAdapter } from "@/lib/auth/token-adapter";
import { ApiClientError } from "@/types/api";
import type { UserRole } from "@/types/auth";

const replace = vi.fn();
let currentPath = "/moderation";
let currentSearch = "";

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace }),
  usePathname: () => currentPath,
  useSearchParams: () => new URLSearchParams(currentSearch)
}));

vi.mock("@/lib/api/moderation", () => ({
  listModerationReports: vi.fn(),
  getModerationReport: vi.fn(),
  resolveModerationReport: vi.fn()
}));

describe("moderation frontend", () => {
  beforeEach(() => {
    replace.mockClear();
    currentPath = "/moderation";
    currentSearch = "";
    tokenAdapter.clearSession();
    vi.mocked(listModerationReports).mockResolvedValue(page([summary()]));
    vi.mocked(getModerationReport).mockResolvedValue(detail());
    vi.mocked(resolveModerationReport).mockResolvedValue(detail({ status: "RESOLVED", resolvedAt: "2026-07-12T01:00:00Z" }));
  });

  afterEach(() => {
    vi.clearAllMocks();
    tokenAdapter.clearSession();
  });

  it("allows moderator and admin access while denying anonymous and student users", async () => {
    tokenAdapter.setSession(session("MODERATOR"));
    renderGuarded(<ModerationQueueClient />);
    expect(await screen.findByText("Report #7")).toBeInTheDocument();

    tokenAdapter.setSession(session("ADMIN"));
    renderGuarded(<ModerationQueueClient />);
    expect(await screen.findByText("Report #7")).toBeInTheDocument();

    cleanup();
    tokenAdapter.setSession(session("STUDENT"));
    renderGuarded(<ModerationQueueClient />);
    expect(screen.getByRole("heading", { name: "You do not have access to this page" })).toBeInTheDocument();

    cleanup();
    tokenAdapter.clearSession();
    renderGuarded(<ModerationQueueClient />);
    expect(screen.getByRole("link", { name: "Go to login" })).toHaveAttribute("href", "/login?returnTo=%2Fmoderation");
  });

  it("loads queue filters from URL, paginates, and preserves return path links", async () => {
    tokenAdapter.setSession(session("MODERATOR"));
    currentSearch = "status=OPEN&targetType=REVIEW&createdFrom=2026-07-12T00%3A00%3A00Z&createdTo=2026-07-13T00%3A00%3A00Z&page=1";
    renderGuarded(<ModerationQueueClient />);

    expect(await screen.findByText("Harassment")).toBeInTheDocument();
    expect(listModerationReports).toHaveBeenCalledWith(expect.objectContaining({
      status: "OPEN",
      targetType: "REVIEW",
      createdFrom: "2026-07-12T00:00:00Z",
      createdTo: "2026-07-13T00:00:00Z",
      page: 1
    }), expect.any(AbortSignal));
    expect(screen.getByRole("link", { name: "Report #7" })).toHaveAttribute("href", expect.stringContaining("returnTo="));

    fireEvent.change(screen.getByLabelText("Status"), { target: { value: "RESOLVED" } });
    await waitFor(() => expect(replace).toHaveBeenCalledWith(expect.stringContaining("status=RESOLVED"), { scroll: false }));
  });

  it("shows empty, error, and retry states", async () => {
    tokenAdapter.setSession(session("MODERATOR"));
    vi.mocked(listModerationReports)
      .mockResolvedValueOnce(page([]))
      .mockRejectedValueOnce(new Error("Backend down"))
      .mockResolvedValueOnce(page([summary({ reason: "Recovered" })]));
    renderGuarded(<ModerationQueueClient />);

    expect(await screen.findByText("No reports in the queue")).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Created from"), { target: { value: "2026-07-12T00:00:00Z" } });
    expect(await screen.findByText("Could not load moderation reports")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Retry" }));
    expect(await screen.findByText("Recovered")).toBeInTheDocument();
  });

  it("renders review and placement target previews plus missing target state", async () => {
    tokenAdapter.setSession(session("MODERATOR"));
    currentPath = "/moderation/reports/7";
    renderGuarded(<ModerationDetailClient reportId={7} />);

    expect(await screen.findByRole("heading", { name: "Report #7" })).toBeInTheDocument();
    expect(screen.getByText("Clear explanations.")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Open public target" })).toHaveAttribute("href", "/professors/1");

    cleanup();
    vi.mocked(getModerationReport).mockResolvedValueOnce(detail({
      targetType: "PLACEMENT_ENTRY",
      targetId: 9,
      target: { ...detail().target, targetKind: "PLACEMENT_ENTRY", companyId: 2, professorId: null, courseId: null, title: "Online assessment" }
    }));
    renderGuarded(<ModerationDetailClient reportId={8} />);
    expect(await screen.findByRole("link", { name: "Open public target" })).toHaveAttribute("href", "/placement/entries/9");

    cleanup();
    vi.mocked(getModerationReport).mockResolvedValueOnce(detail({ target: { ...detail().target, available: false, status: "DELETED", title: null, content: null } }));
    renderGuarded(<ModerationDetailClient reportId={9} />);
    expect(await screen.findByText(/is no longer available/i)).toBeInTheDocument();
  });

  it("confirms keep, cancel, remove, and handles 409 refresh", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    currentPath = "/moderation/reports/7";
    vi.mocked(resolveModerationReport)
      .mockRejectedValueOnce(new ApiClientError("Report has already been resolved", 409))
      .mockResolvedValueOnce(detail({ status: "RESOLVED", resolvedAt: "2026-07-12T01:00:00Z" }));
    renderGuarded(<ModerationDetailClient reportId={7} />);

    await screen.findByRole("heading", { name: "Report #7" });
    fireEvent.click(screen.getByRole("button", { name: "Keep content" }));
    expect(screen.getByRole("dialog", { name: "Keep content" })).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Cancel" }));
    expect(resolveModerationReport).not.toHaveBeenCalled();

    fireEvent.click(screen.getByRole("button", { name: "Remove content" }));
    expect(screen.getByText(/destructive backend action RESOLVE_REMOVE_CONTENT/i)).toBeInTheDocument();
    let dialog = screen.getByRole("dialog", { name: "Remove content" });
    fireEvent.change(within(dialog).getByRole("textbox"), { target: { value: "Remove unsafe content." } });
    fireEvent.click(within(dialog).getByRole("button", { name: "Remove content" }));
    expect(await screen.findByText(/Another moderator already handled this report/i)).toBeInTheDocument();
    await waitFor(() => expect(getModerationReport).toHaveBeenCalledTimes(2));

    fireEvent.click(screen.getByRole("button", { name: "Remove content" }));
    dialog = screen.getByRole("dialog", { name: "Remove content" });
    fireEvent.click(within(dialog).getByRole("button", { name: "Remove content" }));
    await waitFor(() => expect(resolveModerationReport).toHaveBeenLastCalledWith(7, expect.objectContaining({ action: "RESOLVE_REMOVE_CONTENT" })));
    expect(await screen.findByText("Remove content completed.")).toBeInTheDocument();
  });

  it("handles missing report and backend 403", async () => {
    tokenAdapter.setSession(session("MODERATOR"));
    vi.mocked(getModerationReport).mockRejectedValueOnce(new ApiClientError("Report not found", 404));
    renderGuarded(<ModerationDetailClient reportId={404} />);
    expect(await screen.findByRole("heading", { name: "Report not found" })).toBeInTheDocument();

    vi.mocked(listModerationReports).mockRejectedValueOnce(new ApiClientError("Forbidden", 403));
    renderGuarded(<ModerationQueueClient />);
    expect(await screen.findByRole("heading", { name: "Access denied by backend" })).toBeInTheDocument();
  });
});

function renderGuarded(ui: React.ReactElement) {
  return renderPublic(<RouteGuard roles={["MODERATOR", "ADMIN"]}>{ui}</RouteGuard>);
}

function renderPublic(ui: React.ReactElement) {
  return render(<AuthProvider>{ui}</AuthProvider>);
}

function summary(overrides = {}) {
  return {
    reportId: 7,
    targetType: "REVIEW" as const,
    targetId: 10,
    reason: "Harassment",
    status: "OPEN" as const,
    createdAt: "2026-07-12T00:00:00Z",
    ...overrides
  };
}

function detail(overrides = {}) {
  return {
    ...summary(),
    details: "Personal attack in review.",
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
    },
    ...overrides
  };
}

function page<T>(content: T[]) {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages: content.length ? 1 : 0, first: true, last: true };
}

function session(role: UserRole) {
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
