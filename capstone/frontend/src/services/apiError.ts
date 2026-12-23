import axios from 'axios';
import type { ErrorResponse } from '../types';

/** A UI-friendly view of any failure, built from the backend's ErrorResponse when present. */
export interface ApiError {
  status?: number;
  message: string;
  fieldErrors: Record<string, string>;
}

function isErrorResponse(data: unknown): data is ErrorResponse {
  return (
    typeof data === 'object' &&
    data !== null &&
    typeof (data as Record<string, unknown>).message === 'string'
  );
}

export function toApiError(
  error: unknown,
  fallback = 'Something went wrong. Please try again.',
): ApiError {
  if (axios.isAxiosError(error)) {
    const data: unknown = error.response?.data;
    if (isErrorResponse(data)) {
      return {
        status: data.status ?? error.response?.status,
        message: data.message || fallback,
        fieldErrors: data.fieldErrors ?? {},
      };
    }
    if (!error.response) {
      return { message: 'Cannot reach the server. Check your connection.', fieldErrors: {} };
    }
    return { status: error.response.status, message: fallback, fieldErrors: {} };
  }
  if (error instanceof Error && error.message) {
    return { message: error.message, fieldErrors: {} };
  }
  return { message: fallback, fieldErrors: {} };
}
