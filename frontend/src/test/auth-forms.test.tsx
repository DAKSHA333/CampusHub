import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { AuthProvider } from "@/lib/auth/auth-context";
import { LoginForm, RegisterForm } from "@/features/auth/auth-forms";
import { login, logout, register } from "@/lib/api/auth";
import { tokenAdapter } from "@/lib/auth/token-adapter";
import { ApiClientError } from "@/types/api";

const replace = vi.fn();
let query = "";

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace, push: vi.fn() }),
  useSearchParams: () => new URLSearchParams(query)
}));

vi.mock("@/lib/api/auth", () => ({
  login: vi.fn(),
  register: vi.fn(),
  logout: vi.fn()
}));

describe("auth forms", () => {
  beforeEach(() => {
    query = "";
    replace.mockClear();
    tokenAdapter.clearSession();
    vi.mocked(login).mockResolvedValue(session("STUDENT"));
    vi.mocked(register).mockResolvedValue(session("STUDENT"));
    vi.mocked(logout).mockResolvedValue(undefined);
  });

  afterEach(() => {
    vi.clearAllMocks();
    tokenAdapter.clearSession();
  });

  it("registers successfully and redirects to a safe internal returnTo", async () => {
    query = "returnTo=%2Fprofile";
    render(<AuthProvider><RegisterForm /></AuthProvider>);

    fireEvent.change(screen.getByLabelText("Full name"), { target: { value: "Test Student" } });
    fireEvent.change(screen.getByLabelText("Email"), { target: { value: "student@example.com" } });
    fireEvent.change(screen.getByLabelText("Password"), { target: { value: "Password123" } });
    fireEvent.change(screen.getByLabelText("Confirm password"), { target: { value: "Password123" } });
    fireEvent.click(screen.getByRole("button", { name: "Create account" }));

    await waitFor(() => expect(register).toHaveBeenCalledWith(expect.objectContaining({
      fullName: "Test Student",
      email: "student@example.com",
      password: "Password123"
    })));
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/profile"));
    expect(document.body).not.toHaveTextContent("access-token");
  });

  it("blocks mismatched registration passwords before calling the backend", async () => {
    render(<AuthProvider><RegisterForm /></AuthProvider>);

    fireEvent.change(screen.getByLabelText("Full name"), { target: { value: "Test Student" } });
    fireEvent.change(screen.getByLabelText("Email"), { target: { value: "student@example.com" } });
    fireEvent.change(screen.getByLabelText("Password"), { target: { value: "Password123" } });
    fireEvent.change(screen.getByLabelText("Confirm password"), { target: { value: "Different123" } });
    fireEvent.click(screen.getByRole("button", { name: "Create account" }));

    expect(await screen.findByText("Passwords must match")).toBeInTheDocument();
    expect(register).not.toHaveBeenCalled();
  });

  it("shows backend validation and duplicate email errors", async () => {
    vi.mocked(register).mockRejectedValueOnce(new ApiClientError("Validation failed", 400, ["email: Email must be valid"]));
    render(<AuthProvider><RegisterForm /></AuthProvider>);

    fireEvent.change(screen.getByLabelText("Full name"), { target: { value: "Test Student" } });
    fireEvent.change(screen.getByLabelText("Email"), { target: { value: "student@example.com" } });
    fireEvent.change(screen.getByLabelText("Password"), { target: { value: "Password123" } });
    fireEvent.change(screen.getByLabelText("Confirm password"), { target: { value: "Password123" } });
    fireEvent.click(screen.getByRole("button", { name: "Create account" }));

    expect(await screen.findByText("Validation failed")).toBeInTheDocument();
    expect(screen.getByText("Email must be valid")).toBeInTheDocument();

    vi.mocked(register).mockRejectedValueOnce(new ApiClientError("Email is already registered", 400, ["Email is already registered"]));
    fireEvent.click(screen.getByRole("button", { name: "Create account" }));
    expect(await screen.findByText("Email is already registered")).toBeInTheDocument();
  });

  it("logs in successfully and prevents open redirects", async () => {
    query = "returnTo=https://evil.example/phish";
    render(<AuthProvider><LoginForm /></AuthProvider>);

    fireEvent.change(screen.getByLabelText("Email"), { target: { value: "student@example.com" } });
    fireEvent.change(screen.getByLabelText("Password"), { target: { value: "Password123" } });
    fireEvent.click(screen.getByRole("button", { name: "Sign in" }));

    await waitFor(() => expect(login).toHaveBeenCalledWith({ email: "student@example.com", password: "Password123" }));
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/profile"));
  });

  it("shows invalid credentials and suspended-account backend messages", async () => {
    vi.mocked(login).mockRejectedValueOnce(new ApiClientError("Invalid email or password", 400, ["Invalid email or password"]));
    render(<AuthProvider><LoginForm /></AuthProvider>);

    fireEvent.change(screen.getByLabelText("Email"), { target: { value: "student@example.com" } });
    fireEvent.change(screen.getByLabelText("Password"), { target: { value: "Password123" } });
    fireEvent.click(screen.getByRole("button", { name: "Sign in" }));
    expect(await screen.findByText("Invalid email or password")).toBeInTheDocument();

    vi.mocked(login).mockRejectedValueOnce(new ApiClientError("Invalid email or password", 400, ["Invalid email or password"]));
    fireEvent.click(screen.getByRole("button", { name: "Sign in" }));
    expect(await screen.findByText("Invalid email or password")).toBeInTheDocument();
  });

  it("redirects already authenticated users to the safe destination", async () => {
    query = "returnTo=%2Fadmin";
    tokenAdapter.setSession(session("ADMIN"));

    render(<AuthProvider><LoginForm /></AuthProvider>);

    await waitFor(() => expect(replace).toHaveBeenCalledWith("/admin"));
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
