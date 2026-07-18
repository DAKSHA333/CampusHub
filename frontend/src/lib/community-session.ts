import type { CommunitySession } from "@/types/community";

const storageKey = "campushub.community.session";

export const communitySessionStore = {
  get(): CommunitySession | null {
    if (typeof window === "undefined") return null;
    const raw = window.localStorage.getItem(storageKey);
    if (!raw) return null;
    try {
      return JSON.parse(raw) as CommunitySession;
    } catch {
      window.localStorage.removeItem(storageKey);
      return null;
    }
  },
  set(session: CommunitySession) {
    if (typeof window !== "undefined") {
      window.localStorage.setItem(storageKey, JSON.stringify(session));
    }
  },
  clear() {
    if (typeof window !== "undefined") {
      window.localStorage.removeItem(storageKey);
    }
  }
};
