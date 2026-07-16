import { RouteGuard } from "@/lib/auth/route-guard";
import { MarketplaceClient } from "@/features/marketplace/marketplace-client";

export default function MyListingsPage() {
  return (
    <RouteGuard>
      <MarketplaceClient mode="mine" />
    </RouteGuard>
  );
}
