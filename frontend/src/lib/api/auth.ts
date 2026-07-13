import { apiRequest } from "@/lib/api/client";
import type { AuthSession, LoginPayload, RegisterPayload } from "@/types/auth";

export function register(payload: RegisterPayload, signal?: AbortSignal) {
  return apiRequest<AuthSession>("/auth/register", {
    method: "POST",
    body: normalizeRegisterPayload(payload),
    signal
  });
}

export function login(payload: LoginPayload, signal?: AbortSignal) {
  return apiRequest<AuthSession>("/auth/login", {
    method: "POST",
    body: {
      email: payload.email.trim(),
      password: payload.password
    },
    signal
  });
}

export function logout(signal?: AbortSignal) {
  return apiRequest<void>("/auth/logout", {
    method: "POST",
    signal
  });
}

function normalizeRegisterPayload(payload: RegisterPayload): RegisterPayload {
  return {
    fullName: payload.fullName.trim(),
    email: payload.email.trim(),
    password: payload.password,
    phone: optional(payload.phone),
    department: optional(payload.department),
    year: optional(payload.year)
  };
}

function optional(value: string | undefined): string | undefined {
  const trimmed = value?.trim();
  return trimmed ? trimmed : undefined;
}
