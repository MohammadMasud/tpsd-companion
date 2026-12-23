import type { TaskSort, TaskStatus } from '../types';

export const STATUS_LABELS: Record<TaskStatus, string> = {
  TODO: 'To do',
  IN_PROGRESS: 'In progress',
  DONE: 'Done',
};

export const SORT_OPTIONS: { value: TaskSort; label: string }[] = [
  { value: 'createdAt,desc', label: 'Newest first' },
  { value: 'createdAt,asc', label: 'Oldest first' },
  { value: 'dueDate,asc', label: 'Due date (soonest)' },
  { value: 'dueDate,desc', label: 'Due date (latest)' },
];

export const STATUS_COLORS: Record<TaskStatus, 'default' | 'info' | 'success'> = {
  TODO: 'default',
  IN_PROGRESS: 'info',
  DONE: 'success',
};

/**
 * Formats an ISO date (`YYYY-MM-DD`) for display without shifting it by the
 * browser's time zone, which `new Date('2025-01-31')` would do.
 */
export function formatDueDate(isoDate: string, locale?: string): string {
  const [year, month, day] = isoDate.split('-').map(Number);
  if (!year || !month || !day) return isoDate;
  return new Date(year, month - 1, day).toLocaleDateString(locale, {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  });
}
