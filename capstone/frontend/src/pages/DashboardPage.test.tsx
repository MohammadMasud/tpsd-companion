import { screen, waitFor, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { db, makeTask } from '../test/db';
import { api, errorBody } from '../test/handlers';
import { renderApp } from '../test/renderApp';
import { server } from '../test/server';

function seed() {
  db.reset([
    makeTask({
      id: 1,
      title: 'Write spec',
      status: 'DONE',
      dueDate: '2025-01-10',
      createdAt: '2025-01-01T09:00:00Z',
    }),
    makeTask({
      id: 2,
      title: 'Build API',
      status: 'IN_PROGRESS',
      dueDate: '2025-03-01',
      createdAt: '2025-01-02T09:00:00Z',
    }),
    makeTask({
      id: 3,
      title: 'Pay invoice',
      status: 'TODO',
      dueDate: '2024-12-01',
      overdue: true,
      createdAt: '2025-01-03T09:00:00Z',
    }),
  ]);
}

const renderDashboard = () => renderApp({ route: '/dashboard', authenticated: true });

const taskTitles = () =>
  within(screen.getByRole('list', { name: 'Tasks' }))
    .getAllByRole('heading', { level: 3 })
    .map((h) => h.textContent);

describe('Dashboard', () => {
  beforeEach(seed);

  it('shows summary counts from /api/tasks/summary', async () => {
    renderDashboard();

    expect(await screen.findByTestId('summary-todo')).toHaveTextContent('1');
    expect(screen.getByTestId('summary-inProgress')).toHaveTextContent('1');
    expect(screen.getByTestId('summary-done')).toHaveTextContent('1');
    expect(screen.getByTestId('summary-overdue')).toHaveTextContent('1');
  });

  it('lists tasks newest first and highlights overdue ones', async () => {
    renderDashboard();

    await screen.findByText('Pay invoice');
    expect(taskTitles()).toEqual(['Pay invoice', 'Build API', 'Write spec']);
    expect(screen.getByTestId('task-3')).toHaveAttribute('data-overdue', 'true');
    expect(screen.getByTestId('task-2')).not.toHaveAttribute('data-overdue');
    expect(within(screen.getByTestId('task-3')).getByText('Overdue')).toBeInTheDocument();
  });

  it('filters by status through the API', async () => {
    const requested: (string | null)[] = [];
    server.events.on('request:start', ({ request }) => {
      const url = new URL(request.url);
      if (url.pathname === '/api/tasks') requested.push(url.searchParams.get('status'));
    });
    const { user } = renderDashboard();
    await screen.findByText('Pay invoice');

    await user.click(screen.getByRole('combobox', { name: 'Status' }));
    await user.click(screen.getByRole('option', { name: 'In progress' }));

    await waitFor(() => expect(taskTitles()).toEqual(['Build API']));
    expect(requested).toContain('IN_PROGRESS');
    server.events.removeAllListeners();
  });

  it('shows an empty-state message when no task matches the filter', async () => {
    db.reset([makeTask({ id: 1, title: 'Only todo', status: 'TODO' })]);
    const { user } = renderDashboard();
    await screen.findByText('Only todo');

    await user.click(screen.getByRole('combobox', { name: 'Status' }));
    await user.click(screen.getByRole('option', { name: 'Done' }));

    expect(await screen.findByText('No tasks match this filter.')).toBeInTheDocument();
  });

  it('sorts by due date', async () => {
    const { user } = renderDashboard();
    await screen.findByText('Pay invoice');

    await user.click(screen.getByRole('combobox', { name: 'Sort by' }));
    await user.click(screen.getByRole('option', { name: 'Due date (soonest)' }));

    await waitFor(() => expect(taskTitles()).toEqual(['Pay invoice', 'Write spec', 'Build API']));
  });

  it('creates a task and refreshes the list and summary', async () => {
    const { user } = renderDashboard();
    await screen.findByText('Pay invoice');

    await user.click(screen.getByRole('button', { name: /new task/i }));
    const dialog = await screen.findByRole('dialog', { name: 'New task' });
    await user.type(within(dialog).getByLabelText(/title/i), 'Write tests');
    await user.type(within(dialog).getByLabelText(/description/i), 'Cover the login flow');
    await user.click(within(dialog).getByRole('button', { name: /create task/i }));

    expect(await screen.findByText('Write tests')).toBeInTheDocument();
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    await waitFor(() => expect(screen.getByTestId('summary-todo')).toHaveTextContent('2'));
    expect(db.all().find((t) => t.title === 'Write tests')).toMatchObject({
      description: 'Cover the login flow',
      status: 'TODO',
      dueDate: null,
    });
  });

  it('blocks submission when the title is empty', async () => {
    const { user } = renderDashboard();
    await screen.findByText('Pay invoice');

    await user.click(screen.getByRole('button', { name: /new task/i }));
    const dialog = await screen.findByRole('dialog', { name: 'New task' });
    await user.click(within(dialog).getByRole('button', { name: /create task/i }));

    expect(await within(dialog).findByText('Title is required')).toBeInTheDocument();
    expect(db.all()).toHaveLength(3);
  });

  it('shows backend fieldErrors in the task form', async () => {
    server.use(
      http.post(api('/tasks'), () =>
        HttpResponse.json(
          errorBody(400, 'Validation failed', '/api/tasks', { dueDate: 'must be a valid date' }),
          { status: 400 },
        ),
      ),
    );
    const { user } = renderDashboard();
    await screen.findByText('Pay invoice');

    await user.click(screen.getByRole('button', { name: /new task/i }));
    const dialog = await screen.findByRole('dialog', { name: 'New task' });
    await user.type(within(dialog).getByLabelText(/title/i), 'Anything');
    await user.click(within(dialog).getByRole('button', { name: /create task/i }));

    expect(await within(dialog).findByText('Validation failed')).toBeInTheDocument();
    expect(within(dialog).getByText('must be a valid date')).toBeInTheDocument();
  });

  it('edits a task', async () => {
    const { user } = renderDashboard();
    await screen.findByText('Build API');

    await user.click(screen.getByRole('button', { name: 'Edit Build API' }));
    const dialog = await screen.findByRole('dialog', { name: 'Edit task' });
    const title = within(dialog).getByLabelText(/title/i);
    expect(title).toHaveValue('Build API');
    await user.clear(title);
    await user.type(title, 'Build REST API');
    await user.click(within(dialog).getByRole('button', { name: /save changes/i }));

    expect(await screen.findByText('Build REST API')).toBeInTheDocument();
    expect(db.find(2)?.title).toBe('Build REST API');
  });

  it('asks for confirmation before deleting', async () => {
    const { user } = renderDashboard();
    await screen.findByText('Write spec');

    await user.click(screen.getByRole('button', { name: 'Delete Write spec' }));
    let confirm = await screen.findByRole('dialog', { name: 'Delete task?' });
    await user.click(within(confirm).getByRole('button', { name: 'Cancel' }));
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(db.find(1)).toBeDefined();

    await user.click(screen.getByRole('button', { name: 'Delete Write spec' }));
    confirm = await screen.findByRole('dialog', { name: 'Delete task?' });
    await user.click(within(confirm).getByRole('button', { name: 'Delete' }));

    await waitFor(() => expect(screen.queryByText('Write spec')).not.toBeInTheDocument());
    expect(db.find(1)).toBeUndefined();
  });

  it('shows an error with a retry button when the list fails to load', async () => {
    let fail = true;
    server.use(
      http.get(api('/tasks'), () =>
        fail
          ? HttpResponse.json(errorBody(500, 'Internal error', '/api/tasks'), { status: 500 })
          : HttpResponse.json([makeTask({ id: 9, title: 'Recovered' })]),
      ),
    );
    const { user } = renderDashboard();

    expect(await screen.findByText('Internal error')).toBeInTheDocument();
    fail = false;
    await user.click(screen.getByRole('button', { name: 'Retry' }));

    expect(await screen.findByText('Recovered')).toBeInTheDocument();
  });
});
