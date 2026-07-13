import { RouteGuard } from "@/lib/auth/route-guard";
import { AdminUsersClient } from "@/features/admin/admin-users-client";

export default function AdminPage() {
  return (
    <RouteGuard roles={["ADMIN"]}>
      <AdminUsersClient />
    </RouteGuard>
  );
}
