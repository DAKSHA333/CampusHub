import type { UserRole } from "@/types/auth";

export type NavigationItem = {
  label: string;
  href: string;
  roles?: UserRole[];
  featureKey?: string;
};

export const navigationItems: NavigationItem[] = [
  { label: "Home", href: "/" },
  { label: "Professors", href: "/professors" },
  { label: "Courses", href: "/courses" },
  { label: "Notes", href: "/notes", featureKey: "notes" },
  { label: "Events", href: "/events", featureKey: "events" },
  { label: "Placement", href: "/placement" },
  { label: "Marketplace", href: "/marketplace", featureKey: "marketplace" },
  { label: "Community", href: "/community", featureKey: "community" },
  { label: "Profile", href: "/profile", roles: ["STUDENT", "FACULTY", "MODERATOR", "ADMIN"] },
  { label: "My Events", href: "/my-events", roles: ["STUDENT", "FACULTY", "MODERATOR", "ADMIN"], featureKey: "events" },
  { label: "My Listings", href: "/my-listings", roles: ["STUDENT", "FACULTY", "MODERATOR", "ADMIN"], featureKey: "marketplace" },
  { label: "Favorites", href: "/marketplace/favorites", roles: ["STUDENT", "FACULTY", "MODERATOR", "ADMIN"], featureKey: "marketplace" },
  { label: "Moderation", href: "/moderation", roles: ["MODERATOR", "ADMIN"] },
  { label: "Admin", href: "/admin", roles: ["ADMIN"] },
  { label: "Analytics", href: "/admin/analytics", roles: ["ADMIN"] }
];

export function visibleNavigationItems(role?: UserRole, features: Record<string, boolean> = {}): NavigationItem[] {
  return navigationItems.filter((item) => {
    if (item.roles && (!role || !item.roles.includes(role))) {
      return false;
    }
    return !item.featureKey || features[item.featureKey] !== false;
  });
}
