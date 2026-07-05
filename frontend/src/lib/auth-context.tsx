import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import { api } from "./api";
import { tokenStore, type StoredProfile } from "./token-store";
import type { AuthResponse, Role } from "./types";

interface AuthContextValue {
  profile: StoredProfile | null;
  isAuthenticated: boolean;
  hasRole: (...roles: Role[]) => boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (input: RegisterInput) => Promise<void>;
  logout: () => void;
}

interface RegisterInput {
  fullName: string;
  email: string;
  password: string;
  organizationName: string;
  organizationSlug: string;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [profile, setProfile] = useState<StoredProfile | null>(() =>
    tokenStore.profile()
  );

  // Keep state in sync with localStorage when other tabs change it
  useEffect(() => {
    const handler = () => setProfile(tokenStore.profile());
    window.addEventListener("storage", handler);
    return () => window.removeEventListener("storage", handler);
  }, []);

  const persist = useCallback((auth: AuthResponse) => {
    tokenStore.saveAuth(auth);
    setProfile({
      userId: auth.userId,
      fullName: auth.fullName,
      email: auth.email,
      role: auth.role,
      organizationId: auth.organizationId,
      organizationSlug: auth.organizationSlug,
    });
  }, []);

  const login = useCallback(
    async (email: string, password: string) => {
      const { data } = await api.post<AuthResponse>("/auth/login", {
        email,
        password,
      });
      persist(data);
    },
    [persist]
  );

  const register = useCallback(
    async (input: RegisterInput) => {
      const { data } = await api.post<AuthResponse>("/auth/register", input);
      persist(data);
    },
    [persist]
  );

  const logout = useCallback(() => {
    tokenStore.clear();
    setProfile(null);
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({
      profile,
      isAuthenticated: !!profile,
      hasRole: (...roles) => (profile ? roles.includes(profile.role) : false),
      login,
      register,
      logout,
    }),
    [profile, login, register, logout]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth must be used inside <AuthProvider>");
  return ctx;
}
