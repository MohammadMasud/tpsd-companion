/**
 * Persists the session in localStorage so a page refresh keeps the user
 * logged in. The token is stored together with its absolute expiry time.
 */

const STORAGE_KEY = 'taskManager.session';

export interface StoredSession {
  token: string;
  username: string;
  /** Epoch milliseconds after which the token must not be used. */
  expiresAt: number;
}

function isStoredSession(value: unknown): value is StoredSession {
  if (typeof value !== 'object' || value === null) return false;
  const v = value as Record<string, unknown>;
  return (
    typeof v.token === 'string' && typeof v.username === 'string' && typeof v.expiresAt === 'number'
  );
}

export const tokenStorage = {
  load(now: number = Date.now()): StoredSession | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return null;
      const parsed: unknown = JSON.parse(raw);
      if (!isStoredSession(parsed) || parsed.expiresAt <= now) {
        localStorage.removeItem(STORAGE_KEY);
        return null;
      }
      return parsed;
    } catch {
      localStorage.removeItem(STORAGE_KEY);
      return null;
    }
  },

  save(session: StoredSession): void {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
  },

  clear(): void {
    localStorage.removeItem(STORAGE_KEY);
  },

  /** Read by the Axios interceptor on every request. */
  getToken(): string | null {
    return this.load()?.token ?? null;
  },
};
