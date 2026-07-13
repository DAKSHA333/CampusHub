import { EntryDetailClient } from "@/features/placement/entry-detail-client";

export default async function PlacementEntryPage({ params }: { params: Promise<{ entryId: string }> }) {
  const { entryId } = await params;
  return <EntryDetailClient entryId={Number(entryId)} />;
}
