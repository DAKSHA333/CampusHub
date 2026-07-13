import { ProfessorDetailClient } from "@/features/academics/professor-detail-client";

export default async function ProfessorDetailPage({ params }: { params: Promise<{ professorId: string }> }) {
  const { professorId } = await params;
  return <ProfessorDetailClient professorId={Number(professorId)} />;
}
