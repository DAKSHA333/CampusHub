export type UserRole = "STUDENT" | "FACULTY" | "MODERATOR" | "ADMIN";

export type SessionUser = {
  uuid: string;
  fullName: string;
  email: string;
  phone?: string | null;
  department?: string | null;
  year?: string | null;
  role: UserRole;
  verified: boolean;
  enabled: boolean;
  profileImageUrl?: string | null;
  createdAt?: string;
  updatedAt?: string;
};

export type AuthSession = {
  accessToken: string;
  refreshToken?: string | null;
  tokenType: "Bearer";
  expiresInSeconds: number;
  user: SessionUser;
};

export type AuthState = {
  status: "loading" | "anonymous" | "authenticated";
  session: AuthSession | null;
};

export type RegisterPayload = {
  fullName: string;
  email: string;
  password: string;
  phone?: string;
  department?: string;
  year?: string;
};

export type LoginPayload = {
  email: string;
  password: string;
};

export type UpdateProfilePayload = {
  fullName?: string;
  phone?: string;
  department?: string;
  year?: string;
  profileImageUrl?: string;
};
