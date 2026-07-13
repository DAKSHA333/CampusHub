import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ProfileClient, __profileTestUtils } from "@/features/profile/profile-client";
import { getCurrentUser, updateCurrentUser } from "@/lib/api/profile";
import { AuthProvider } from "@/lib/auth/auth-context";
import { tokenAdapter } from "@/lib/auth/token-adapter";
import { ApiClientError } from "@/types/api";

const replace = vi.fn();

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace })
}));

vi.mock("@/lib/api/profile", () => ({
  getCurrentUser: vi.fn(),
  updateCurrentUser: vi.fn()
}));

describe("ProfileClient", () => {
  beforeEach(() => {
    replace.mockClear();
    tokenAdapter.clearSession();
    tokenAdapter.setSession(session(user({ fullName: "Cached Student" })));
    vi.mocked(getCurrentUser).mockResolvedValue(user());
    vi.mocked(updateCurrentUser).mockResolvedValue(user({ fullName: "Updated Student" }));
  });

  afterEach(() => {
    vi.clearAllMocks();
    tokenAdapter.clearSession();
  });

  it("loads the authenticated user's profile and displays editable plus read-only account fields", async () => {
    renderProfile();

    expect(screen.getByText("Loading your profile")).toBeInTheDocument();
    expect(await screen.findByRole("heading", { name: "Test Student" })).toBeInTheDocument();
    expect(screen.getAllByText("student@example.com")).toHaveLength(2);
    expect(screen.getAllByText("STUDENT")).toHaveLength(2);
    expect(screen.getAllByText("Unverified")).toHaveLength(2);
    expect(screen.getByText("11111111-1111-1111-1111-111111111111")).toBeInTheDocument();
    expect(screen.getByLabelText("Full name")).toHaveValue("Test Student");
    expect(screen.getByLabelText("Department (optional)")).toHaveValue("Computer Engineering");
    expect(document.body).not.toHaveTextContent("access-token");
    expect(tokenAdapter.getSession()?.user.fullName).toBe("Test Student");
  });

  it("uses initials when no profile image URL is present", async () => {
    renderProfile();

    expect(await screen.findByText("TS")).toBeInTheDocument();
  });

  it("does not submit unchanged profile data", async () => {
    renderProfile();

    const save = await screen.findByRole("button", { name: "No changes to save" });
    expect(save).toBeDisabled();
    expect(updateCurrentUser).not.toHaveBeenCalled();
  });

  it("updates editable profile fields and refreshes the stored session user", async () => {
    vi.mocked(updateCurrentUser).mockResolvedValueOnce(user({ fullName: "Updated Student", department: "Information Technology" }));
    renderProfile();

    fireEvent.change(await screen.findByLabelText("Full name"), { target: { value: "Updated Student" } });
    fireEvent.change(screen.getByLabelText("Department (optional)"), { target: { value: "Information Technology" } });
    fireEvent.click(screen.getByRole("button", { name: "Save profile" }));

    await waitFor(() => expect(updateCurrentUser).toHaveBeenCalledWith(expect.objectContaining({
      fullName: "Updated Student",
      department: "Information Technology"
    }), expect.any(AbortSignal)));
    expect(await screen.findByText("Profile updated successfully")).toBeInTheDocument();
    expect(tokenAdapter.getSession()?.user.fullName).toBe("Updated Student");
  });

  it("shows frontend validation before sending invalid profile data", async () => {
    renderProfile();

    fireEvent.change(await screen.findByLabelText("Full name"), { target: { value: "A" } });
    fireEvent.click(screen.getByRole("button", { name: "Save profile" }));

    expect(await screen.findByText("Full name must be between 2 and 150 characters")).toBeInTheDocument();
    expect(updateCurrentUser).not.toHaveBeenCalled();
  });

  it("shows backend validation details without clearing the edited form", async () => {
    vi.mocked(updateCurrentUser).mockRejectedValueOnce(new ApiClientError("Validation failed", 400, ["department: Department is not supported"]));
    renderProfile();

    const department = await screen.findByLabelText("Department (optional)");
    fireEvent.change(department, { target: { value: "Aerospace" } });
    fireEvent.click(screen.getByRole("button", { name: "Save profile" }));

    expect(await screen.findByText("Validation failed")).toBeInTheDocument();
    expect(screen.getByText("Department is not supported")).toBeInTheDocument();
    expect(department).toHaveValue("Aerospace");
  });

  it("shows load errors and retries without a full page reload", async () => {
    vi.mocked(getCurrentUser)
      .mockRejectedValueOnce(new ApiClientError("Backend is unavailable", 0, ["Unable to reach CampusHub API"]))
      .mockResolvedValueOnce(user());
    renderProfile();

    expect(await screen.findByText("Could not load profile")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Retry" }));

    expect(await screen.findByRole("heading", { name: "Test Student" })).toBeInTheDocument();
    expect(getCurrentUser).toHaveBeenCalledTimes(2);
  });

  it("clears the local session and redirects when the profile request is unauthorized", async () => {
    vi.mocked(getCurrentUser).mockRejectedValueOnce(new ApiClientError("Authentication is required", 401, ["Authentication is required"]));
    renderProfile();

    await waitFor(() => expect(replace).toHaveBeenCalledWith("/login?returnTo=%2Fprofile"));
    expect(tokenAdapter.getSession()).toBeNull();
  });

  it("shows forbidden account-state errors without redirecting", async () => {
    vi.mocked(getCurrentUser).mockRejectedValueOnce(new ApiClientError("You do not have access to this resource", 403, ["Forbidden"]));
    renderProfile();

    expect(await screen.findByText("You do not have access to this resource")).toBeInTheDocument();
    expect(replace).not.toHaveBeenCalled();
  });

  it("keeps profile helper behavior aligned with backend limits", () => {
    expect(__profileTestUtils.initials("Test Student")).toBe("TS");
    expect(__profileTestUtils.validate({ fullName: "A" })).toEqual({
      fullName: "Full name must be between 2 and 150 characters"
    });
    expect(__profileTestUtils.isUnchanged({
      fullName: " Test Student ",
      phone: "+91 9876543210",
      department: "Computer Engineering",
      year: "Second Year",
      profileImageUrl: ""
    }, user())).toBe(true);
  });
});

function renderProfile() {
  return render(
    <AuthProvider>
      <ProfileClient />
    </AuthProvider>
  );
}

function session(profileUser = user()) {
  return {
    accessToken: "access-token",
    refreshToken: "refresh-token",
    tokenType: "Bearer" as const,
    expiresInSeconds: 900,
    user: profileUser
  };
}

function user(overrides: Partial<ReturnType<typeof baseUser>> = {}) {
  return {
    ...baseUser(),
    ...overrides
  };
}

function baseUser() {
  return {
    uuid: "11111111-1111-1111-1111-111111111111",
    fullName: "Test Student",
    email: "student@example.com",
    phone: "+91 9876543210",
    department: "Computer Engineering",
    year: "Second Year",
    role: "STUDENT" as const,
    verified: false,
    enabled: true,
    profileImageUrl: null,
    createdAt: "2026-07-11T09:27:36.308Z",
    updatedAt: "2026-07-11T09:27:36.308Z"
  };
}
