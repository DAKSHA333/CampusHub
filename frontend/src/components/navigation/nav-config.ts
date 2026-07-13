import type { UserRole } from "@/types/auth";

export type NavigationItem = {
  label: string;
  href: string;
  roles?: UserRole[];
};

export const navigationItems: NavigationItem[] = [
  { label: "Home", href: "/" },
  { label: "Professors", href: "/professors" },
  { label: "Courses", href: "/courses" },
  { label: "Placement", href: "/placement" },
  { label: "Profile", href: "/profile", roles: ["STUDENT", "FACULTY", "MODERATOR", "ADMIN"] },
  { label: "Moderation", href: "/moderation", roles: ["MODERATOR", "ADMIN"] },
  { label: "Admin", href: "/admin", roles: ["ADMIN"] },
  { label: "Analytics", href: "/admin/analytics", roles: ["ADMIN"] }
];

export function visibleNavigationItems(role?: UserRole): NavigationItem[] {
  return navigationItems.filter((item) => !item.roles || (role ? item.roles.includes(role) : false));
}
