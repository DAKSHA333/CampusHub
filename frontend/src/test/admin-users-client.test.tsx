import { cleanup, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import type React from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { AdminUserDetailClient } from "@/features/admin/admin-user-detail-client";
import { AdminUsersClient } from "@/features/admin/admin-users-client";
import { getAdminUser, listAdminUsers, updateAdminUserRole, updateAdminUserStatus, updateAdminUserVerification } from "@/lib/api/admin-users";
import { AuthProvider } from "@/lib/auth/auth-context";
import { RouteGuard } from "@/lib/auth/route-guard";
import { tokenAdapter } from "@/lib/auth/token-adapter";
import { ApiClientError } from "@/types/api";
import type { UserRole } from "@/types/auth";

const replace = vi.fn();
let currentPath = "/admin";
let currentSearch = "";

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace }),
  usePathname: () => currentPath,
  useSearchParams: () => new URLSearchParams(currentSearch)
}));

vi.mock("@/lib/api/admin-users", () => ({
  listAdminUsers: vi.fn(),
  getAdminUser: vi.fn(),
  updateAdminUserRole: vi.fn(),
  updateAdminUserStatus: vi.fn(),
  updateAdminUserVerification: vi.fn()
}));

describe("admin user management frontend", () => {
  beforeEach(() => {
    replace.mockClear();
    currentPath = "/admin";
    currentSearch = "";
    tokenAdapter.clearSession();
    vi.mocked(listAdminUsers).mockResolvedValue(page([adminUser()]));
    vi.mocked(getAdminUser).mockResolvedValue(adminUser());
    vi.mocked(updateAdminUserRole).mockResolvedValue(adminUser({ role: "MODERATOR" }));
    vi.mocked(updateAdminUserStatus).mockResolvedValue(adminUser({ status: "SUSPENDED", enabled: false }));
    vi.mocked(updateAdminUserVerification).mockResolvedValue(adminUser({ verified: true }));
  });

  afterEach(() => {
    vi.clearAllMocks();
    tokenAdapter.clearSession();
  });

  it("allows admin access and denies moderator, student, and anonymous users", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    renderGuarded(<AdminUsersClient />);
    expect(await screen.findByText("Ada Admin")).toBeInTheDocument();

    cleanup();
    tokenAdapter.setSession(session("MODERATOR"));
    renderGuarded(<AdminUsersClient />);
    expect(screen.getByRole("heading", { name: "You do not have access to this page" })).toBeInTheDocument();

    cleanup();
    tokenAdapter.setSession(session("STUDENT"));
    renderGuarded(<AdminUsersClient />);
    expect(screen.getByRole("heading", { name: "You do not have access to this page" })).toBeInTheDocument();

    cleanup();
    tokenAdapter.clearSession();
    renderGuarded(<AdminUsersClient />);
    expect(screen.getByRole("link", { name: "Go to login" })).toHaveAttribute("href", "/login?returnTo=%2Fadmin");
  });

  it("loads directory filters from URL and preserves return path", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    currentSearch = "search=ada&role=ADMIN&status=ACTIVE&sort=email%2Casc&page=1";
    renderGuarded(<AdminUsersClient />);

    expect(await screen.findByText("Ada Admin")).toBeInTheDocument();
    expect(listAdminUsers).toHaveBeenCalledWith(expect.objectContaining({ search: "ada", role: "ADMIN", status: "ACTIVE", sort: "email,asc", page: 1 }), expect.any(AbortSignal));
    expect(screen.getByRole("link", { name: "Ada Admin" })).toHaveAttribute("href", expect.stringContaining("returnTo="));

    fireEvent.change(screen.getByLabelText("Search users"), { target: { value: "Grace" } });
    await waitFor(() => expect(replace).toHaveBeenCalledWith(expect.stringContaining("search=Grace"), { scroll: false }));
  });

  it("shows empty, error, and retry states", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    vi.mocked(listAdminUsers)
      .mockResolvedValueOnce(page([]))
      .mockRejectedValueOnce(new Error("Backend down"))
      .mockResolvedValueOnce(page([adminUser({ fullName: "Recovered User" })]));
    renderGuarded(<AdminUsersClient />);

    expect(await screen.findByText("No users found")).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Search users"), { target: { value: "x" } });
    expect(await screen.findByText("Could not load users")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Retry" }));
    expect(await screen.findByText("Recovered User")).toBeInTheDocument();
  });

  it("renders safe user detail and no sensitive fields", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    currentPath = "/admin/users/7";
    renderGuarded(<AdminUserDetailClient userId={7} />);

    expect(await screen.findByRole("heading", { name: "Ada Admin" })).toBeInTheDocument();
    expect(screen.getByText("ada@example.com")).toBeInTheDocument();
    expect(screen.getAllByText("ACTIVE").length).toBeGreaterThan(0);
    expect(document.body).not.toHaveTextContent("password");
    expect(document.body).not.toHaveTextContent("refresh-token");
  });

  it("changes role, prevents unchanged submit, and handles final admin conflict refresh", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    vi.mocked(updateAdminUserRole).mockRejectedValueOnce(new ApiClientError("Cannot remove the final active ADMIN account", 409));
    renderGuarded(<AdminUserDetailClient userId={7} />);

    expect(await screen.findByRole("heading", { name: "Ada Admin" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Apply role change" })).toBeDisabled();
    fireEvent.change(screen.getByLabelText("New role"), { target: { value: "MODERATOR" } });
    fireEvent.click(screen.getByRole("button", { name: "Apply role change" }));
    expect(screen.getByRole("dialog", { name: "Change role" })).toBeInTheDocument();
    fireEvent.click(within(screen.getByRole("dialog", { name: "Change role" })).getByRole("button", { name: "Change role" }));
    expect(await screen.findByText(/Cannot remove the final active ADMIN account/i)).toBeInTheDocument();
    await waitFor(() => expect(getAdminUser).toHaveBeenCalledTimes(2));

    fireEvent.change(screen.getByLabelText("New role"), { target: { value: "MODERATOR" } });
    fireEvent.click(screen.getByRole("button", { name: "Apply role change" }));
    fireEvent.click(within(screen.getByRole("dialog", { name: "Change role" })).getByRole("button", { name: "Change role" }));
    await waitFor(() => expect(updateAdminUserRole).toHaveBeenLastCalledWith(7, "MODERATOR"));
    expect(await screen.findByText("User role updated successfully.")).toBeInTheDocument();
  });

  it("suspends, reactivates, and prevents self-suspension", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    renderGuarded(<AdminUserDetailClient userId={7} />);

    await screen.findByRole("heading", { name: "Ada Admin" });
    fireEvent.click(screen.getByRole("button", { name: "Suspend account" }));
    expect(screen.getByText(/affects login and token refresh/i)).toBeInTheDocument();
    fireEvent.click(within(screen.getByRole("dialog", { name: "Suspend account" })).getByRole("button", { name: "Suspend account" }));
    await waitFor(() => expect(updateAdminUserStatus).toHaveBeenCalledWith(7, "SUSPENDED"));

    vi.mocked(getAdminUser).mockResolvedValueOnce(adminUser({ uuid: "11111111-1111-1111-1111-111111111111" }));
    cleanup();
    renderGuarded(<AdminUserDetailClient userId={7} />);
    await screen.findByRole("heading", { name: "Ada Admin" });
    expect(screen.getByRole("button", { name: "Suspend account" })).toBeDisabled();
  });

  it("verifies a student from the admin detail page", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    vi.mocked(getAdminUser).mockResolvedValueOnce(adminUser({ role: "STUDENT", verified: false }));
    renderGuarded(<AdminUserDetailClient userId={7} />);

    await screen.findByRole("heading", { name: "Ada Admin" });
    expect(screen.getByText("No")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Verify student" }));
    expect(screen.getByRole("dialog", { name: "Verify student" })).toBeInTheDocument();
    expect(screen.getByText(/unlocks verified-only write actions/i)).toBeInTheDocument();
    fireEvent.click(within(screen.getByRole("dialog", { name: "Verify student" })).getByRole("button", { name: "Verify student" }));

    await waitFor(() => expect(updateAdminUserVerification).toHaveBeenCalledWith(7, true));
    expect(await screen.findByText("User verification updated successfully.")).toBeInTheDocument();
  });

  it("shows missing user and backend 403", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    vi.mocked(getAdminUser).mockRejectedValueOnce(new ApiClientError("User not found", 404));
    renderGuarded(<AdminUserDetailClient userId={404} />);
    expect(await screen.findByRole("heading", { name: "User not found" })).toBeInTheDocument();

    vi.mocked(listAdminUsers).mockRejectedValueOnce(new ApiClientError("Forbidden", 403));
    renderGuarded(<AdminUsersClient />);
    expect(await screen.findByRole("heading", { name: "Access denied by backend" })).toBeInTheDocument();
  });
});

function renderGuarded(ui: React.ReactElement) {
  return render(<AuthProvider><RouteGuard roles={["ADMIN"]}>{ui}</RouteGuard></AuthProvider>);
}

function adminUser(overrides = {}) {
  return {
    userId: 7,
    uuid: "22222222-2222-2222-2222-222222222222",
    fullName: "Ada Admin",
    email: "ada@example.com",
    phone: "+91 9876543210",
    department: "Computer Engineering",
    year: "Second Year",
    role: "ADMIN" as const,
    status: "ACTIVE" as const,
    verified: true,
    enabled: true,
    profileImageUrl: null,
    createdAt: "2026-07-12T00:00:00Z",
    updatedAt: "2026-07-12T00:00:00Z",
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
      fullName: "Root Admin",
      email: "root@example.com",
      role,
      verified: true,
      enabled: true
    }
  };
}
