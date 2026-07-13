import type { AuthSession } from "@/types/auth";

/**
 * Session-scoped access-token adapter.
 *
 * Refresh tokens are transported by the backend through an HttpOnly cookie.
 * Browser JavaScript stores only the access token and safe user snapshot.
 */
let currentSession: AuthSession | null = null;
const storageKey = "campushub.auth.session";

function withoutRefreshToken(session: AuthSession): AuthSession {
  const safeSession = { ...session };
  delete safeSession.refreshToken;
  return safeSession;
}

function readStoredSession(): AuthSession | null {
  if (typeof window === "undefined") {
    return currentSession;
  }

  try {
    const raw = window.sessionStorage.getItem(storageKey);
    if (!raw) {
      return currentSession;
    }
    const parsed = JSON.parse(raw) as AuthSession;
    if (!parsed.accessToken || !parsed.user?.email) {
      return null;
    }
    const safeSession = withoutRefreshToken(parsed);
    currentSession = safeSession;
    return safeSession;
  } catch {
    window.sessionStorage.removeItem(storageKey);
    currentSession = null;
    return null;
  }
}

export const tokenAdapter = {
  getSession(): AuthSession | null {
    return readStoredSession();
  },
  setSession(session: AuthSession): void {
    const safeSession = withoutRefreshToken(session);
    currentSession = safeSession;
    if (typeof window !== "undefined") {
      window.sessionStorage.setItem(storageKey, JSON.stringify(safeSession));
    }
  },
  clearSession(): void {
    currentSession = null;
    if (typeof window !== "undefined") {
      window.sessionStorage.removeItem(storageKey);
    }
  },
  getAccessToken(): string | null {
    return readStoredSession()?.accessToken ?? null;
  }
};
