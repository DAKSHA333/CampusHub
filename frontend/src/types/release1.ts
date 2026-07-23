export type NoteStatus = "ACTIVE" | "REMOVED";
export type EventStatus = "SCHEDULED" | "CANCELLED" | "COMPLETED";
export type EventRsvpStatus = "GOING" | "CANCELLED";
export type MarketplaceCategory = "BOOKS" | "ELECTRONICS" | "STATIONERY" | "FURNITURE" | "CLOTHING" | "SPORTS" | "OTHER";
export type MarketplaceCondition = "NEW" | "LIKE_NEW" | "GOOD" | "FAIR" | "POOR";
export type ContactMethod = "EMAIL" | "PHONE" | "IN_APP";
export type MarketplaceListingStatus = "ACTIVE" | "SOLD" | "CLOSED" | "REMOVED";

export type Note = {
  id: number;
  title: string;
  description: string | null;
  courseId: number;
  courseCode: string;
  courseTitle: string;
  uploaderName: string;
  fileUrl: string;
  originalFileName: string;
  fileType: string;
  fileSizeBytes: number;
  status: NoteStatus;
  downloadCount: number;
  averageRating: number;
  ratingCount: number;
  createdAt: string;
  updatedAt: string;
};

export type NotePayload = {
  title: string;
  description?: string;
  courseId: number;
  fileUrl: string;
  originalFileName: string;
  fileType: string;
  fileSizeBytes: number;
};

export type EventItem = {
  id: number;
  title: string;
  description: string | null;
  location: string;
  startsAt: string;
  endsAt: string;
  capacity: number | null;
  organizerName: string;
  status: EventStatus;
  rsvpCount: number;
  remainingCapacity: number | null;
  currentUserRsvpStatus: EventRsvpStatus | null;
  createdAt: string;
  updatedAt: string;
};

export type EventPayload = {
  title: string;
  description?: string;
  location: string;
  startsAt: string;
  endsAt: string;
  capacity?: number;
};

export type MarketplaceListing = {
  id: number;
  sellerName: string;
  title: string;
  description: string;
  category: MarketplaceCategory;
  price: number;
  currency: string;
  condition: MarketplaceCondition;
  location: string | null;
  contactMethod: ContactMethod;
  contactValue: string | null;
  imageUrls: string[];
  status: MarketplaceListingStatus;
  favoriteCount: number;
  favoritedByCurrentUser: boolean;
  ownedByCurrentUser: boolean;
  createdAt: string;
  updatedAt: string;
};

export type MarketplacePayload = {
  title: string;
  description: string;
  category: MarketplaceCategory;
  price: number;
  currency?: string;
  condition: MarketplaceCondition;
  location?: string;
  contactMethod: ContactMethod;
  contactValue: string;
  imageUrls?: string[];
};
