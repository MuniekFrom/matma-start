"use client";

import { createContext, ReactNode, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { api, AuthUser, resetCsrfToken } from "../lib/api";

type RegisterData = {
  email: string | null;
  guardianEmail: string | null;
  under16: boolean;
  nickname: string;
  password: string;
  gradeNumber: number;
  termsAccepted: boolean;
  privacyNoticeAcknowledged: boolean;
};

export type LoginOutcome = {
  user: AuthUser | null;
  requiresAdminCode: boolean;
  challengeId: string | null;
  maskedEmail: string | null;
};

type AuthContextValue = {
  user: AuthUser | null;
  loading: boolean;
  login: (identifier: string, password: string) => Promise<LoginOutcome>;
  verifyAdminCode: (challengeId: string, code: string) => Promise<AuthUser>;
  register: (data: RegisterData) => Promise<void>;
  logout: () => Promise<void>;
  updateProfile: (nickname: string, gradeNumber: number | null) => Promise<AuthUser>;
  changePassword: (currentPassword: string, newPassword: string) => Promise<void>;
  deleteAccount: (currentPassword: string, confirmation: string) => Promise<void>;
  refresh: () => Promise<AuthUser | null>;
};

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [loading, setLoading] = useState(true);

  const refresh = useCallback(async () => {
    try {
      const current = await api<AuthUser>("/api/auth/me");
      setUser(current);
      return current;
    } catch {
      setUser(null);
      return null;
    }
  }, []);

  useEffect(() => {
    let active = true;
    api<AuthUser>("/api/auth/me")
      .then((current) => {
        if (active) setUser(current);
      })
      .catch(() => {
        if (active) setUser(null);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const login = useCallback(async (identifier: string, password: string) => {
    const body = new URLSearchParams({ identifier, password });
    const result = await api<{ authenticated: boolean; requiresAdminCode?: boolean; challengeId?: string; maskedEmail?: string }>("/api/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body,
    });
    if (result.requiresAdminCode) {
      resetCsrfToken();
      return { user: null, requiresAdminCode: true, challengeId: result.challengeId ?? null, maskedEmail: result.maskedEmail ?? null };
    }
    // Spring odnawia token CSRF po uwierzytelnieniu. Nie wolno używać
    // tokenu pobranego przed zalogowaniem do kolejnych operacji na koncie.
    resetCsrfToken();
    const current = await api<AuthUser>("/api/auth/me");
    setUser(current);
    return { user: current, requiresAdminCode: false, challengeId: null, maskedEmail: null };
  }, []);

  const verifyAdminCode = useCallback(async (challengeId: string, code: string) => {
    await api<{ message: string }>("/api/auth/admin-code", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ challengeId, code }),
    });
    resetCsrfToken();
    const current = await api<AuthUser>("/api/auth/me");
    setUser(current);
    return current;
  }, []);

  const register = useCallback(async (data: RegisterData) => {
    await api<AuthUser>("/api/auth/register", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(data),
    });
  }, []);

  const logout = useCallback(async () => {
    // Pobierz świeży token dla aktualnej, zalogowanej sesji.
    resetCsrfToken();
    await api<{ authenticated: boolean }>("/api/auth/logout", { method: "POST" });
    setUser(null);
    resetCsrfToken();
  }, []);

  const updateProfile = useCallback(async (nickname: string, gradeNumber: number | null) => {
    const updated = await api<AuthUser>("/api/profile", {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ nickname, gradeNumber }),
    });
    setUser(updated);
    return updated;
  }, []);

  const changePassword = useCallback(async (currentPassword: string, newPassword: string) => {
    await api<void>("/api/profile/password", {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ currentPassword, newPassword }),
    });
  }, []);

  const deleteAccount = useCallback(async (currentPassword: string, confirmation: string) => {
    await api<void>("/api/profile/account", {
      method: "DELETE",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ currentPassword, confirmation }),
    });
    setUser(null);
    resetCsrfToken();
  }, []);

  const value = useMemo<AuthContextValue>(() => ({
    user,
    loading,
    login,
    verifyAdminCode,
    register,
    logout,
    updateProfile,
    changePassword,
    deleteAccount,
    refresh,
  }), [user, loading, login, verifyAdminCode, register, logout, updateProfile, changePassword, deleteAccount, refresh]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error("useAuth musi być użyty wewnątrz AuthProvider.");
  return context;
}
