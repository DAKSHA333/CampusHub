import { PageHeader } from "@/components/ui/page-header";
import { ProfessorCatalogClient } from "@/features/academics/catalog-client";

export default function ProfessorsPage() {
  return (
    <>
      <PageHeader title="Professors" description="Search the professor catalog by name, filter by department, and open professor details." />
      <ProfessorCatalogClient />
    </>
  );
}
