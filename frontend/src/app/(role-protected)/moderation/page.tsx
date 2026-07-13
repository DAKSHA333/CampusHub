import { RouteGuard } from "@/lib/auth/route-guard";
import { ModerationQueueClient } from "@/features/moderation/moderation-queue-client";

export default function ModerationPage() {
  return (
    <RouteGuard roles={["MODERATOR", "ADMIN"]}>
      <ModerationQueueClient />
    </RouteGuard>
  );
}
