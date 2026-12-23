import { screen, waitFor } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { api, errorBody, TEST_TOKEN, VALID_USER } from '../test/handlers';
import { renderApp } from '../test/renderApp';
import { server } from '../test/server';
import { tokenStorage } from '../services/tokenStorage';

describe('Login flow', () => {
  it('logs in with valid credentials, stores the token and opens the dashboard', async () => {
    const { user } = renderApp({ route: '/login' });

    await user.type(screen.getByLabelText(/username/i), VALID_USER.username);
    await user.type(screen.getByLabelText(/password/i), VALID_USER.password);
    await user.click(screen.getByRole('button', { name: /log in/i }));

    expect(await screen.findByRole('heading', { name: /my tasks/i })).toBeInTheDocument();
    expect(screen.getByTestId('location')).toHaveTextContent('/dashboard');
    expect(tokenStorage.getToken()).toBe(TEST_TOKEN);
  });

  it('shows an error and stays on /login when the credentials are wrong', async () => {
    const { user } = renderApp({ route: '/login' });

    await user.type(screen.getByLabelText(/username/i), VALID_USER.username);
    await user.type(screen.getByLabelText(/password/i), 'wrong-password');
    await user.click(screen.getByRole('button', { name: /log in/i }));

    expect(await screen.findByRole('alert')).toHaveTextContent(/invalid username or password/i);
    expect(screen.getByTestId('location')).toHaveTextContent('/login');
    expect(tokenStorage.getToken()).toBeNull();
  });

  it('validates required fields before calling the API', async () => {
    let called = false;
    server.use(
      http.post(api('/auth/login'), () => {
        called = true;
        return HttpResponse.json({});
      }),
    );
    const { user } = renderApp({ route: '/login' });

    await user.click(screen.getByRole('button', { name: /log in/i }));

    expect(screen.getByText('Username is required')).toBeInTheDocument();
    expect(screen.getByText('Password is required')).toBeInTheDocument();
    expect(called).toBe(false);
  });

  it('shows the backend message for other errors', async () => {
    server.use(
      http.post(api('/auth/login'), () =>
        HttpResponse.json(errorBody(500, 'Database unavailable', '/api/auth/login'), {
          status: 500,
        }),
      ),
    );
    const { user } = renderApp({ route: '/login' });

    await user.type(screen.getByLabelText(/username/i), VALID_USER.username);
    await user.type(screen.getByLabelText(/password/i), VALID_USER.password);
    await user.click(screen.getByRole('button', { name: /log in/i }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Database unavailable');
  });

  it('returns the user to the page they originally requested', async () => {
    const { user } = renderApp({ route: '/dashboard' });
    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent('/login'));

    await user.type(screen.getByLabelText(/username/i), VALID_USER.username);
    await user.type(screen.getByLabelText(/password/i), VALID_USER.password);
    await user.click(screen.getByRole('button', { name: /log in/i }));

    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent('/dashboard'));
  });
});
