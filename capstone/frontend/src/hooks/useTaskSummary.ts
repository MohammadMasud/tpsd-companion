import { useCallback } from 'react';
import { taskService } from '../services/taskService';
import type { TaskSummary } from '../types';
import { useAsync, type AsyncState } from './useAsync';

export function useTaskSummary(): AsyncState<TaskSummary> {
  const loader = useCallback(() => taskService.summary(), []);
  return useAsync(loader);
}
