import { useState, type ChangeEvent, type FormEvent } from 'react';
import {
  Alert,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  Stack,
  TextField,
  useMediaQuery,
  useTheme,
} from '@mui/material';
import { taskService } from '../services/taskService';
import { toApiError } from '../services/apiError';
import { TASK_STATUSES, type Task, type TaskRequest, type TaskStatus } from '../types';
import { STATUS_LABELS } from '../utils/taskFormat';
import {
  LIMITS,
  hasErrors,
  validateTask,
  type FieldErrors,
  type TaskFormInput,
} from '../utils/validation';

interface TaskFormDialogProps {
  open: boolean;
  /** The task to edit, or undefined to create a new one. */
  task?: Task;
  onClose: () => void;
  onSaved: (task: Task) => void;
}

function toFormInput(task?: Task): TaskFormInput {
  return {
    title: task?.title ?? '',
    description: task?.description ?? '',
    status: task?.status ?? 'TODO',
    dueDate: task?.dueDate ?? '',
  };
}

function toRequest(input: TaskFormInput): TaskRequest {
  return {
    title: input.title.trim(),
    description: input.description.trim() || null,
    status: input.status,
    dueDate: input.dueDate || null,
  };
}

/**
 * Create/edit form. Field state is initialised from `task` on mount, so the
 * parent mounts the dialog only while it is open.
 */
export function TaskFormDialog({ open, task, onClose, onSaved }: TaskFormDialogProps) {
  const theme = useTheme();
  const fullScreen = useMediaQuery(theme.breakpoints.down('sm'));
  const isEdit = task !== undefined;

  const [values, setValues] = useState<TaskFormInput>(() => toFormInput(task));
  const [errors, setErrors] = useState<FieldErrors<keyof TaskFormInput>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleChange =
    (field: keyof TaskFormInput) =>
    (event: ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => {
      const value = event.target.value;
      setValues((prev) => ({ ...prev, [field]: value }));
      // Clear a field's error as soon as the user edits it.
      setErrors((prev) => ({ ...prev, [field]: undefined }));
    };

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    const validation = validateTask(values);
    setErrors(validation);
    setFormError(null);
    if (hasErrors(validation)) return;

    setSubmitting(true);
    try {
      const body = toRequest(values);
      const saved = isEdit
        ? await taskService.update(task.id, body)
        : await taskService.create(body);
      onSaved(saved);
    } catch (err) {
      const apiError = toApiError(err, 'Could not save the task.');
      setFormError(apiError.message);
      setErrors(apiError.fieldErrors as FieldErrors<keyof TaskFormInput>);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Dialog
      open={open}
      onClose={submitting ? undefined : onClose}
      fullScreen={fullScreen}
      fullWidth
      maxWidth="sm"
      aria-labelledby="task-form-title"
    >
      <form onSubmit={handleSubmit} noValidate>
        <DialogTitle id="task-form-title">{isEdit ? 'Edit task' : 'New task'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ pt: 1 }}>
            {formError && <Alert severity="error">{formError}</Alert>}
            <TextField
              label="Title"
              value={values.title}
              onChange={handleChange('title')}
              error={Boolean(errors.title)}
              helperText={errors.title ?? `${values.title.length}/${LIMITS.titleMax}`}
              required
              autoFocus
              fullWidth
              slotProps={{ htmlInput: { maxLength: LIMITS.titleMax } }}
            />
            <TextField
              label="Description"
              value={values.description}
              onChange={handleChange('description')}
              error={Boolean(errors.description)}
              helperText={
                errors.description ?? `${values.description.length}/${LIMITS.descriptionMax}`
              }
              multiline
              minRows={3}
              fullWidth
              slotProps={{ htmlInput: { maxLength: LIMITS.descriptionMax } }}
            />
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
              <TextField
                select
                label="Status"
                value={values.status}
                onChange={(e) =>
                  setValues((prev) => ({ ...prev, status: e.target.value as TaskStatus }))
                }
                error={Boolean(errors.status)}
                helperText={errors.status}
                fullWidth
              >
                {TASK_STATUSES.map((s) => (
                  <MenuItem key={s} value={s}>
                    {STATUS_LABELS[s]}
                  </MenuItem>
                ))}
              </TextField>
              <TextField
                label="Due date"
                type="date"
                value={values.dueDate}
                onChange={handleChange('dueDate')}
                error={Boolean(errors.dueDate)}
                helperText={errors.dueDate}
                fullWidth
                slotProps={{ inputLabel: { shrink: true } }}
              />
            </Stack>
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={onClose} disabled={submitting}>
            Cancel
          </Button>
          <Button
            type="submit"
            variant="contained"
            disabled={submitting}
            startIcon={submitting ? <CircularProgress size={16} color="inherit" /> : undefined}
          >
            {isEdit ? 'Save changes' : 'Create task'}
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
