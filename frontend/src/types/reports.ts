export type ReportTargetType = "REVIEW" | "PLACEMENT_ENTRY";

export type ReportStatus = "OPEN" | "IN_REVIEW" | "RESOLVED" | "REJECTED";

export type ReportCreatePayload = {
  targetType: ReportTargetType;
  targetId: number;
  reason: string;
  details?: string;
};

export type ReportResponse = {
  reportId: number;
  targetType: ReportTargetType;
  targetId: number;
  reason: string;
  details: string | null;
  status: ReportStatus;
  createdAt: string;
};
