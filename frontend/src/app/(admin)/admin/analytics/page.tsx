import { AdminAnalyticsClient } from "@/features/admin/admin-analytics-client";
import { RouteGuard } from "@/lib/auth/route-guard";

export default function AdminAnalyticsPage() {
  return (
    <RouteGuard roles={["ADMIN"]}>
      <AdminAnalyticsClient />
    </RouteGuard>
  );
}
