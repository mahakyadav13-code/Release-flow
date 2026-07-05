import axios, { AxiosError, type AxiosRequestConfig } from "axios";
import type { AuthResponse } from "./types";
import { tokenStore } from "./token-store";
import { externalToast } from "@/components/ui/toast";

/**
 * Resolve the API base URL.
 *
 * - In **dev** (vite serves on 5173): defaults to "/api". Vite's proxy in
 *   `vite.config.ts` forwards `/api` to the local Spring Boot on :8090
 *   (or wherever `DEV_PROXY_TARGET` points).
 * - In **production builds** (e.g. Railway, Vercel, Netlify): set
 *   `VITE_API_BASE_URL` to the deployed backend, for example
 *   `https://web-production-49c6d7.up.railway.app/api`.
 *
 * The value is normalized so it always ends with a single `/api` and never
 * a trailing slash, regardless of how it was supplied:
 *   "https://x.up.railway.app"            -> "https://x.up.railway.app/api"
 *   "https://x.up.railway.app/"           -> "https://x.up.railway.app/api"
 *   "https://x.up.railway.app/api"        -> "https://x.up.railway.app/api"
 *   "https://x.up.railway.app/api/"       -> "https://x.up.railway.app/api"
 */
function resolveApiBaseUrl(): string {
  const raw = (import.meta.env.VITE_API_BASE_URL as string | undefined)?.trim();
  if (!raw) return "/api";
  let url = raw.replace(/\/+$/, ""); // strip trailing slashes
  if (!/\/api(\/|$)/.test(url)) {
    url = `${url}/api`;
  }
  return url;
}

const API_BASE_URL = resolveApiBaseUrl();

/**
 * Single Axios instance shared by every page. Auto-attaches the access token,
 * silently exchanges the refresh token on 401, and falls back to logout.
 */
export const api = axios.create({
  baseURL: API_BASE_URL,
  headers: { "Content-Type": "application/json" },
});

api.interceptors.request.use((config) => {
  const token = tokenStore.access();
  if (token && config.headers) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

let pendingRefresh: Promise<string | null> | null = null;

async function refreshAccessToken(): Promise<string | null> {
  const refreshToken = tokenStore.refresh();
  if (!refreshToken) return null;
  try {
    const { data } = await axios.post<AuthResponse>(
      `${API_BASE_URL}/auth/refresh`,
      { refreshToken },
      { headers: { "Content-Type": "application/json" } }
    );
    tokenStore.saveTokens(data.accessToken, data.refreshToken);
    return data.accessToken;
  } catch {
    tokenStore.clear();
    return null;
  }
}

api.interceptors.response.use(
  (r) => r,
  async (error: AxiosError) => {
    const original = error.config as
      | (AxiosRequestConfig & { _retry?: boolean })
      | undefined;

    const isAuthEndpoint =
      original?.url?.includes("/auth/login") ||
      original?.url?.includes("/auth/register") ||
      original?.url?.includes("/auth/refresh");

    if (
      error.response?.status === 401 &&
      original &&
      !original._retry &&
      !isAuthEndpoint
    ) {
      original._retry = true;
      pendingRefresh = pendingRefresh ?? refreshAccessToken();
      const newToken = await pendingRefresh;
      pendingRefresh = null;
      if (newToken) {
        original.headers = {
          ...original.headers,
          Authorization: `Bearer ${newToken}`,
        };
        return api.request(original);
      }
      // Refresh failed - bounce to login
      tokenStore.clear();
      if (window.location.pathname !== "/login") {
        window.location.href = "/login";
      }
    }

    // Centralized status-code-based notifications (skip auth endpoints to keep
    // login/register error handling local to those forms).
    if (error.response && !isAuthEndpoint) {
      const status = error.response.status;
      const message = extractErrorMessage(error);
      if (status === 403) {
        externalToast({
          title: "Permission denied",
          description: message,
          variant: "error",
        });
      } else if (status >= 500) {
        externalToast({
          title: "Server error",
          description: message,
          variant: "error",
        });
      }
    } else if (!error.response) {
      externalToast({
        title: "Network error",
        description: "Unable to reach the server. Check your connection.",
        variant: "error",
      });
    }

    return Promise.reject(error);
  }
);

export function extractErrorMessage(err: unknown): string {
  if (axios.isAxiosError(err)) {
    const data = err.response?.data as
      | { message?: string; fieldErrors?: { field: string; message: string }[] }
      | undefined;
    if (data?.fieldErrors?.length) {
      return data.fieldErrors.map((f) => `${f.field}: ${f.message}`).join("; ");
    }
    if (data?.message) return data.message;
    return err.message;
  }
  if (err instanceof Error) return err.message;
  return "Unexpected error";
}
