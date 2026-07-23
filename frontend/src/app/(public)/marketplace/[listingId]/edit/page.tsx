import { ListingFormClient } from "@/features/marketplace/listing-form-client";

export default async function EditMarketplaceListingPage({ params }: { params: Promise<{ listingId: string }> }) {
  const { listingId } = await params;
  return <ListingFormClient listingId={Number(listingId)} mode="edit" />;
}
