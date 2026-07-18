import { CommunityPostDetailClient } from "@/features/community/community-post-detail-client";

type PageProps = {
  params: Promise<{ postId: string }>;
};

export default async function CommunityPostPage({ params }: PageProps) {
  const { postId } = await params;
  return <CommunityPostDetailClient postId={postId} />;
}
