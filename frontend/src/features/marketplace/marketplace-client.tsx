"use client";

import Image from "next/image";
import Link from "next/link";
import { useEffect, useState } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { EmptyState, ErrorState, SkeletonGrid, StatusBadge } from "@/components/ui/status";
import { PaginationControls } from "@/features/academics/components";
import { listMarketplaceListings, listMyMarketplaceFavorites, listMyMarketplaceListings } from "@/lib/api/marketplace";
import type { PageResponse } from "@/types/api";
import type { MarketplaceListing } from "@/types/release1";

type Mode = "public" | "mine" | "favorites";

export function MarketplaceClient({ mode = "public" }: { mode?: Mode }) {
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [state, setState] = useState<{ loading: boolean; error: string | null; data: PageResponse<MarketplaceListing> | null }>({ loading: true, error: null, data: null });

  useEffect(() => {
    const controller = new AbortController();
    const load = mode === "mine" ? listMyMarketplaceListings : mode === "favorites" ? listMyMarketplaceFavorites : listMarketplaceListings;
    setState((current) => ({ ...current, loading: true, error: null }));
    load({ search, page, size: 12 }, controller.signal)
      .then((data) => setState({ loading: false, error: null, data }))
      .catch((error: unknown) => !controller.signal.aborted && setState({ loading: false, error: error instanceof Error ? error.message : "Unable to load listings", data: null }));
    return () => controller.abort();
  }, [mode, page, search]);

  const title = mode === "mine" ? "My Listings" : mode === "favorites" ? "Favorite Listings" : "Marketplace";
  return (
    <div className="space-y-6">
      <PageHeader title={title} description="Buy, sell, and discover student marketplace listings with safe contact controls." />
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <label className="block sm:min-w-80"><span className="text-sm font-semibold text-[#172033]">Search listings</span><input className="mt-2 w-full rounded-2xl border border-slate-200 px-4 py-3 text-sm shadow-[0_10px_24px_rgba(42,64,95,0.06)]" onChange={(event) => { setSearch(event.target.value); setPage(0); }} value={search} /></label>
        <Link className="rounded-full bg-[#172033] px-5 py-3 text-center text-sm font-bold text-white shadow-[0_14px_34px_rgba(23,32,51,0.18)] hover:-translate-y-0.5" href="/marketplace/new">Create listing</Link>
      </div>
      {state.loading ? <SkeletonGrid count={6} columns="md:grid-cols-3" /> : null}
      {state.error ? <ErrorState title="Could not load listings" description={state.error} /> : null}
      {!state.loading && !state.error && state.data?.content.length === 0 ? (
        <EmptyState
          title="No listings found"
          description="Try a broader search or create a listing."
          action={<Link className="rounded-full bg-[#172033] px-5 py-3 text-sm font-bold text-white" href="/marketplace/new">Create listing</Link>}
        />
      ) : null}
      {state.data && state.data.content.length > 0 ? (
        <section className="space-y-4">
          <div className="grid gap-4 md:grid-cols-3">
            {state.data.content.map((listing) => <ListingCard listing={listing} key={listing.id} showOwnerActions={mode === "mine"} />)}
          </div>
          <PaginationControls page={state.data.page} totalPages={state.data.totalPages} first={state.data.first} last={state.data.last} onPageChange={setPage} label="Marketplace pagination" />
        </section>
      ) : null}
    </div>
  );
}

export function ListingCard({ listing, showOwnerActions = false }: { listing: MarketplaceListing; showOwnerActions?: boolean }) {
  return (
    <article className="overflow-hidden rounded-[28px] border border-slate-200/90 bg-white/80 shadow-[0_14px_42px_rgba(42,64,95,0.09)] backdrop-blur transition hover:-translate-y-1 hover:shadow-[0_24px_60px_rgba(42,64,95,0.13)]">
      <div className="relative aspect-[4/3] bg-gradient-to-br from-[#E9F8FB] to-[#F5F3FF]">
        {listing.imageUrls[0] ? <Image alt="" className="object-cover" fill sizes="(min-width: 768px) 33vw, 100vw" src={listing.imageUrls[0]} unoptimized /> : <div className="grid h-full place-items-center text-sm font-semibold text-[#66758A]">Marketplace</div>}
      </div>
      <div className="p-5">
        <div className="flex items-start justify-between gap-3">
          <h2 className="font-bold text-[#172033]"><Link className="hover:text-[#5B7CFA]" href={`/marketplace/${listing.id}`}>{listing.title}</Link></h2>
          <StatusBadge tone={listing.status === "ACTIVE" ? "success" : listing.status === "SOLD" ? "warning" : "neutral"}>{listing.status}</StatusBadge>
        </div>
        <p className="mt-2 text-sm text-[#66758A]">{listing.category} - {listing.condition}</p>
        <p className="mt-3 text-lg font-bold text-[#172033]">{listing.currency} {Number(listing.price).toFixed(2)}</p>
        <p className="mt-2 text-sm text-[#66758A]">{listing.favoriteCount} favorites</p>
        {showOwnerActions ? (
          <div className="mt-4 flex flex-wrap gap-2">
            <Link className="rounded-full border border-slate-200 bg-white px-4 py-2 text-sm font-semibold text-[#172033]" href={`/marketplace/${listing.id}`}>View</Link>
            <Link className="rounded-full bg-[#172033] px-4 py-2 text-sm font-semibold text-white" href={`/marketplace/${listing.id}/edit`}>Edit listing</Link>
          </div>
        ) : null}
      </div>
    </article>
  );
}
