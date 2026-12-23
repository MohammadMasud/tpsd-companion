import { Alert, Button } from '@mui/material';
import type { ApiError } from '../services/apiError';

interface ErrorAlertProps {
  error: ApiError | null;
  onRetry?: () => void;
}

export function ErrorAlert({ error, onRetry }: ErrorAlertProps) {
  if (!error) return null;
  return (
    <Alert
      severity="error"
      action={
        onRetry && (
          <Button color="inherit" size="small" onClick={onRetry}>
            Retry
          </Button>
        )
      }
    >
      {error.message}
    </Alert>
  );
}
