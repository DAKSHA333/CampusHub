export type CommunityPostType = "DISCUSSION" | "QUESTION" | "POLL";
export type CommunityReportReason = "SPAM" | "HARASSMENT" | "HATE" | "SEXUAL_CONTENT" | "VIOLENCE" | "PERSONAL_INFORMATION" | "MISINFORMATION" | "OTHER";

export type CommunitySession = {
  sessionToken: string;
  publicId: string;
  displayName: string;
  avatarSeed: string;
  expiresAt: string;
};

export type CommunityPollOption = {
  publicId: string;
  text: string;
  displayOrder: number;
  voteCount: number;
  percentage: number;
  selectedByCurrentSession: boolean;
};

export type CommunityPost = {
  publicId: string;
  type: CommunityPostType;
  title: string;
  body: string | null;
  bodyPreview: string;
  authorPublicId: string;
  authorDisplayName: string;
  commentCount: number;
  voteCount: number;
  createdAt: string;
  updatedAt: string;
  ownedByCurrentSession: boolean;
  pollOptions: CommunityPollOption[];
};

export type CommunityComment = {
  publicId: string;
  parentCommentId: string | null;
  body: string;
  authorPublicId: string;
  authorDisplayName: string;
  createdAt: string;
  updatedAt: string;
  ownedByCurrentSession: boolean;
  deleted: boolean;
};

export type CommunityReport = {
  publicId: string;
  targetType: "POST" | "COMMENT";
  targetPublicId: string;
  reason: CommunityReportReason;
  status: string;
  createdAt: string;
};
