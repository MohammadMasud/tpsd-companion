import { useCallback } from 'react';
import { taskService } from '../services/taskService';
import type { Task, TaskSort, TaskStatus } from '../types';
import { useAsync, type AsyncState } from './useAsync';

export function useTasks(status: TaskStatus | undefined, sort: TaskSort): AsyncState<Task[]> {
  const loader = useCallback(() => taskService.list({ status, sort }), [status, sort]);
  return useAsync(loader);
}
