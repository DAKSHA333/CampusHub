import { cleanup, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import type React from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { AdminAnalyticsClient } from "@/features/admin/admin-analytics-client";
import { getAdminAnalyticsSummary } from "@/lib/api/admin-analytics";
import { AuthProvider } from "@/lib/auth/auth-context";
import { RouteGuard } from "@/lib/auth/route-guard";
import { tokenAdapter } from "@/lib/auth/token-adapter";
import { ApiClientError } from "@/types/api";
import type { AdminAnalyticsSummary } from "@/types/admin";
import type { UserRole } from "@/types/auth";

const replace = vi.fn();
let currentPath = "/admin/analytics";
let currentSearch = "";

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace }),
  usePathname: () => currentPath,
  useSearchParams: () => new URLSearchParams(currentSearch)
}));

vi.mock("@/lib/api/admin-analytics", () => ({
  getAdminAnalyticsSummary: vi.fn()
}));

describe("admin analytics dashboard", () => {
  beforeEach(() => {
    replace.mockClear();
    currentPath = "/admin/analytics";
    currentSearch = "";
    tokenAdapter.clearSession();
    vi.mocked(getAdminAnalyticsSummary).mockResolvedValue(summary());
  });

  afterEach(() => {
    vi.clearAllMocks();
    tokenAdapter.clearSession();
    cleanup();
  });

  it("allows admin access and denies moderator, student, and anonymous users", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    renderGuarded(<AdminAnalyticsClient />);
    expect(await screen.findByRole("heading", { name: "Admin Analytics" })).toBeInTheDocument();
    expect(await screen.findByText("Total users")).toBeInTheDocument();

    cleanup();
    tokenAdapter.setSession(session("MODERATOR"));
    renderGuarded(<AdminAnalyticsClient />);
    expect(screen.getByRole("heading", { name: "You do not have access to this page" })).toBeInTheDocument();

    cleanup();
    tokenAdapter.setSession(session("STUDENT"));
    renderGuarded(<AdminAnalyticsClient />);
    expect(screen.getByRole("heading", { name: "You do not have access to this page" })).toBeInTheDocument();

    cleanup();
    tokenAdapter.clearSession();
    renderGuarded(<AdminAnalyticsClient />);
    expect(screen.getByRole("link", { name: "Go to login" })).toHaveAttribute("href", "/login?returnTo=%2Fadmin%2Fanalytics");
  });

  it("requests the documented default range and keeps it in the URL", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    renderGuarded(<AdminAnalyticsClient />);
    const defaultRange = rangeForDays(30);

    await waitFor(() => expect(getAdminAnalyticsSummary).toHaveBeenCalledWith({
      from: defaultRange.from,
      to: defaultRange.to
    }, expect.any(AbortSignal)));
    expect(replace).toHaveBeenCalledWith(`/admin/analytics?from=${defaultRange.from}&to=${defaultRange.to}`, { scroll: false });
  });

  it("loads explicit URL dates and applies quick ranges", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    currentSearch = "from=2026-07-01&to=2026-07-12";
    renderGuarded(<AdminAnalyticsClient />);
    const sevenDays = rangeForDays(7);
    const defaultRange = rangeForDays(30);

    await waitFor(() => expect(getAdminAnalyticsSummary).toHaveBeenCalledWith({
      from: "2026-07-01",
      to: "2026-07-12"
    }, expect.any(AbortSignal)));
    expect(screen.getByLabelText("From")).toHaveValue("2026-07-01");

    fireEvent.click(screen.getByRole("button", { name: "Last 7 days" }));
    await waitFor(() => expect(replace).toHaveBeenCalledWith(`/admin/analytics?from=${sevenDays.from}&to=${sevenDays.to}`, { scroll: false }));

    fireEvent.click(screen.getByRole("button", { name: "Reset" }));
    await waitFor(() => expect(replace).toHaveBeenCalledWith(`/admin/analytics?from=${defaultRange.from}&to=${defaultRange.to}`, { scroll: false }));
  });

  it("validates reversed and excessive ranges before requesting", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    renderGuarded(<AdminAnalyticsClient />);
    await screen.findByText("Total users");
    vi.mocked(getAdminAnalyticsSummary).mockClear();

    fireEvent.change(screen.getByLabelText("From"), { target: { value: addDays(rangeForDays(30).to, 1) } });
    expect(await screen.findByText("From date must be before or equal to to date.")).toBeInTheDocument();
    expect(getAdminAnalyticsSummary).not.toHaveBeenCalled();

    fireEvent.change(screen.getByLabelText("From"), { target: { value: "2025-01-01" } });
    fireEvent.change(screen.getByLabelText("To"), { target: { value: "2026-07-13" } });
    expect(await screen.findByText("Date range must be at most 365 days.")).toBeInTheDocument();
    expect(getAdminAnalyticsSummary).not.toHaveBeenCalled();
  });

  it("renders returned metrics only, grouped values, chart, table, and safe aggregate data", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    vi.mocked(getAdminAnalyticsSummary).mockResolvedValueOnce(summary({
      totalCourses: undefined,
      reportsCreatedDaily: [
        { date: "2026-07-10", count: 0 },
        { date: "2026-07-11", count: 2 }
      ]
    }));
    renderGuarded(<AdminAnalyticsClient />);

    expect(await screen.findByText("Total users")).toBeInTheDocument();
    expect(screen.queryByText("Total courses")).not.toBeInTheDocument();
    expect(screen.getAllByText("Selected range").length).toBeGreaterThan(0);
    expect(screen.getByText("STUDENT")).toBeInTheDocument();
    expect(screen.getByText("OPEN")).toBeInTheDocument();
    expect(screen.getByRole("img", { name: "Reports created per day" })).toBeInTheDocument();
    fireEvent.click(screen.getByText("Show chart data table"));
    expect(within(screen.getByRole("table")).getByText("2026-07-11")).toBeInTheDocument();
    expect(document.body).not.toHaveTextContent("student@example.com");
    expect(document.body).not.toHaveTextContent("password");
  });

  it("shows all-zero activity, network retry, backend 400, 401 redirect, 403 access error, and ignores stale responses", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    vi.mocked(getAdminAnalyticsSummary).mockResolvedValueOnce(summary({ reportsCreatedDaily: [{ date: "2026-07-10", count: 0 }] }));
    renderGuarded(<AdminAnalyticsClient />);
    expect(await screen.findByText("No report activity was recorded in this range.")).toBeInTheDocument();

    cleanup();
    vi.mocked(getAdminAnalyticsSummary)
      .mockRejectedValueOnce(new Error("Backend down"))
      .mockResolvedValueOnce(summary({ totalUsers: 99 }));
    renderGuarded(<AdminAnalyticsClient />);
    expect(await screen.findByText("Could not load analytics")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Retry" }));
    expect(await screen.findByText("99")).toBeInTheDocument();

    cleanup();
    vi.mocked(getAdminAnalyticsSummary).mockRejectedValueOnce(new ApiClientError("from must be before or equal to to", 400, ["from must be before or equal to to"]));
    renderGuarded(<AdminAnalyticsClient />);
    expect(await screen.findByText("from must be before or equal to to")).toBeInTheDocument();

    cleanup();
    vi.mocked(getAdminAnalyticsSummary).mockRejectedValueOnce(new ApiClientError("Authentication is required", 401));
    renderGuarded(<AdminAnalyticsClient />);
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/login?returnTo=%2Fadmin%2Fanalytics"));

    cleanup();
    tokenAdapter.setSession(session("ADMIN"));
    vi.mocked(getAdminAnalyticsSummary).mockRejectedValueOnce(new ApiClientError("Forbidden", 403));
    renderGuarded(<AdminAnalyticsClient />);
    expect(await screen.findByRole("heading", { name: "Access denied by backend" })).toBeInTheDocument();

    cleanup();
    let resolveFirst!: (value: AdminAnalyticsSummary) => void;
    vi.mocked(getAdminAnalyticsSummary)
      .mockImplementationOnce(() => new Promise((resolve) => { resolveFirst = resolve; }))
      .mockResolvedValueOnce(summary({ totalUsers: 77 }));
    renderGuarded(<AdminAnalyticsClient />);
    fireEvent.change(screen.getByLabelText("From"), { target: { value: "2026-07-01" } });
    expect(await screen.findByText("77")).toBeInTheDocument();
    resolveFirst(summary({ totalUsers: 12 }));
    await waitFor(() => expect(screen.queryByText("12")).not.toBeInTheDocument());
  });
});

function renderGuarded(ui: React.ReactElement) {
  return render(<AuthProvider><RouteGuard roles={["ADMIN"]}>{ui}</RouteGuard></AuthProvider>);
}

function summary(overrides: Partial<AdminAnalyticsSummary> = {}): AdminAnalyticsSummary {
  return {
    from: "2026-07-01",
    to: "2026-07-12",
    generatedAt: "2026-07-12T10:00:00Z",
    totalUsers: 10,
    newUsersInRange: 2,
    usersByRole: [{ key: "STUDENT", count: 8 }, { key: "ADMIN", count: 2 }],
    usersByStatus: [{ key: "ACTIVE", count: 9 }],
    totalProfessors: 3,
    totalCourses: 4,
    totalReviews: 5,
    reviewsCreatedInRange: 1,
    averageOverallRating: 4.25,
    totalCompanies: 6,
    totalPlacementEntries: 7,
    placementEntriesCreatedInRange: 2,
    placementEntriesByType: [{ key: "OA", count: 3 }],
    totalHelpfulVotes: 8,
    totalReports: 9,
    reportsCreatedInRange: 3,
    pendingReports: 4,
    reportsByStatus: [{ key: "OPEN", count: 4 }],
    moderationActionsInRange: 1,
    reportsCreatedDaily: [{ date: "2026-07-10", count: 1 }, { date: "2026-07-11", count: 2 }],
    ...overrides
  };
}

function session(role: UserRole) {
  return {
    accessToken: "access-token",
    refreshToken: "refresh-token",
    tokenType: "Bearer" as const,
    expiresInSeconds: 900,
    user: {
      uuid: "11111111-1111-1111-1111-111111111111",
      fullName: "Root Admin",
      email: "root@example.com",
      role,
      verified: true,
      enabled: true
    }
  };
}

function rangeForDays(days: number) {
  const now = new Date();
  const to = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()));
  const from = new Date(to);
  from.setUTCDate(to.getUTCDate() - days + 1);
  return { from: from.toISOString().slice(0, 10), to: to.toISOString().slice(0, 10) };
}

function addDays(date: string, days: number) {
  const value = new Date(`${date}T00:00:00Z`);
  value.setUTCDate(value.getUTCDate() + days);
  return value.toISOString().slice(0, 10);
}
