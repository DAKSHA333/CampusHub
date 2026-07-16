import { RouteGuard } from "@/lib/auth/route-guard";
import { EventsClient } from "@/features/events/events-client";

export default function MyEventsPage() {
  return (
    <RouteGuard>
      <EventsClient />
    </RouteGuard>
  );
}
