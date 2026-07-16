import { RouteGuard } from "@/lib/auth/route-guard";
import { MarketplaceClient } from "@/features/marketplace/marketplace-client";

export default function FavoriteListingsPage() {
  return (
    <RouteGuard>
      <MarketplaceClient mode="favorites" />
    </RouteGuard>
  );
}
