import { Box, Chip, IconButton, ListItem, Stack, Tooltip, Typography } from '@mui/material';
import DeleteOutlineIcon from '@mui/icons-material/DeleteOutline';
import EditOutlinedIcon from '@mui/icons-material/EditOutlined';
import EventIcon from '@mui/icons-material/Event';
import type { Task } from '../types';
import { STATUS_COLORS, STATUS_LABELS, formatDueDate } from '../utils/taskFormat';

interface TaskItemProps {
  task: Task;
  onEdit: (task: Task) => void;
  onDelete: (task: Task) => void;
}

export function TaskItem({ task, onEdit, onDelete }: TaskItemProps) {
  return (
    <ListItem
      divider
      data-testid={`task-${task.id}`}
      data-overdue={task.overdue || undefined}
      sx={{
        alignItems: 'flex-start',
        gap: 2,
        py: 2,
        // Overdue tasks get a red accent bar and tinted background (FR-7).
        borderLeft: 4,
        borderLeftColor: task.overdue ? 'error.main' : 'transparent',
        bgcolor: task.overdue ? 'rgba(211, 47, 47, 0.06)' : undefined,
      }}
    >
      <Box sx={{ flexGrow: 1, minWidth: 0 }}>
        <Typography
          variant="subtitle1"
          component="h3"
          sx={{
            fontWeight: 500,
            wordBreak: 'break-word',
            textDecoration: task.status === 'DONE' ? 'line-through' : undefined,
            color: task.status === 'DONE' ? 'text.secondary' : undefined,
          }}
        >
          {task.title}
        </Typography>
        {task.description && (
          <Typography
            variant="body2"
            color="text.secondary"
            sx={{ mt: 0.5, whiteSpace: 'pre-line', wordBreak: 'break-word' }}
          >
            {task.description}
          </Typography>
        )}
        <Stack direction="row" spacing={1} sx={{ mt: 1, flexWrap: 'wrap', rowGap: 1 }}>
          <Chip
            size="small"
            label={STATUS_LABELS[task.status]}
            color={STATUS_COLORS[task.status]}
          />
          {task.dueDate && (
            <Chip
              size="small"
              variant="outlined"
              icon={<EventIcon />}
              label={`Due ${formatDueDate(task.dueDate)}`}
              color={task.overdue ? 'error' : 'default'}
            />
          )}
          {task.overdue && <Chip size="small" label="Overdue" color="error" />}
        </Stack>
      </Box>
      <Stack direction="row" spacing={0.5} sx={{ flexShrink: 0 }}>
        <Tooltip title="Edit">
          <IconButton aria-label={`Edit ${task.title}`} onClick={() => onEdit(task)}>
            <EditOutlinedIcon />
          </IconButton>
        </Tooltip>
        <Tooltip title="Delete">
          <IconButton aria-label={`Delete ${task.title}`} onClick={() => onDelete(task)}>
            <DeleteOutlineIcon />
          </IconButton>
        </Tooltip>
      </Stack>
    </ListItem>
  );
}
