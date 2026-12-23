import { useCallback, useEffect, useRef, useState } from 'react';
import { toApiError, type ApiError } from '../services/apiError';

export interface AsyncState<T> {
  data: T | undefined;
  loading: boolean;
  error: ApiError | null;
  /** Runs the loader again, e.g. after a create, update or delete. */
  reload: () => Promise<void>;
}

/**
 * Runs `loader` on mount and whenever it changes (wrap it in useCallback).
 * Responses that arrive after a newer request started are ignored, so quick
 * filter changes never show stale data.
 */
export function useAsync<T>(loader: () => Promise<T>): AsyncState<T> {
  const [data, setData] = useState<T>();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<ApiError | null>(null);
  const latestRequest = useRef(0);

  const run = useCallback(async () => {
    const requestId = ++latestRequest.current;
    setLoading(true);
    setError(null);
    try {
      const result = await loader();
      if (requestId === latestRequest.current) setData(result);
    } catch (err) {
      if (requestId === latestRequest.current) setError(toApiError(err));
    } finally {
      if (requestId === latestRequest.current) setLoading(false);
    }
  }, [loader]);

  useEffect(() => {
    void run();
  }, [run]);

  // Ignore responses that arrive after unmount.
  useEffect(
    () => () => {
      latestRequest.current += 1;
    },
    [],
  );

  return { data, loading, error, reload: run };
}
