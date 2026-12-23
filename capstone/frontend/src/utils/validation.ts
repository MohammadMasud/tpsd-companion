/**
 * Client-side validation that mirrors the limits in the product spec
 * (FR-1, FR-3) and the OpenAPI schema. The backend validates again: the
 * client checks only give faster feedback.
 */
import { TASK_STATUSES, type TaskStatus } from '../types';

export const LIMITS = {
  usernameMin: 3,
  usernameMax: 50,
  passwordMin: 8,
  passwordMax: 100,
  titleMax: 120,
  descriptionMax: 2000,
} as const;

export type FieldErrors<K extends string> = Partial<Record<K, string>>;

export interface CredentialsInput {
  username: string;
  password: string;
}

/** Login only checks presence; length rules apply at registration. */
export function validateLogin(input: CredentialsInput): FieldErrors<keyof CredentialsInput> {
  const errors: FieldErrors<keyof CredentialsInput> = {};
  if (!input.username.trim()) errors.username = 'Username is required';
  if (!input.password) errors.password = 'Password is required';
  return errors;
}

export interface RegisterInput extends CredentialsInput {
  confirmPassword: string;
}

export function validateRegister(input: RegisterInput): FieldErrors<keyof RegisterInput> {
  const errors: FieldErrors<keyof RegisterInput> = {};
  const username = input.username.trim();
  if (!username) {
    errors.username = 'Username is required';
  } else if (username.length < LIMITS.usernameMin || username.length > LIMITS.usernameMax) {
    errors.username = `Username must be ${LIMITS.usernameMin}–${LIMITS.usernameMax} characters`;
  }

  if (!input.password) {
    errors.password = 'Password is required';
  } else if (
    input.password.length < LIMITS.passwordMin ||
    input.password.length > LIMITS.passwordMax
  ) {
    errors.password = `Password must be ${LIMITS.passwordMin}–${LIMITS.passwordMax} characters`;
  }

  if (input.confirmPassword !== input.password) {
    errors.confirmPassword = 'Passwords do not match';
  }
  return errors;
}

export interface TaskFormInput {
  title: string;
  description: string;
  status: TaskStatus;
  /** `YYYY-MM-DD` or empty string. */
  dueDate: string;
}

const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/;

export function isValidIsoDate(value: string): boolean {
  if (!ISO_DATE.test(value)) return false;
  const date = new Date(`${value}T00:00:00Z`);
  return !Number.isNaN(date.getTime()) && date.toISOString().startsWith(value);
}

export function validateTask(input: TaskFormInput): FieldErrors<keyof TaskFormInput> {
  const errors: FieldErrors<keyof TaskFormInput> = {};
  const title = input.title.trim();
  if (!title) {
    errors.title = 'Title is required';
  } else if (title.length > LIMITS.titleMax) {
    errors.title = `Title must be at most ${LIMITS.titleMax} characters`;
  }

  if (input.description.length > LIMITS.descriptionMax) {
    errors.description = `Description must be at most ${LIMITS.descriptionMax} characters`;
  }

  if (!TASK_STATUSES.includes(input.status)) {
    errors.status = 'Choose a valid status';
  }

  if (input.dueDate && !isValidIsoDate(input.dueDate)) {
    errors.dueDate = 'Enter a valid date';
  }
  return errors;
}

export function hasErrors(errors: object): boolean {
  return Object.values(errors).some(Boolean);
}
