import { PageHeader } from "@/components/ui/page-header";
import { CourseCatalogClient } from "@/features/academics/catalog-client";

export default function CoursesPage() {
  return (
    <>
      <PageHeader title="Courses" description="Search by course code or title, filter by department, and open course details." />
      <CourseCatalogClient />
    </>
  );
}
