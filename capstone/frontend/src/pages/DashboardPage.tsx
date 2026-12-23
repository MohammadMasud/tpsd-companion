import { useState } from 'react';
import { Alert, Box, Button, Snackbar, Stack, Typography } from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import { ConfirmDialog } from '../components/ConfirmDialog';
import { ErrorAlert } from '../components/ErrorAlert';
import { SummaryCards } from '../components/SummaryCards';
import { TaskFilters, type StatusFilter } from '../components/TaskFilters';
import { TaskFormDialog } from '../components/TaskFormDialog';
import { TaskList } from '../components/TaskList';
import { useTaskSummary } from '../hooks/useTaskSummary';
import { useTasks } from '../hooks/useTasks';
import { useAuth } from '../hooks/useAuth';
import { taskService } from '../services/taskService';
import { toApiError } from '../services/apiError';
import type { Task, TaskSort } from '../types';

type FormState = { open: false } | { open: true; task?: Task };

export function DashboardPage() {
  const { username } = useAuth();
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('ALL');
  const [sort, setSort] = useState<TaskSort>('createdAt,desc');

  const tasks = useTasks(statusFilter === 'ALL' ? undefined : statusFilter, sort);
  const summary = useTaskSummary();

  const [form, setForm] = useState<FormState>({ open: false });
  const [toDelete, setToDelete] = useState<Task | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [notice, setNotice] = useState<{ severity: 'success' | 'error'; text: string } | null>(
    null,
  );

  const refresh = () => Promise.all([tasks.reload(), summary.reload()]);

  const openForm = (task?: Task) => setForm({ open: true, task });

  const handleSaved = (saved: Task) => {
    const wasEdit = form.open && form.task !== undefined;
    setForm({ open: false });
    setNotice({ severity: 'success', text: wasEdit ? 'Task updated' : `Created "${saved.title}"` });
    void refresh();
  };

  const confirmDelete = async () => {
    if (!toDelete) return;
    setDeleting(true);
    try {
      await taskService.remove(toDelete.id);
      setNotice({ severity: 'success', text: 'Task deleted' });
      void refresh();
    } catch (err) {
      setNotice({ severity: 'error', text: toApiError(err, 'Could not delete the task.').message });
    } finally {
      setDeleting(false);
      setToDelete(null);
    }
  };

  const emptyMessage =
    statusFilter === 'ALL'
      ? 'No tasks yet. Create your first task to get started.'
      : 'No tasks match this filter.';

  return (
    <Stack spacing={3}>
      <Box
        sx={{
          display: 'flex',
          flexDirection: { xs: 'column', sm: 'row' },
          alignItems: { xs: 'stretch', sm: 'center' },
          justifyContent: 'space-between',
          gap: 2,
        }}
      >
        <Box>
          <Typography variant="h4" component="h1">
            My tasks
          </Typography>
          {username && <Typography color="text.secondary">Welcome back, {username}.</Typography>}
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={() => openForm()}>
          New task
        </Button>
      </Box>

      <ErrorAlert error={summary.error} onRetry={() => void summary.reload()} />
      <SummaryCards summary={summary.data} loading={summary.loading} />

      <Stack spacing={2} component="section" aria-label="Task list">
        <TaskFilters
          status={statusFilter}
          sort={sort}
          onStatusChange={setStatusFilter}
          onSortChange={setSort}
        />
        <ErrorAlert error={tasks.error} onRetry={() => void tasks.reload()} />
        {!tasks.error && (
          <TaskList
            tasks={tasks.data ?? []}
            loading={tasks.loading}
            emptyMessage={emptyMessage}
            onEdit={openForm}
            onDelete={setToDelete}
          />
        )}
      </Stack>

      {/* Mounted only while open, so every open starts with fresh form state. */}
      {form.open && (
        <TaskFormDialog
          open
          task={form.task}
          onClose={() => setForm({ open: false })}
          onSaved={handleSaved}
        />
      )}

      <ConfirmDialog
        open={toDelete !== null}
        title="Delete task?"
        message={toDelete ? `"${toDelete.title}" will be permanently deleted.` : ''}
        confirmLabel="Delete"
        busy={deleting}
        onConfirm={() => void confirmDelete()}
        onCancel={() => setToDelete(null)}
      />

      {notice && (
        <Snackbar
          open
          autoHideDuration={4000}
          onClose={() => setNotice(null)}
          anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}
        >
          <Alert severity={notice.severity} variant="filled" onClose={() => setNotice(null)}>
            {notice.text}
          </Alert>
        </Snackbar>
      )}
    </Stack>
  );
}
