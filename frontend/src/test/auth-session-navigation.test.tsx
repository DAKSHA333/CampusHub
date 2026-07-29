import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { AppShell } from "@/components/navigation/app-shell";
import { AuthProvider } from "@/lib/auth/auth-context";
import { RouteGuard } from "@/lib/auth/route-guard";
import { logout } from "@/lib/api/auth";
import { tokenAdapter } from "@/lib/auth/token-adapter";

const push = vi.fn();

vi.mock("next/navigation", () => ({
  usePathname: () => "/",
  useSearchParams: () => new URLSearchParams(),
  useRouter: () => ({ push, replace: vi.fn() })
}));

vi.mock("@/lib/api/auth", () => ({
  login: vi.fn(),
  register: vi.fn(),
  logout: vi.fn()
}));

describe("auth session and navigation", () => {
  beforeEach(() => {
    push.mockClear();
    tokenAdapter.clearSession();
    vi.mocked(logout).mockResolvedValue(undefined);
  });

  afterEach(() => {
    vi.clearAllMocks();
    tokenAdapter.clearSession();
  });

  it("restores a session and shows student navigation", () => {
    tokenAdapter.setSession(session("STUDENT"));

    render(<AuthProvider><AppShell><p>Dashboard</p></AppShell></AuthProvider>);

    expect(screen.getByText("STUDENT")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Account menu" }));
    expect(screen.getByText("Profile")).toBeInTheDocument();
    expect(screen.queryByText("Moderation")).not.toBeInTheDocument();
    expect(screen.queryByText("Admin")).not.toBeInTheDocument();
  });

  it("shows moderator and admin navigation by role", () => {
    tokenAdapter.setSession(session("MODERATOR"));
    const { unmount } = render(<AuthProvider><AppShell><p>Dashboard</p></AppShell></AuthProvider>);
    expect(screen.getByText("Moderation")).toBeInTheDocument();
    expect(screen.queryByText("Admin")).not.toBeInTheDocument();
    unmount();

    tokenAdapter.setSession(session("ADMIN"));
    render(<AuthProvider><AppShell><p>Dashboard</p></AppShell></AuthProvider>);
    expect(screen.getByText("Admin")).toBeInTheDocument();
  });

  it("logout clears session and redirects even if backend logout fails", async () => {
    tokenAdapter.setSession(session("ADMIN"));
    vi.mocked(logout).mockRejectedValueOnce(new Error("offline"));

    render(<AuthProvider><AppShell><p>Secret dashboard</p></AppShell></AuthProvider>);
    fireEvent.click(screen.getByRole("button", { name: "Account menu" }));
    fireEvent.click(screen.getByRole("menuitem", { name: "Logout" }));

    await waitFor(() => expect(push).toHaveBeenCalledWith("/login"));
    expect(tokenAdapter.getSession()).toBeNull();
  });

  it("does not show protected content after session is cleared", async () => {
    tokenAdapter.clearSession();

    render(
      <AuthProvider>
        <RouteGuard roles={["ADMIN"]}>
          <p>Admin secret</p>
        </RouteGuard>
      </AuthProvider>
    );

    expect(screen.queryByText("Admin secret")).not.toBeInTheDocument();
    expect(screen.getByText("Sign in to continue")).toBeInTheDocument();
  });
});

function session(role: "STUDENT" | "MODERATOR" | "ADMIN") {
  return {
    accessToken: "access-token",
    refreshToken: "refresh-token",
    tokenType: "Bearer" as const,
    expiresInSeconds: 900,
    user: {
      uuid: "11111111-1111-1111-1111-111111111111",
      fullName: "Test User",
      email: "test@example.com",
      role,
      verified: false,
      enabled: true
    }
  };
}
