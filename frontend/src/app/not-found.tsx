import Link from "next/link";
import { PageHeader } from "@/components/ui/page-header";

export default function NotFound() {
  return (
    <section className="py-12">
      <PageHeader
        eyebrow="404"
        title="Page not found"
        description="The CampusHub page you are looking for does not exist or has moved."
      />
      <Link className="inline-flex rounded-md bg-slate-950 px-4 py-2 text-sm font-semibold text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-campushub-teal" href="/">
        Back to home
      </Link>
    </section>
  );
}
