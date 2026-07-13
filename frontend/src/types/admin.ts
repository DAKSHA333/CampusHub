import type { UserRole } from "@/types/auth";

export type AdminUserStatus = "ACTIVE" | "SUSPENDED";

export type AdminUser = {
  userId: number;
  uuid: string;
  fullName: string;
  email: string;
  phone: string | null;
  department: string | null;
  year: string | null;
  role: UserRole;
  status: AdminUserStatus;
  verified: boolean;
  enabled: boolean;
  profileImageUrl: string | null;
  createdAt: string;
  updatedAt: string;
};

export type AdminUserListParams = {
  role?: UserRole;
  status?: AdminUserStatus;
  search?: string;
  page?: number;
  size?: number;
  sort?: AdminUserSort;
};

export type AdminUserSort = "createdAt,desc" | "createdAt,asc" | "email,asc" | "email,desc" | "fullName,asc" | "fullName,desc" | "id,asc" | "id,desc";

export type AdminAnalyticsGroupCount = {
  key: string;
  count: number;
};

export type AdminAnalyticsDailyCount = {
  date: string;
  count: number;
};

export type AdminAnalyticsSummary = {
  from: string;
  to: string;
  generatedAt: string;
  totalUsers?: number;
  newUsersInRange?: number;
  usersByRole?: AdminAnalyticsGroupCount[];
  usersByStatus?: AdminAnalyticsGroupCount[];
  totalProfessors?: number;
  totalCourses?: number;
  totalReviews?: number;
  reviewsCreatedInRange?: number;
  averageOverallRating?: number;
  totalCompanies?: number;
  totalPlacementEntries?: number;
  placementEntriesCreatedInRange?: number;
  placementEntriesByType?: AdminAnalyticsGroupCount[];
  totalHelpfulVotes?: number;
  totalReports?: number;
  reportsCreatedInRange?: number;
  pendingReports?: number;
  reportsByStatus?: AdminAnalyticsGroupCount[];
  moderationActionsInRange?: number;
  reportsCreatedDaily?: AdminAnalyticsDailyCount[];
};

export type AdminAnalyticsParams = {
  from?: string;
  to?: string;
};
