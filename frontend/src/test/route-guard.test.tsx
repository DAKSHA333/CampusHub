import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { AuthProvider } from "@/lib/auth/auth-context";
import { RouteGuard } from "@/lib/auth/route-guard";
import { tokenAdapter } from "@/lib/auth/token-adapter";

vi.mock("next/navigation", () => ({
  usePathname: () => "/profile",
  useSearchParams: () => new URLSearchParams("tab=reviews")
}));

describe("RouteGuard", () => {
  it("asks anonymous users to sign in", () => {
    tokenAdapter.clearSession();

    render(
      <AuthProvider>
        <RouteGuard>
          <p>Secret profile</p>
        </RouteGuard>
      </AuthProvider>
    );

    expect(screen.getByText("Sign in to continue")).toBeInTheDocument();
    expect(screen.getByText("Go to login")).toHaveAttribute("href", "/login?returnTo=%2Fprofile%3Ftab%3Dreviews");
    expect(screen.queryByText("Secret profile")).not.toBeInTheDocument();
  });

  it("allows authenticated users", () => {
    tokenAdapter.setSession(session("STUDENT"));

    render(
      <AuthProvider>
        <RouteGuard>
          <p>Secret profile</p>
        </RouteGuard>
      </AuthProvider>
    );

    expect(screen.getByText("Secret profile")).toBeInTheDocument();
  });

  it("blocks authenticated users without the required role", () => {
    tokenAdapter.setSession(session("STUDENT"));

    render(
      <AuthProvider>
        <RouteGuard roles={["ADMIN"]}>
          <p>Admin tools</p>
        </RouteGuard>
      </AuthProvider>
    );

    expect(screen.getByText("You do not have access to this page")).toBeInTheDocument();
    expect(screen.queryByText("Admin tools")).not.toBeInTheDocument();
  });
});

function session(role: "STUDENT" | "ADMIN") {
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
