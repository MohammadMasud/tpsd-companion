/**
 * Types that mirror `capstone/specs/02-openapi.yaml` exactly.
 * If the contract changes, change the spec first, then this file.
 */

export const TASK_STATUSES = ['TODO', 'IN_PROGRESS', 'DONE'] as const;
export type TaskStatus = (typeof TASK_STATUSES)[number];

export interface RegisterRequest {
  username: string;
  password: string;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  /** Token lifetime in seconds. */
  expiresIn: number;
  username: string;
}

export interface TaskRequest {
  title: string;
  description?: string | null;
  status?: TaskStatus;
  /** ISO date, `YYYY-MM-DD`. */
  dueDate?: string | null;
}

export interface Task {
  id: number;
  title: string;
  description: string | null;
  status: TaskStatus;
  dueDate: string | null;
  overdue: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface TaskSummary {
  todo: number;
  inProgress: number;
  done: number;
  overdue: number;
}

export interface ErrorResponse {
  status: number;
  error: string;
  message: string;
  path: string;
  timestamp: string;
  fieldErrors?: Record<string, string>;
}

export type SortField = 'dueDate' | 'createdAt';
export type SortDirection = 'asc' | 'desc';
/** Value of the `sort` query parameter, e.g. `dueDate,asc`. */
export type TaskSort = `${SortField},${SortDirection}`;

export interface TaskQuery {
  status?: TaskStatus;
  sort?: TaskSort;
}
