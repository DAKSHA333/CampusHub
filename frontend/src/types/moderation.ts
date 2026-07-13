export type ModerationReportStatus = "OPEN" | "IN_REVIEW" | "RESOLVED" | "REJECTED";

export type ModerationTargetType = "REVIEW" | "PLACEMENT_ENTRY" | "PROFESSOR" | "COURSE" | "COMPANY" | "USER";

export type ModerationAction = "RESOLVE_KEEP_CONTENT" | "RESOLVE_REMOVE_CONTENT" | "REJECT_REPORT";

export type ModerationReportSummary = {
  reportId: number;
  targetType: ModerationTargetType;
  targetId: number;
  reason: string;
  status: ModerationReportStatus;
  createdAt: string;
};

export type ModerationTarget = {
  available: boolean;
  targetKind: string;
  title: string | null;
  content: string | null;
  status: string;
  professorId: number | null;
  courseId: number | null;
  companyId: number | null;
};

export type ModerationReportDetail = ModerationReportSummary & {
  details: string | null;
  resolvedAt: string | null;
  target: ModerationTarget;
};

export type ModerationReportListParams = {
  status?: ModerationReportStatus;
  targetType?: ModerationTargetType;
  createdFrom?: string;
  createdTo?: string;
  page?: number;
  size?: number;
};

export type ReportResolutionPayload = {
  action: ModerationAction;
  moderatorNote?: string;
};
