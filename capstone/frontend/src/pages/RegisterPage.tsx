import { useState, type FormEvent } from 'react';
import { Alert, Button, CircularProgress, Link, Stack, TextField, Typography } from '@mui/material';
import { Link as RouterLink, useNavigate } from 'react-router-dom';
import { AuthCard } from '../components/AuthCard';
import { useAuth } from '../hooks/useAuth';
import { toApiError } from '../services/apiError';
import {
  LIMITS,
  hasErrors,
  validateRegister,
  type FieldErrors,
  type RegisterInput,
} from '../utils/validation';

export function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();

  const [values, setValues] = useState<RegisterInput>({
    username: '',
    password: '',
    confirmPassword: '',
  });
  const [errors, setErrors] = useState<FieldErrors<keyof RegisterInput>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const update = (field: keyof RegisterInput) => (value: string) => {
    setValues((prev) => ({ ...prev, [field]: value }));
    setErrors((prev) => ({ ...prev, [field]: undefined }));
  };

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    const validation = validateRegister(values);
    setErrors(validation);
    setFormError(null);
    if (hasErrors(validation)) return;

    setSubmitting(true);
    try {
      await register({ username: values.username.trim(), password: values.password });
      navigate('/dashboard', { replace: true });
    } catch (err) {
      const apiError = toApiError(err, 'Registration failed.');
      setFormError(apiError.status === 409 ? 'That username is already taken.' : apiError.message);
      setErrors(apiError.fieldErrors as FieldErrors<keyof RegisterInput>);
      setSubmitting(false);
    }
  };

  return (
    <AuthCard title="Create account">
      <form onSubmit={handleSubmit} noValidate>
        <Stack spacing={2}>
          {formError && <Alert severity="error">{formError}</Alert>}
          <TextField
            label="Username"
            value={values.username}
            onChange={(e) => update('username')(e.target.value)}
            error={Boolean(errors.username)}
            helperText={errors.username ?? `${LIMITS.usernameMin}–${LIMITS.usernameMax} characters`}
            autoComplete="username"
            autoFocus
            required
            fullWidth
          />
          <TextField
            label="Password"
            type="password"
            value={values.password}
            onChange={(e) => update('password')(e.target.value)}
            error={Boolean(errors.password)}
            helperText={errors.password ?? `At least ${LIMITS.passwordMin} characters`}
            autoComplete="new-password"
            required
            fullWidth
          />
          <TextField
            label="Confirm password"
            type="password"
            value={values.confirmPassword}
            onChange={(e) => update('confirmPassword')(e.target.value)}
            error={Boolean(errors.confirmPassword)}
            helperText={errors.confirmPassword}
            autoComplete="new-password"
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
            Create account
          </Button>
          <Typography variant="body2" align="center">
            Already registered?{' '}
            <Link component={RouterLink} to="/login">
              Log in
            </Link>
          </Typography>
        </Stack>
      </form>
    </AuthCard>
  );
}
