import type { AuthResponse } from "./types";

/**
 * LocalStorage-backed credentials store. All keys live under the
 * {@code releaseflow.*} namespace. On boot we transparently migrate any
 * legacy {@code miniarm.*} keys so existing sessions don't get bounced.
 */
const ACCESS = "releaseflow.token";
const REFRESH = "releaseflow.refresh";
const PROFILE = "releaseflow.user";

const LEGACY = {
  ACCESS: "miniarm.access",
  REFRESH: "miniarm.refresh",
  PROFILE: "miniarm.profile",
};

/**
 * One-time migration. Runs at module load. Copies any value found under the
 * legacy MiniARM keys over to the ReleaseFlow keys, then removes the originals.
 * Safe to call repeatedly — once migrated, it's a no-op.
 */
function migrateLegacyKeys() {
  if (typeof window === "undefined") return;
  try {
    const map: [string, string][] = [
      [LEGACY.ACCESS, ACCESS],
      [LEGACY.REFRESH, REFRESH],
      [LEGACY.PROFILE, PROFILE],
    ];
    for (const [oldKey, newKey] of map) {
      const value = localStorage.getItem(oldKey);
      if (value !== null && localStorage.getItem(newKey) === null) {
        localStorage.setItem(newKey, value);
      }
      if (value !== null) {
        localStorage.removeItem(oldKey);
      }
    }
  } catch {
    // localStorage can throw in private mode; swallow and continue
  }
}

migrateLegacyKeys();

export type StoredProfile = Pick<
  AuthResponse,
  "userId" | "fullName" | "email" | "role" | "organizationId" | "organizationSlug"
>;

export const tokenStore = {
  saveAuth(auth: AuthResponse) {
    localStorage.setItem(ACCESS, auth.accessToken);
    localStorage.setItem(REFRESH, auth.refreshToken);
    const profile: StoredProfile = {
      userId: auth.userId,
      fullName: auth.fullName,
      email: auth.email,
      role: auth.role,
      organizationId: auth.organizationId,
      organizationSlug: auth.organizationSlug,
    };
    localStorage.setItem(PROFILE, JSON.stringify(profile));
  },

  saveTokens(accessToken: string, refreshToken: string) {
    localStorage.setItem(ACCESS, accessToken);
    localStorage.setItem(REFRESH, refreshToken);
  },

  access(): string | null {
    return localStorage.getItem(ACCESS);
  },

  refresh(): string | null {
    return localStorage.getItem(REFRESH);
  },

  profile(): StoredProfile | null {
    const raw = localStorage.getItem(PROFILE);
    return raw ? (JSON.parse(raw) as StoredProfile) : null;
  },

  clear() {
    localStorage.removeItem(ACCESS);
    localStorage.removeItem(REFRESH);
    localStorage.removeItem(PROFILE);
    // Defensive: also clear legacy keys if anything ever wrote to them again.
    localStorage.removeItem(LEGACY.ACCESS);
    localStorage.removeItem(LEGACY.REFRESH);
    localStorage.removeItem(LEGACY.PROFILE);
  },
};
