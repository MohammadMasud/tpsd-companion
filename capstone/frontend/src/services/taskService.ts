import { apiClient } from './apiClient';
import type { Task, TaskQuery, TaskRequest, TaskSummary } from '../types';

export const taskService = {
  async list(query: TaskQuery = {}): Promise<Task[]> {
    const params: Record<string, string> = {};
    if (query.status) params.status = query.status;
    if (query.sort) params.sort = query.sort;
    const { data } = await apiClient.get<Task[]>('/tasks', { params });
    return data;
  },

  async summary(): Promise<TaskSummary> {
    const { data } = await apiClient.get<TaskSummary>('/tasks/summary');
    return data;
  },

  async get(id: number): Promise<Task> {
    const { data } = await apiClient.get<Task>(`/tasks/${id}`);
    return data;
  },

  async create(body: TaskRequest): Promise<Task> {
    const { data } = await apiClient.post<Task>('/tasks', body);
    return data;
  },

  async update(id: number, body: TaskRequest): Promise<Task> {
    const { data } = await apiClient.put<Task>(`/tasks/${id}`, body);
    return data;
  },

  async remove(id: number): Promise<void> {
    await apiClient.delete(`/tasks/${id}`);
  },
};
