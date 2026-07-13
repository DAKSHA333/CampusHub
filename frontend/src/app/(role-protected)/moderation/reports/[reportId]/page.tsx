import { ModerationDetailClient } from "@/features/moderation/moderation-detail-client";
import { RouteGuard } from "@/lib/auth/route-guard";

export default async function ModerationReportPage({ params }: { params: Promise<{ reportId: string }> }) {
  const { reportId } = await params;
  return (
    <RouteGuard roles={["MODERATOR", "ADMIN"]}>
      <ModerationDetailClient reportId={Number(reportId)} />
    </RouteGuard>
  );
}
