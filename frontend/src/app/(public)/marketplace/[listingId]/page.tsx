import { ListingDetailClient } from "@/features/marketplace/listing-detail-client";

export default async function MarketplaceListingPage({ params }: { params: Promise<{ listingId: string }> }) {
  const { listingId } = await params;
  return <ListingDetailClient listingId={Number(listingId)} />;
}
