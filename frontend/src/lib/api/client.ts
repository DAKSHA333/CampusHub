import { env } from "@/lib/config";
import { tokenAdapter } from "@/lib/auth/token-adapter";
import { ApiClientError, type ApiResponse } from "@/types/api";
import type { AuthSession } from "@/types/auth";

type RequestOptions = Omit<RequestInit, "body"> & {
  body?: unknown;
  accessToken?: string;
};

const jsonContentType = "application/json";
let refreshPromise: Promise<AuthSession> | null = null;

export async function apiRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  return request<T>(path, options);
}

export async function authenticatedApiRequest<T>(path: string, options: Omit<RequestOptions, "accessToken"> = {}): Promise<T> {
  const session = tokenAdapter.getSession();
  if (!session) {
    throw new ApiClientError("Authentication is required", 401, ["Authentication is required"]);
  }

  try {
    return await request<T>(path, { ...options, accessToken: session.accessToken });
  } catch (error) {
    if (!(error instanceof ApiClientError) || error.status !== 401) {
      throw error;
    }

    const refreshed = await refreshSession();
    return request<T>(path, { ...options, accessToken: refreshed.accessToken });
  }
}

async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { body, accessToken, headers, ...init } = options;
  const requestHeaders = new Headers(headers);

  if (body !== undefined && !requestHeaders.has("Content-Type")) {
    requestHeaders.set("Content-Type", jsonContentType);
  }

  if (accessToken) {
    requestHeaders.set("Authorization", `Bearer ${accessToken}`);
  }

  let response: Response;
  try {
    response = await fetch(buildUrl(path), {
      ...init,
      credentials: init.credentials ?? "include",
      headers: requestHeaders,
      body: body === undefined ? undefined : JSON.stringify(body)
    });
  } catch {
    throw new ApiClientError("Backend is unavailable", 0, ["Unable to reach CampusHub API"]);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  const payload = await parsePayload(response);

  if (!response.ok || !payload.success) {
    throw new ApiClientError(
      payload.message || messageForStatus(response.status),
      response.status,
      payload.errors ?? [],
      payload
    );
  }

  return payload.data as T;
}

async function refreshSession(): Promise<AuthSession> {
  if (!refreshPromise) {
    refreshPromise = request<AuthSession>("/auth/refresh", {
      method: "POST"
    })
      .then((session) => {
        tokenAdapter.setSession(session);
        return session;
      })
      .catch((error) => {
        tokenAdapter.clearSession();
        throw error;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }

  return refreshPromise;
}

function buildUrl(path: string): string {
  if (/^https?:\/\//i.test(path)) {
    return path;
  }
  const base = env.apiBaseUrl.replace(/\/$/, "");
  const normalizedPath = path.startsWith("/") ? path : `/${path}`;
  return `${base}${normalizedPath}`;
}

async function parsePayload(response: Response): Promise<ApiResponse<unknown>> {
  const contentType = response.headers.get("Content-Type") ?? "";
  if (!contentType.includes(jsonContentType)) {
    return {
      success: response.ok,
      message: response.ok ? "Request completed" : messageForStatus(response.status),
      data: null,
      errors: response.ok ? [] : [messageForStatus(response.status)],
      timestamp: new Date().toISOString()
    };
  }

  try {
    return (await response.json()) as ApiResponse<unknown>;
  } catch {
    return {
      success: false,
      message: "Invalid API response",
      data: null,
      errors: ["CampusHub API returned malformed JSON"],
      timestamp: new Date().toISOString()
    };
  }
}

function messageForStatus(status: number): string {
  switch (status) {
    case 400:
      return "Request validation failed";
    case 401:
      return "Authentication is required";
    case 403:
      return "You do not have access to this resource";
    case 404:
      return "The requested resource was not found";
    case 409:
      return "The request conflicts with current data";
    default:
      return "CampusHub API request failed";
  }
}
