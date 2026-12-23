import type { Task, TaskRequest } from '../types';

/**
 * A tiny in-memory stand-in for the backend's task table, used by the MSW
 * handlers. Tests call `db.reset()` (done in setup.ts) between runs.
 */
let tasks: Task[] = [];
let nextId = 1;

const NOW = '2025-01-01T09:00:00Z';

export function makeTask(overrides: Partial<Task> = {}): Task {
  const id = overrides.id ?? nextId++;
  nextId = Math.max(nextId, id + 1);
  return {
    id,
    title: `Task ${id}`,
    description: null,
    status: 'TODO',
    dueDate: null,
    overdue: false,
    createdAt: NOW,
    updatedAt: NOW,
    ...overrides,
  };
}

export const db = {
  reset(seed: Task[] = []) {
    tasks = [];
    nextId = 1;
    seed.forEach((t) => db.insert(t));
  },
  all: () => [...tasks],
  find: (id: number) => tasks.find((t) => t.id === id),
  insert(task: Task) {
    tasks.push(task);
    nextId = Math.max(nextId, task.id + 1);
    return task;
  },
  create(body: TaskRequest) {
    return db.insert(
      makeTask({
        id: nextId,
        title: body.title,
        description: body.description ?? null,
        status: body.status ?? 'TODO',
        dueDate: body.dueDate ?? null,
      }),
    );
  },
  update(id: number, body: TaskRequest) {
    const task = db.find(id);
    if (!task) return undefined;
    Object.assign(task, {
      title: body.title,
      description: body.description ?? null,
      status: body.status ?? 'TODO',
      dueDate: body.dueDate ?? null,
    });
    return task;
  },
  remove(id: number) {
    const before = tasks.length;
    tasks = tasks.filter((t) => t.id !== id);
    return tasks.length < before;
  },
};
