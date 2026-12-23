import { createContext } from 'react';
import type { LoginRequest, RegisterRequest } from '../types';

export interface AuthContextValue {
  token: string | null;
  username: string | null;
  isAuthenticated: boolean;
  /** True after the session ended on its own (expired token or a 401), not by "Log out". */
  sessionExpired: boolean;
  login: (credentials: LoginRequest) => Promise<void>;
  register: (credentials: RegisterRequest) => Promise<void>;
  logout: () => void;
}

export const AuthContext = createContext<AuthContextValue | undefined>(undefined);
