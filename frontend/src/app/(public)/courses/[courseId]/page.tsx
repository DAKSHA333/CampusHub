import { CourseDetailClient } from "@/features/academics/course-detail-client";

export default async function CourseDetailPage({ params }: { params: Promise<{ courseId: string }> }) {
  const { courseId } = await params;
  return <CourseDetailClient courseId={Number(courseId)} />;
}
