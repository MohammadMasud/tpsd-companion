import { screen, waitFor } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { api, errorBody } from '../test/handlers';
import { renderApp } from '../test/renderApp';
import { server } from '../test/server';
import { tokenStorage } from '../services/tokenStorage';

describe('Protected routes', () => {
  it('redirects an anonymous visitor from /dashboard to /login', async () => {
    renderApp({ route: '/dashboard' });

    expect(await screen.findByRole('heading', { name: /log in/i })).toBeInTheDocument();
    expect(screen.getByTestId('location')).toHaveTextContent('/login');
  });

  it('treats an expired stored token as logged out', async () => {
    tokenStorage.save({ token: 'old', username: 'alice', expiresAt: Date.now() - 1000 });
    renderApp({ route: '/dashboard' });

    expect(await screen.findByRole('heading', { name: /log in/i })).toBeInTheDocument();
  });

  it('lets an authenticated user in', async () => {
    renderApp({ route: '/dashboard', authenticated: true });

    expect(await screen.findByRole('heading', { name: /my tasks/i })).toBeInTheDocument();
  });

  it('sends a logged-in user away from /login', async () => {
    renderApp({ route: '/login', authenticated: true });

    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent('/dashboard'));
  });

  it('logs out and redirects to /login when the API answers 401', async () => {
    server.use(
      http.get(api('/tasks'), () =>
        HttpResponse.json(errorBody(401, 'Token expired', '/api/tasks'), { status: 401 }),
      ),
    );
    renderApp({ route: '/dashboard', authenticated: true });

    expect(await screen.findByText(/your session has ended/i)).toBeInTheDocument();
    expect(screen.getByTestId('location')).toHaveTextContent('/login');
    expect(tokenStorage.getToken()).toBeNull();
  });

  it('logs out from the app bar', async () => {
    const { user } = renderApp({ route: '/dashboard', authenticated: true });

    await user.click(await screen.findByRole('button', { name: /log out/i }));

    expect(await screen.findByRole('heading', { name: /log in/i })).toBeInTheDocument();
    expect(tokenStorage.getToken()).toBeNull();
  });
});
