export type Company = {
  id: number;
  name: string;
  website: string | null;
  industry: string | null;
  description: string | null;
  active: boolean;
  createdAt: string;
  updatedAt: string;
};

export type PlacementEntryType = "OA" | "INTERVIEW" | "EXPERIENCE";

export type PlacementEntryStatus = "PENDING" | "APPROVED" | "REJECTED" | "HIDDEN";

export type PlacementCompanySummary = {
  id: number;
  name: string;
  industry: string | null;
};

export type PlacementEntry = {
  id: number;
  company: PlacementCompanySummary;
  entryType: PlacementEntryType;
  role: string;
  graduationYear: number | null;
  difficulty: number | null;
  title: string;
  content: string;
  status: PlacementEntryStatus;
  helpfulCount: number;
  createdAt: string;
  updatedAt: string;
};

export type CompanyListParams = {
  search?: string;
  page?: number;
  size?: number;
};

export type PlacementEntryListParams = {
  type?: PlacementEntryType;
  role?: string;
  graduationYear?: number;
  difficulty?: number;
  page?: number;
  size?: number;
};

export type PlacementEntryPayload = {
  entryType: PlacementEntryType;
  role: string;
  graduationYear?: number;
  difficulty?: number;
  title: string;
  content: string;
};

export type HelpfulVoteState = {
  entryId: number;
  helpfulCount: number;
  votedByCurrentUser: boolean;
};
