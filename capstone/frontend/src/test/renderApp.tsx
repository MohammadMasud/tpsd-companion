import { render } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { CssBaseline, ThemeProvider } from '@mui/material';
import { MemoryRouter, useLocation } from 'react-router-dom';
import { App } from '../App';
import { theme } from '../theme';
import { tokenStorage } from '../services/tokenStorage';
import { TEST_TOKEN, VALID_USER } from './handlers';

/** Renders the current path so tests can assert on redirects. */
function LocationDisplay() {
  const location = useLocation();
  return <div data-testid="location">{location.pathname}</div>;
}

interface RenderAppOptions {
  route?: string;
  /** Start with a valid session in localStorage. */
  authenticated?: boolean;
}

/** Renders the whole app (routes, auth, theme) at `route`, as a user would see it. */
export function renderApp({ route = '/', authenticated = false }: RenderAppOptions = {}) {
  if (authenticated) {
    tokenStorage.save({
      token: TEST_TOKEN,
      username: VALID_USER.username,
      expiresAt: Date.now() + 60 * 60 * 1000,
    });
  }
  const user = userEvent.setup();
  const utils = render(
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <MemoryRouter
        initialEntries={[route]}
        future={{ v7_startTransition: true, v7_relativeSplatPath: true }}
      >
        <App />
        <LocationDisplay />
      </MemoryRouter>
    </ThemeProvider>,
  );
  return { user, ...utils };
}
