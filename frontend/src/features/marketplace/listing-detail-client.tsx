"use client";

import Image from "next/image";
import Link from "next/link";
import { useEffect, useState } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { ErrorState, LoadingState } from "@/components/ui/status";
import { favoriteMarketplaceListing, getMarketplaceListing, removeMarketplaceFavorite } from "@/lib/api/marketplace";
import { useAuth } from "@/lib/auth/auth-context";
import type { MarketplaceListing } from "@/types/release1";

export function ListingDetailClient({ listingId }: { listingId: number }) {
  const auth = useAuth();
  const [listing, setListing] = useState<MarketplaceListing | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const controller = new AbortController();
    getMarketplaceListing(listingId, auth.status === "authenticated", controller.signal)
      .then(setListing)
      .catch((err: unknown) => setError(err instanceof Error ? err.message : "Unable to load listing"));
    return () => controller.abort();
  }, [auth.status, listingId]);

  async function toggleFavorite() {
    if (!listing) return;
    if (listing.favoritedByCurrentUser) {
      await removeMarketplaceFavorite(listing.id);
      setListing({ ...listing, favoritedByCurrentUser: false, favoriteCount: Math.max(0, listing.favoriteCount - 1) });
    } else {
      setListing(await favoriteMarketplaceListing(listing.id));
    }
  }

  if (error) return <ErrorState title="Could not load listing" description={error} />;
  if (!listing) return <LoadingState label="Loading listing" />;

  return (
    <div className="space-y-6">
      <PageHeader title={listing.title} description={listing.description} eyebrow={listing.category} />
      <article className="grid gap-6 rounded-lg border border-slate-200 bg-white p-5 shadow-sm lg:grid-cols-[0.9fr_1.1fr]">
        <div className="grid gap-3">{listing.imageUrls.length ? listing.imageUrls.map((url, index) => <Image alt="" className="w-full rounded-md border border-slate-200 object-cover" height={720} key={`${url}-${index}`} src={url} unoptimized width={960} />) : <div className="aspect-video rounded-md bg-slate-100" />}</div>
        <div className="space-y-4">
          <p className="text-2xl font-semibold text-slate-950">{listing.currency} {Number(listing.price).toFixed(2)}</p>
          <p className="text-sm text-slate-600">{listing.condition} - {listing.location ?? "Location not provided"}</p>
          <p className="text-sm text-slate-600">Seller: {listing.sellerName}</p>
          <p className="text-sm text-slate-600">Contact: {listing.contactValue ?? "Sign in with a verified account to reveal contact details."}</p>
          <div className="flex flex-wrap gap-2">
            {listing.ownedByCurrentUser ? <Link className="rounded-md border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-800" href={`/marketplace/${listing.id}/edit`}>Edit listing</Link> : null}
            {auth.status === "authenticated" ? <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" onClick={toggleFavorite} type="button">{listing.favoritedByCurrentUser ? "Remove favorite" : "Favorite"}</button> : <Link className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" href="/login">Sign in to contact seller</Link>}
          </div>
        </div>
      </article>
    </div>
  );
}
