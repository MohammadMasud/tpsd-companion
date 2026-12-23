import axios, { AxiosHeaders } from 'axios';
import { tokenStorage } from './tokenStorage';

/**
 * Relative `/api` by default: the Vite dev server and the nginx container
 * both proxy it to the backend. Override with VITE_API_BASE_URL when the API
 * lives on another origin.
 */
export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
  timeout: 15_000,
});

type UnauthorizedHandler = () => void;
let onUnauthorized: UnauthorizedHandler | null = null;

/**
 * Lets the AuthProvider decide what a 401 means (log out and go to /login)
 * without this module depending on React.
 * Returns a function that removes the handler.
 */
export function setUnauthorizedHandler(handler: UnauthorizedHandler | null): () => void {
  onUnauthorized = handler;
  return () => {
    if (onUnauthorized === handler) onUnauthorized = null;
  };
}

apiClient.interceptors.request.use((config) => {
  const token = tokenStorage.getToken();
  if (token) {
    const headers = AxiosHeaders.from(config.headers);
    headers.set('Authorization', `Bearer ${token}`);
    config.headers = headers;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    // A 401 from /auth/login means "wrong credentials" and is shown on the
    // form. Any other 401 means the session is missing or expired.
    if (
      axios.isAxiosError(error) &&
      error.response?.status === 401 &&
      !error.config?.url?.startsWith('/auth/')
    ) {
      onUnauthorized?.();
    }
    return Promise.reject(error);
  },
);
