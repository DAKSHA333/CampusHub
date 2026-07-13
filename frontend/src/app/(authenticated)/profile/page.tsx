import { RouteGuard } from "@/lib/auth/route-guard";
import { PageHeader } from "@/components/ui/page-header";
import { ProfileClient } from "@/features/profile/profile-client";

export default function ProfilePage() {
  return (
    <RouteGuard>
      <PageHeader title="Profile" description="Manage the CampusHub profile linked to your signed-in account." />
      <ProfileClient />
    </RouteGuard>
  );
}
