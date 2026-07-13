import { PlacementEntryFormClient } from "@/features/placement/entry-form-client";

export default async function EditPlacementEntryPage({ params }: { params: Promise<{ entryId: string }> }) {
  const { entryId } = await params;
  return <PlacementEntryFormClient entryId={Number(entryId)} mode="edit" />;
}
