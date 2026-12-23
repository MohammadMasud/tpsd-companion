import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { api, errorBody, VALID_USER } from '../test/handlers';
import { renderApp } from '../test/renderApp';
import { server } from '../test/server';

async function fillForm(
  user: ReturnType<typeof renderApp>['user'],
  username: string,
  password: string,
  confirm = password,
) {
  if (username) await user.type(screen.getByLabelText(/username/i), username);
  if (password) await user.type(screen.getByLabelText(/^password/i), password);
  if (confirm) await user.type(screen.getByLabelText(/confirm password/i), confirm);
  await user.click(screen.getByRole('button', { name: /create account/i }));
}

describe('Registration', () => {
  it('registers a new user and opens the dashboard', async () => {
    const { user } = renderApp({ route: '/register' });
    await fillForm(user, 'bob', 'supersecret');

    expect(await screen.findByRole('heading', { name: /my tasks/i })).toBeInTheDocument();
    expect(screen.getByTestId('current-user')).toHaveTextContent('bob');
  });

  it('enforces the spec limits on the client', async () => {
    const { user } = renderApp({ route: '/register' });
    await fillForm(user, 'ab', 'short', 'different');

    expect(screen.getByText('Username must be 3–50 characters')).toBeInTheDocument();
    expect(screen.getByText('Password must be 8–100 characters')).toBeInTheDocument();
    expect(screen.getByText('Passwords do not match')).toBeInTheDocument();
  });

  it('explains a 409 conflict', async () => {
    const { user } = renderApp({ route: '/register' });
    await fillForm(user, VALID_USER.username, 'supersecret');

    expect(await screen.findByRole('alert')).toHaveTextContent(/already taken/i);
  });

  it('shows fieldErrors returned by the backend next to the fields', async () => {
    server.use(
      http.post(api('/auth/register'), () =>
        HttpResponse.json(
          errorBody(400, 'Validation failed', '/api/auth/register', {
            password: 'size must be between 8 and 100',
          }),
          { status: 400 },
        ),
      ),
    );
    const { user } = renderApp({ route: '/register' });
    await fillForm(user, 'carol', 'supersecret');

    expect(await screen.findByRole('alert')).toHaveTextContent('Validation failed');
    expect(screen.getByText('size must be between 8 and 100')).toBeInTheDocument();
  });
});
