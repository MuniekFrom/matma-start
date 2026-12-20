import { createContext, ReactNode, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { authApi } from "./api";
import { AuthUser } from "./types";

type LoginResult = { requiresAdminCode: boolean; challengeId: string | null; maskedEmail: string | null };
type AuthValue = {
  user: AuthUser | null; loading: boolean;
  login: (identifier: string, password: string) => Promise<LoginResult>;
  verifyAdminCode: (challengeId: string, code: string) => Promise<void>;
  logout: () => Promise<void>; refresh: () => Promise<AuthUser | null>;
};
const AuthContext = createContext<AuthValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null), [loading, setLoading] = useState(true);
  const refresh = useCallback(async () => { try { const current = await authApi.me(); setUser(current); return current; } catch { setUser(null); return null; } }, []);
  useEffect(() => { refresh().finally(() => setLoading(false)); }, [refresh]);
  const login = useCallback(async (identifier: string, password: string) => {
    const result = await authApi.login(identifier, password);
    if (result.requiresAdminCode) return { requiresAdminCode: true, challengeId: result.challengeId ?? null, maskedEmail: result.maskedEmail ?? null };
    await refresh();
    return { requiresAdminCode: false, challengeId: null, maskedEmail: null };
  }, [refresh]);
  const verifyAdminCode = useCallback(async (challengeId: string, code: string) => { const current = await authApi.verifyAdminCode(challengeId, code); setUser(current); }, []);
  const logout = useCallback(async () => { await authApi.logout(); setUser(null); }, []);
  const value = useMemo(() => ({ user, loading, login, verifyAdminCode, logout, refresh }), [user, loading, login, verifyAdminCode, logout, refresh]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
export function useAuth() { const value = useContext(AuthContext); if (!value) throw new Error("useAuth wymaga AuthProvider"); return value; }
