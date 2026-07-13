"use client";

import { createContext, useContext, useMemo, useState, type PropsWithChildren } from "react";
import { login as loginRequest, logout as logoutRequest, register as registerRequest } from "@/lib/api/auth";
import { tokenAdapter } from "@/lib/auth/token-adapter";
import { hasAnyRole, isAdmin, isModerator } from "@/lib/auth/roles";
import type { AuthSession, AuthState, LoginPayload, RegisterPayload, SessionUser, UserRole } from "@/types/auth";

type AuthContextValue = AuthState & {
  setSession: (session: AuthSession) => void;
  clearSession: () => void;
  login: (payload: LoginPayload) => Promise<AuthSession>;
  register: (payload: RegisterPayload) => Promise<AuthSession>;
  logout: () => Promise<void>;
  updateCurrentUser: (user: SessionUser) => void;
  hasRole: (roles: UserRole[]) => boolean;
  isAdmin: boolean;
  isModerator: boolean;
};

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: PropsWithChildren) {
  const [session, setSessionState] = useState<AuthSession | null>(() => tokenAdapter.getSession());
  const [loading] = useState(false);

  const value = useMemo<AuthContextValue>(() => {
    const role = session?.user.role;
    function applySession(nextSession: AuthSession) {
      tokenAdapter.setSession(nextSession);
      setSessionState(nextSession);
      return nextSession;
    }

    return {
      status: loading ? "loading" : session ? "authenticated" : "anonymous",
      session,
      setSession(nextSession) {
        applySession(nextSession);
      },
      clearSession() {
        tokenAdapter.clearSession();
        setSessionState(null);
      },
      async login(payload) {
        return applySession(await loginRequest(payload));
      },
      async register(payload) {
        return applySession(await registerRequest(payload));
      },
      async logout() {
        tokenAdapter.clearSession();
        setSessionState(null);
        try {
          await logoutRequest();
        } catch {
          // Local logout wins even if the stateless backend is unreachable.
        }
      },
      updateCurrentUser(user) {
        if (!session) {
          return;
        }
        applySession({ ...session, user });
      },
      hasRole(roles) {
        return hasAnyRole(role, roles);
      },
      isAdmin: isAdmin(role),
      isModerator: isModerator(role)
    };
  }, [loading, session]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used inside AuthProvider");
  }
  return context;
}
