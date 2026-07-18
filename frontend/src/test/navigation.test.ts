import { describe, expect, it } from "vitest";
import { visibleNavigationItems } from "@/components/navigation/nav-config";

describe("visibleNavigationItems", () => {
  it("shows only public navigation for anonymous users", () => {
    expect(visibleNavigationItems().map((item) => item.label)).toEqual([
      "Home",
      "Professors",
      "Courses",
      "Notes",
      "Events",
      "Placement",
      "Marketplace",
      "Community"
    ]);
  });

  it("hides disabled feature links", () => {
    expect(visibleNavigationItems(undefined, { notes: false, events: false, marketplace: false, community: false }).map((item) => item.label)).toEqual([
      "Home",
      "Professors",
      "Courses",
      "Placement"
    ]);
  });

  it("shows moderation and admin entries by role", () => {
    expect(visibleNavigationItems("MODERATOR").map((item) => item.label)).toContain("Moderation");
    expect(visibleNavigationItems("MODERATOR").map((item) => item.label)).not.toContain("Admin");
    expect(visibleNavigationItems("MODERATOR").map((item) => item.label)).not.toContain("Analytics");
    expect(visibleNavigationItems("ADMIN").map((item) => item.label)).toEqual([
      "Home",
      "Professors",
      "Courses",
      "Notes",
      "Events",
      "Placement",
      "Marketplace",
      "Community",
      "Profile",
      "My Events",
      "My Listings",
      "Favorites",
      "Moderation",
      "Admin",
      "Analytics"
    ]);
  });
});
