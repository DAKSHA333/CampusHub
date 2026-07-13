import { AdminUserDetailClient } from "@/features/admin/admin-user-detail-client";
import { RouteGuard } from "@/lib/auth/route-guard";

export default async function AdminUserPage({ params }: { params: Promise<{ userId: string }> }) {
  const { userId } = await params;
  return (
    <RouteGuard roles={["ADMIN"]}>
      <AdminUserDetailClient userId={Number(userId)} />
    </RouteGuard>
  );
}
