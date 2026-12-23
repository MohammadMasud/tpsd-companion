import { http, HttpResponse } from 'msw';
import type {
  AuthResponse,
  ErrorResponse,
  LoginRequest,
  RegisterRequest,
  TaskRequest,
  TaskSummary,
} from '../types';
import { db } from './db';

export const VALID_USER = { username: 'alice', password: 'password123' };
export const TEST_TOKEN = 'test-jwt-token';

// Matches the relative `/api` base URL on whatever origin jsdom uses.
export const api = (path: string) => `*/api${path}`;

export function errorBody(
  status: number,
  message: string,
  path: string,
  fieldErrors?: Record<string, string>,
): ErrorResponse {
  return {
    status,
    error: status === 400 ? 'Bad Request' : status === 401 ? 'Unauthorized' : 'Error',
    message,
    path,
    timestamp: new Date().toISOString(),
    ...(fieldErrors ? { fieldErrors } : {}),
  };
}

function authResponse(username: string): AuthResponse {
  return { token: TEST_TOKEN, tokenType: 'Bearer', expiresIn: 3600, username };
}

function isAuthorized(request: Request) {
  return request.headers.get('Authorization') === `Bearer ${TEST_TOKEN}`;
}

const unauthorized = (path: string) =>
  HttpResponse.json(errorBody(401, 'Authentication required', path), { status: 401 });

/** Default handlers: a happy-path backend that follows 02-openapi.yaml. */
export const handlers = [
  http.post(api('/auth/login'), async ({ request }) => {
    const body = (await request.json()) as LoginRequest;
    if (body.username === VALID_USER.username && body.password === VALID_USER.password) {
      return HttpResponse.json(authResponse(body.username));
    }
    return HttpResponse.json(errorBody(401, 'Invalid username or password', '/api/auth/login'), {
      status: 401,
    });
  }),

  http.post(api('/auth/register'), async ({ request }) => {
    const body = (await request.json()) as RegisterRequest;
    if (body.username === VALID_USER.username) {
      return HttpResponse.json(errorBody(409, 'Username already exists', '/api/auth/register'), {
        status: 409,
      });
    }
    return HttpResponse.json(authResponse(body.username), { status: 201 });
  }),

  http.get(api('/tasks/summary'), ({ request }) => {
    if (!isAuthorized(request)) return unauthorized('/api/tasks/summary');
    const tasks = db.all();
    const summary: TaskSummary = {
      todo: tasks.filter((t) => t.status === 'TODO').length,
      inProgress: tasks.filter((t) => t.status === 'IN_PROGRESS').length,
      done: tasks.filter((t) => t.status === 'DONE').length,
      overdue: tasks.filter((t) => t.overdue).length,
    };
    return HttpResponse.json(summary);
  }),

  http.get(api('/tasks'), ({ request }) => {
    if (!isAuthorized(request)) return unauthorized('/api/tasks');
    const url = new URL(request.url);
    const status = url.searchParams.get('status');
    const [field = 'createdAt', direction = 'desc'] = (
      url.searchParams.get('sort') ?? 'createdAt,desc'
    ).split(',');
    const key = field === 'dueDate' ? 'dueDate' : 'createdAt';
    const sorted = db
      .all()
      .filter((t) => !status || t.status === status)
      .sort((a, b) => {
        const cmp = (a[key] ?? '').localeCompare(b[key] ?? '');
        return direction === 'asc' ? cmp : -cmp;
      });
    return HttpResponse.json(sorted);
  }),

  http.post(api('/tasks'), async ({ request }) => {
    if (!isAuthorized(request)) return unauthorized('/api/tasks');
    const body = (await request.json()) as TaskRequest;
    if (!body.title?.trim()) {
      return HttpResponse.json(
        errorBody(400, 'Validation failed', '/api/tasks', { title: 'must not be blank' }),
        { status: 400 },
      );
    }
    const task = db.create(body);
    return HttpResponse.json(task, {
      status: 201,
      headers: { Location: `/api/tasks/${task.id}` },
    });
  }),

  http.put(api('/tasks/:id'), async ({ request, params }) => {
    if (!isAuthorized(request)) return unauthorized(`/api/tasks/${params.id}`);
    const task = db.update(Number(params.id), (await request.json()) as TaskRequest);
    return task
      ? HttpResponse.json(task)
      : HttpResponse.json(errorBody(404, 'Task not found', `/api/tasks/${params.id}`), {
          status: 404,
        });
  }),

  http.delete(api('/tasks/:id'), ({ request, params }) => {
    if (!isAuthorized(request)) return unauthorized(`/api/tasks/${params.id}`);
    return db.remove(Number(params.id))
      ? new HttpResponse(null, { status: 204 })
      : HttpResponse.json(errorBody(404, 'Task not found', `/api/tasks/${params.id}`), {
          status: 404,
        });
  }),
];
