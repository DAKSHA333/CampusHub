import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import type React from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ListingDetailClient } from "@/features/marketplace/listing-detail-client";
import { ListingFormClient } from "@/features/marketplace/listing-form-client";
import { MarketplaceClient } from "@/features/marketplace/marketplace-client";
import {
  createMarketplaceListing,
  favoriteMarketplaceListing,
  getMarketplaceListing,
  listMarketplaceListings,
  listMyMarketplaceFavorites,
  listMyMarketplaceListings,
  removeMarketplaceFavorite,
  updateMarketplaceListing,
  updateMarketplaceStatus
} from "@/lib/api/marketplace";
import { AuthProvider } from "@/lib/auth/auth-context";
import { tokenAdapter } from "@/lib/auth/token-adapter";

const push = vi.fn();
let currentPath = "/marketplace";
let currentSearch = "";

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push }),
  usePathname: () => currentPath,
  useSearchParams: () => new URLSearchParams(currentSearch)
}));

vi.mock("@/lib/api/marketplace", () => ({
  listMarketplaceListings: vi.fn(),
  listMyMarketplaceListings: vi.fn(),
  listMyMarketplaceFavorites: vi.fn(),
  getMarketplaceListing: vi.fn(),
  createMarketplaceListing: vi.fn(),
  updateMarketplaceListing: vi.fn(),
  updateMarketplaceStatus: vi.fn(),
  favoriteMarketplaceListing: vi.fn(),
  removeMarketplaceFavorite: vi.fn()
}));

describe("marketplace frontend", () => {
  beforeEach(() => {
    push.mockClear();
    currentPath = "/marketplace";
    currentSearch = "";
    tokenAdapter.clearSession();
    vi.mocked(listMarketplaceListings).mockResolvedValue(page([listing({ ownedByCurrentUser: false })]));
    vi.mocked(listMyMarketplaceListings).mockResolvedValue(page([listing({ ownedByCurrentUser: true })]));
    vi.mocked(listMyMarketplaceFavorites).mockResolvedValue(page([listing({ favoritedByCurrentUser: true })]));
    vi.mocked(getMarketplaceListing).mockResolvedValue(listing({ ownedByCurrentUser: true }));
    vi.mocked(createMarketplaceListing).mockResolvedValue(listing({ id: 12 }));
    vi.mocked(updateMarketplaceListing).mockResolvedValue(listing({ id: 7, title: "Updated calculator", status: "ACTIVE" }));
    vi.mocked(updateMarketplaceStatus).mockResolvedValue(listing({ id: 7, title: "Updated calculator", status: "SOLD" }));
    vi.mocked(favoriteMarketplaceListing).mockResolvedValue(listing({ favoritedByCurrentUser: true, favoriteCount: 2 }));
    vi.mocked(removeMarketplaceFavorite).mockResolvedValue(undefined);
  });

  afterEach(() => {
    vi.clearAllMocks();
    tokenAdapter.clearSession();
  });

  it("shows edit actions on the current user's listings", async () => {
    tokenAdapter.setSession(session());

    renderWithAuth(<MarketplaceClient mode="mine" />);

    expect(await screen.findByText("Scientific Calculator")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "View" })).toHaveAttribute("href", "/marketplace/7");
    expect(screen.getByRole("link", { name: "Edit listing" })).toHaveAttribute("href", "/marketplace/7/edit");
  });

  it("does not show edit actions on public listings for non-owners", async () => {
    renderWithAuth(<MarketplaceClient />);

    expect(await screen.findByText("Scientific Calculator")).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "Edit listing" })).not.toBeInTheDocument();
  });

  it("shows an edit link on listing detail only for the owner", async () => {
    tokenAdapter.setSession(session());
    currentPath = "/marketplace/7";

    renderWithAuth(<ListingDetailClient listingId={7} />);

    expect(await screen.findByRole("heading", { name: "Scientific Calculator" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Edit listing" })).toHaveAttribute("href", "/marketplace/7/edit");

    vi.mocked(getMarketplaceListing).mockResolvedValueOnce(listing({ ownedByCurrentUser: false }));
    renderWithAuth(<ListingDetailClient listingId={7} />);
    await waitFor(() => expect(screen.getAllByRole("heading", { name: "Scientific Calculator" })).toHaveLength(2));
    expect(screen.getAllByRole("link", { name: "Edit listing" })).toHaveLength(1);
  });

  it("loads and updates an existing listing, including status", async () => {
    tokenAdapter.setSession(session());
    currentPath = "/marketplace/7/edit";

    renderWithAuth(<ListingFormClient listingId={7} mode="edit" />);

    expect(await screen.findByDisplayValue("Scientific Calculator")).toBeInTheDocument();
    const form = screen.getByRole("form", { name: "Marketplace listing form" });
    fireEvent.change(within(form).getByLabelText("Title"), { target: { value: "Updated calculator" } });
    fireEvent.change(within(form).getByLabelText("Price"), { target: { value: "500" } });
    fireEvent.change(within(form).getByLabelText("Status"), { target: { value: "SOLD" } });
    fireEvent.click(screen.getByRole("button", { name: "Save changes" }));

    await waitFor(() => expect(updateMarketplaceListing).toHaveBeenCalledWith(7, expect.objectContaining({
      title: "Updated calculator",
      price: 500,
      contactValue: "seller@example.com"
    })));
    await waitFor(() => expect(updateMarketplaceStatus).toHaveBeenCalledWith(7, "SOLD"));
    expect(push).toHaveBeenCalledWith("/marketplace/7");
  });

  it("creates a marketplace listing from the shared form", async () => {
    tokenAdapter.setSession(session());
    currentPath = "/marketplace/new";

    renderWithAuth(<ListingFormClient />);

    const form = screen.getByRole("form", { name: "Marketplace listing form" });
    fireEvent.change(within(form).getByLabelText("Title"), { target: { value: "Engineering textbook" } });
    fireEvent.change(within(form).getByLabelText("Description"), { target: { value: "Used for one semester." } });
    fireEvent.change(within(form).getByLabelText("Price"), { target: { value: "400" } });
    fireEvent.change(within(form).getByLabelText("Contact value"), { target: { value: "seller@example.com" } });
    fireEvent.click(screen.getByRole("button", { name: "Save listing" }));

    await waitFor(() => expect(createMarketplaceListing).toHaveBeenCalledWith(expect.objectContaining({
      title: "Engineering textbook",
      price: 400
    })));
    expect(push).toHaveBeenCalledWith("/marketplace/12");
  });
});

function renderWithAuth(ui: React.ReactElement) {
  return render(<AuthProvider>{ui}</AuthProvider>);
}

function listing(overrides = {}) {
  return {
    id: 7,
    sellerName: "Test Student",
    title: "Scientific Calculator",
    description: "Casio calculator in good condition.",
    category: "ELECTRONICS" as const,
    price: 650,
    currency: "INR",
    condition: "GOOD" as const,
    location: "Campus gate",
    contactMethod: "EMAIL" as const,
    contactValue: "seller@example.com",
    imageUrls: [],
    status: "ACTIVE" as const,
    favoriteCount: 1,
    favoritedByCurrentUser: false,
    ownedByCurrentUser: true,
    createdAt: "2026-07-12T00:00:00Z",
    updatedAt: "2026-07-12T00:00:00Z",
    ...overrides
  };
}

function page<T>(content: T[]) {
  return { content, page: 0, size: 12, totalElements: content.length, totalPages: content.length ? 1 : 0, first: true, last: true };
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
      verified: true,
      enabled: true
    }
  };
}
