export type Professor = {
  id: number;
  fullName: string;
  department: string | null;
  designation: string | null;
  email: string | null;
  bio: string | null;
  averageRating: string | number | null;
  reviewCount: number;
  active: boolean;
  createdAt: string;
  updatedAt: string;
};

export type Course = {
  id: number;
  code: string;
  title: string;
  department: string | null;
  credits: number | null;
  active: boolean;
  createdAt: string;
  updatedAt: string;
};

export type ReviewStatus = "PENDING" | "APPROVED" | "HIDDEN" | "REJECTED";

export type Review = {
  id: number;
  professorId: number;
  courseId: number;
  semester: string;
  rating: number;
  difficulty: number | null;
  title: string | null;
  content: string;
  anonymous: boolean;
  status: ReviewStatus;
  createdAt: string;
  updatedAt: string;
};

export type RatingSummary = {
  professorId: number;
  totalReviewCount: number;
  ratingsAvailable: boolean;
  averageOverallRating: string | number | null;
  averageDifficulty: string | number | null;
  averageTeachingQuality: string | number | null;
  averageAttendanceStrictness: string | number | null;
};

export type CatalogParams = {
  page?: number;
  size?: number;
  department?: string;
  search?: string;
  name?: string;
};

export type ReviewListParams = {
  page?: number;
  size?: number;
  courseId?: number;
  semester?: string;
  sort?: "newest" | "oldest" | "ratingHigh" | "ratingLow";
};

export type ReviewCreatePayload = {
  courseId: number;
  semester: string;
  rating: number;
  difficulty?: number;
  title?: string;
  content: string;
  anonymous: boolean;
};

export type ReviewUpdatePayload = {
  rating: number;
  difficulty?: number;
  title?: string;
  content: string;
  anonymous: boolean;
};
