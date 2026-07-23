"use client";

import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { ErrorState, LoadingState } from "@/components/ui/status";
import { createMarketplaceListing, getMarketplaceListing, updateMarketplaceListing, updateMarketplaceStatus } from "@/lib/api/marketplace";
import { RouteGuard } from "@/lib/auth/route-guard";
import type { ContactMethod, MarketplaceCategory, MarketplaceCondition, MarketplaceListing, MarketplaceListingStatus } from "@/types/release1";

const categories: MarketplaceCategory[] = ["BOOKS", "ELECTRONICS", "STATIONERY", "FURNITURE", "CLOTHING", "SPORTS", "OTHER"];
const conditions: MarketplaceCondition[] = ["NEW", "LIKE_NEW", "GOOD", "FAIR", "POOR"];
const contactMethods: ContactMethod[] = ["EMAIL", "PHONE", "IN_APP"];
const editableStatuses: MarketplaceListingStatus[] = ["ACTIVE", "SOLD", "CLOSED"];

type ListingFormClientProps = {
  listingId?: number;
  mode?: "create" | "edit";
};

export function ListingFormClient({ listingId, mode = "create" }: ListingFormClientProps) {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [listing, setListing] = useState<MarketplaceListing | null>(null);
  const [loading, setLoading] = useState(mode === "edit");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (mode !== "edit" || !listingId) {
      return;
    }
    const controller = new AbortController();
    setLoading(true);
    getMarketplaceListing(listingId, true, controller.signal)
      .then((data) => {
        setListing(data);
        if (!data.ownedByCurrentUser) {
          setError("Only the seller can edit this listing.");
        }
      })
      .catch((err: unknown) => setError(err instanceof Error ? err.message : "Unable to load listing"))
      .finally(() => setLoading(false));
    return () => controller.abort();
  }, [listingId, mode]);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const status = String(form.get("status") ?? listing?.status ?? "ACTIVE") as MarketplaceListingStatus;
    const payload = {
      title: String(form.get("title")),
      description: String(form.get("description")),
      category: String(form.get("category")) as MarketplaceCategory,
      price: Number(form.get("price")),
      currency: "INR",
      condition: String(form.get("condition")) as MarketplaceCondition,
      location: String(form.get("location") ?? ""),
      contactMethod: String(form.get("contactMethod")) as ContactMethod,
      contactValue: String(form.get("contactValue")),
      imageUrls: String(form.get("imageUrl") ?? "").split(",").map((url) => url.trim()).filter(Boolean)
    };
    try {
      setSaving(true);
      const saved = mode === "edit" && listingId
        ? await updateMarketplaceListing(listingId, payload)
        : await createMarketplaceListing(payload);
      const finalListing = mode === "edit" && status !== saved.status ? await updateMarketplaceStatus(saved.id, status) : saved;
      router.push(`/marketplace/${finalListing.id}`);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unable to save listing");
    } finally {
      setSaving(false);
    }
  }

  const title = mode === "edit" ? "Edit Listing" : "Create Listing";
  const description = mode === "edit" ? "Update your listing details, price, images, or status." : "List books, electronics, supplies, and other campus items.";
  const defaults = listing ?? {
    title: "",
    description: "",
    category: "BOOKS" as MarketplaceCategory,
    price: 0,
    condition: "GOOD" as MarketplaceCondition,
    location: "",
    contactMethod: "EMAIL" as ContactMethod,
    contactValue: "",
    imageUrls: [],
    status: "ACTIVE" as MarketplaceListingStatus
  };

  return (
    <RouteGuard>
      <PageHeader title={title} description={description} />
      {error ? <ErrorState title="Could not save listing" description={error} /> : null}
      {loading ? <LoadingState label="Loading listing" /> : null}
      {!loading ? (
        <form aria-label="Marketplace listing form" className="grid max-w-2xl gap-4 rounded-lg border border-slate-200 bg-white p-5 shadow-sm" onSubmit={submit}>
          <label className="block"><span className="text-sm font-medium text-slate-800">Title</span><input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" defaultValue={defaults.title} name="title" required /></label>
          <label className="block"><span className="text-sm font-medium text-slate-800">Description</span><textarea className="mt-2 min-h-32 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" defaultValue={defaults.description} name="description" required /></label>
          <label className="block"><span className="text-sm font-medium text-slate-800">Price</span><input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" defaultValue={defaults.price} min="0" name="price" required step="0.01" type="number" /></label>
          <label className="block"><span className="text-sm font-medium text-slate-800">Location</span><input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" defaultValue={defaults.location ?? ""} name="location" /></label>
          <label className="block"><span className="text-sm font-medium text-slate-800">Contact value</span><input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" defaultValue={defaults.contactValue ?? ""} name="contactValue" required /></label>
          <label className="block"><span className="text-sm font-medium text-slate-800">Image URLs</span><input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" defaultValue={defaults.imageUrls.join(", ")} name="imageUrl" /></label>
          <label className="block"><span className="text-sm font-medium text-slate-800">Category</span><select className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" name="category" defaultValue={defaults.category}>{categories.map((item) => <option key={item} value={item}>{item}</option>)}</select></label>
          <label className="block"><span className="text-sm font-medium text-slate-800">Condition</span><select className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" name="condition" defaultValue={defaults.condition}>{conditions.map((item) => <option key={item} value={item}>{item}</option>)}</select></label>
          <label className="block"><span className="text-sm font-medium text-slate-800">Contact method</span><select className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" name="contactMethod" defaultValue={defaults.contactMethod}>{contactMethods.map((item) => <option key={item} value={item}>{item}</option>)}</select></label>
          {mode === "edit" ? <label className="block"><span className="text-sm font-medium text-slate-800">Status</span><select className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" name="status" defaultValue={defaults.status}>{editableStatuses.map((item) => <option key={item} value={item}>{item}</option>)}</select></label> : null}
          <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white disabled:bg-slate-500" disabled={saving || Boolean(error && mode === "edit" && !listing?.ownedByCurrentUser)} type="submit">{saving ? "Saving..." : mode === "edit" ? "Save changes" : "Save listing"}</button>
        </form>
      ) : null}
    </RouteGuard>
  );
}
