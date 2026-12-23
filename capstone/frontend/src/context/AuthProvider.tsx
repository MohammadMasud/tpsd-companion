import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { AuthContext, type AuthContextValue } from './AuthContext';
import { authService } from '../services/authService';
import { setUnauthorizedHandler } from '../services/apiClient';
import { tokenStorage, type StoredSession } from '../services/tokenStorage';
import type { AuthResponse } from '../types';

function toSession(response: AuthResponse): StoredSession {
  return {
    token: response.token,
    username: response.username,
    expiresAt: Date.now() + response.expiresIn * 1000,
  };
}

/**
 * Owns the logged-in session. The token lives in React state (for rendering)
 * and in localStorage (to survive a refresh, and for the Axios interceptor).
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<StoredSession | null>(() => tokenStorage.load());
  const [sessionExpired, setSessionExpired] = useState(false);

  const startSession = useCallback((response: AuthResponse) => {
    const next = toSession(response);
    tokenStorage.save(next);
    setSession(next);
    setSessionExpired(false);
  }, []);

  const endSession = useCallback((expired: boolean) => {
    tokenStorage.clear();
    setSession(null);
    setSessionExpired(expired);
  }, []);

  const logout = useCallback(() => endSession(false), [endSession]);

  const login = useCallback<AuthContextValue['login']>(
    async (credentials) => startSession(await authService.login(credentials)),
    [startSession],
  );

  const register = useCallback<AuthContextValue['register']>(
    async (credentials) => startSession(await authService.register(credentials)),
    [startSession],
  );

  // Any 401 from a protected endpoint ends the session. <ProtectedRoute> then
  // sees isAuthenticated === false and redirects to /login, remembering the
  // page the user was on so they return there after logging in again.
  useEffect(() => setUnauthorizedHandler(() => endSession(true)), [endSession]);

  // End the session on the client as soon as the token's lifetime runs out.
  useEffect(() => {
    if (!session) return;
    const remaining = session.expiresAt - Date.now();
    const timer = window.setTimeout(() => endSession(true), Math.max(remaining, 0));
    return () => window.clearTimeout(timer);
  }, [session, endSession]);

  const value = useMemo<AuthContextValue>(
    () => ({
      token: session?.token ?? null,
      username: session?.username ?? null,
      isAuthenticated: session !== null,
      sessionExpired,
      login,
      register,
      logout,
    }),
    [session, sessionExpired, login, register, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
