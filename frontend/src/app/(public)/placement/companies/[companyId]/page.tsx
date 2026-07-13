import { CompanyDetailClient } from "@/features/placement/company-detail-client";

export default async function PlacementCompanyPage({ params }: { params: Promise<{ companyId: string }> }) {
  const { companyId } = await params;
  return <CompanyDetailClient companyId={Number(companyId)} />;
}
