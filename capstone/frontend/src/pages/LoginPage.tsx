import { useState, type FormEvent } from 'react';
import { Alert, Button, CircularProgress, Link, Stack, TextField, Typography } from '@mui/material';
import { Link as RouterLink, useLocation, useNavigate, type Location } from 'react-router-dom';
import { AuthCard } from '../components/AuthCard';
import { useAuth } from '../hooks/useAuth';
import { toApiError } from '../services/apiError';
import { hasErrors, validateLogin, type FieldErrors } from '../utils/validation';

interface LoginLocationState {
  from?: Location;
}

type LoginField = 'username' | 'password';

export function LoginPage() {
  const { login, sessionExpired } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const state = (location.state ?? {}) as LoginLocationState;

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [errors, setErrors] = useState<FieldErrors<LoginField>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    const validation = validateLogin({ username, password });
    setErrors(validation);
    setFormError(null);
    if (hasErrors(validation)) return;

    setSubmitting(true);
    try {
      await login({ username: username.trim(), password });
      // Return to the page the user originally asked for, if any.
      const destination = state.from?.pathname ?? '/dashboard';
      navigate(destination, { replace: true });
    } catch (err) {
      const apiError = toApiError(err, 'Login failed.');
      setFormError(apiError.status === 401 ? 'Invalid username or password.' : apiError.message);
      setErrors(apiError.fieldErrors as FieldErrors<LoginField>);
      setSubmitting(false);
    }
  };

  return (
    <AuthCard title="Log in">
      <form onSubmit={handleSubmit} noValidate>
        <Stack spacing={2}>
          {sessionExpired && !formError && (
            <Alert severity="info">Your session has ended. Please log in again.</Alert>
          )}
          {formError && <Alert severity="error">{formError}</Alert>}
          <TextField
            label="Username"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            error={Boolean(errors.username)}
            helperText={errors.username}
            autoComplete="username"
            autoFocus
            required
            fullWidth
          />
          <TextField
            label="Password"
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            error={Boolean(errors.password)}
            helperText={errors.password}
            autoComplete="current-password"
            required
            fullWidth
          />
          <Button
            type="submit"
            variant="contained"
            size="large"
            disabled={submitting}
            startIcon={submitting ? <CircularProgress size={18} color="inherit" /> : undefined}
          >
            Log in
          </Button>
          <Typography variant="body2" align="center">
            No account yet?{' '}
            <Link component={RouterLink} to="/register">
              Create one
            </Link>
          </Typography>
        </Stack>
      </form>
    </AuthCard>
  );
}
