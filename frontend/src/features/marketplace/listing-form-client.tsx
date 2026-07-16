"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import type { FormEvent } from "react";
import { PageHeader } from "@/components/ui/page-header";
import { ErrorState } from "@/components/ui/status";
import { createMarketplaceListing } from "@/lib/api/marketplace";
import { RouteGuard } from "@/lib/auth/route-guard";
import type { ContactMethod, MarketplaceCategory, MarketplaceCondition } from "@/types/release1";

export function ListingFormClient() {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    try {
      const listing = await createMarketplaceListing({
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
      });
      router.push(`/marketplace/${listing.id}`);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unable to save listing");
    }
  }

  return (
    <RouteGuard>
      <PageHeader title="Create Listing" description="List books, electronics, supplies, and other campus items." />
      {error ? <ErrorState title="Could not save listing" description={error} /> : null}
      <form className="grid max-w-2xl gap-4 rounded-lg border border-slate-200 bg-white p-5 shadow-sm" onSubmit={submit}>
        {["title", "description", "price", "location", "contactValue", "imageUrl"].map((field) => <label className="block" key={field}><span className="text-sm font-medium text-slate-800">{field}</span><input className="mt-2 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" name={field} required={!["location", "imageUrl"].includes(field)} /></label>)}
        <select className="rounded-md border border-slate-300 px-3 py-2 text-sm" name="category" defaultValue="BOOKS">{["BOOKS", "ELECTRONICS", "STATIONERY", "FURNITURE", "CLOTHING", "SPORTS", "OTHER"].map((item) => <option key={item} value={item}>{item}</option>)}</select>
        <select className="rounded-md border border-slate-300 px-3 py-2 text-sm" name="condition" defaultValue="GOOD">{["NEW", "LIKE_NEW", "GOOD", "FAIR", "POOR"].map((item) => <option key={item} value={item}>{item}</option>)}</select>
        <select className="rounded-md border border-slate-300 px-3 py-2 text-sm" name="contactMethod" defaultValue="EMAIL">{["EMAIL", "PHONE", "IN_APP"].map((item) => <option key={item} value={item}>{item}</option>)}</select>
        <button className="rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white" type="submit">Save listing</button>
      </form>
    </RouteGuard>
  );
}
