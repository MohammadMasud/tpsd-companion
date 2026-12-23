import { http, HttpResponse } from 'msw';
import { apiClient, setUnauthorizedHandler } from './apiClient';
import { toApiError } from './apiError';
import { tokenStorage } from './tokenStorage';
import { api, errorBody } from '../test/handlers';
import { server } from '../test/server';

describe('apiClient', () => {
  it('adds the Bearer token from storage to each request', async () => {
    let authHeader: string | null = null;
    server.use(
      http.get(api('/ping'), ({ request }) => {
        authHeader = request.headers.get('Authorization');
        return HttpResponse.json({ ok: true });
      }),
    );
    tokenStorage.save({ token: 'abc', username: 'alice', expiresAt: Date.now() + 60_000 });

    await apiClient.get('/ping');

    expect(authHeader).toBe('Bearer abc');
  });

  it('calls the unauthorized handler on a 401 from a protected endpoint only', async () => {
    server.use(
      http.get(api('/tasks'), () =>
        HttpResponse.json(errorBody(401, 'x', '/api/tasks'), { status: 401 }),
      ),
      http.post(api('/auth/login'), () =>
        HttpResponse.json(errorBody(401, 'x', '/api/auth/login'), { status: 401 }),
      ),
    );
    const handler = vi.fn();
    const remove = setUnauthorizedHandler(handler);

    await expect(apiClient.post('/auth/login', {})).rejects.toThrow();
    expect(handler).not.toHaveBeenCalled();

    await expect(apiClient.get('/tasks')).rejects.toThrow();
    expect(handler).toHaveBeenCalledTimes(1);
    remove();
  });

  it('maps an ErrorResponse body to an ApiError', async () => {
    server.use(
      http.post(api('/tasks'), () =>
        HttpResponse.json(
          errorBody(400, 'Validation failed', '/api/tasks', { title: 'required' }),
          {
            status: 400,
          },
        ),
      ),
    );

    const error = await apiClient.post('/tasks', {}).catch((e: unknown) => e);

    expect(toApiError(error)).toEqual({
      status: 400,
      message: 'Validation failed',
      fieldErrors: { title: 'required' },
    });
  });

  it('reports network failures in plain language', async () => {
    server.use(http.get(api('/tasks'), () => HttpResponse.error()));

    const error = await apiClient.get('/tasks').catch((e: unknown) => e);

    expect(toApiError(error).message).toMatch(/cannot reach the server/i);
  });
});
