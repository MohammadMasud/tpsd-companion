import { Box, LinearProgress, List, Paper, Typography } from '@mui/material';
import type { Task } from '../types';
import { TaskItem } from './TaskItem';

interface TaskListProps {
  tasks: Task[];
  loading: boolean;
  emptyMessage: string;
  onEdit: (task: Task) => void;
  onDelete: (task: Task) => void;
}

export function TaskList({ tasks, loading, emptyMessage, onEdit, onDelete }: TaskListProps) {
  return (
    <Paper variant="outlined" sx={{ position: 'relative', overflow: 'hidden' }}>
      {/* Keep the previous list visible while a new filter loads. */}
      {loading && (
        <LinearProgress
          aria-label="Loading tasks"
          sx={{ position: 'absolute', top: 0, left: 0, right: 0 }}
        />
      )}
      {tasks.length === 0 && !loading ? (
        <Box sx={{ p: 4, textAlign: 'center' }}>
          <Typography color="text.secondary">{emptyMessage}</Typography>
        </Box>
      ) : (
        <List disablePadding aria-label="Tasks" aria-busy={loading}>
          {tasks.map((task) => (
            <TaskItem key={task.id} task={task} onEdit={onEdit} onDelete={onDelete} />
          ))}
        </List>
      )}
    </Paper>
  );
}
