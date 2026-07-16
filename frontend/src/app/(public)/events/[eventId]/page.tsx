import { EventDetailClient } from "@/features/events/event-detail-client";

export default async function EventDetailPage({ params }: { params: Promise<{ eventId: string }> }) {
  const { eventId } = await params;
  return <EventDetailClient eventId={Number(eventId)} />;
}
