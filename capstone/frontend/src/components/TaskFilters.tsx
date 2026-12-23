import { FormControl, InputLabel, MenuItem, Select, Stack } from '@mui/material';
import { TASK_STATUSES, type TaskSort, type TaskStatus } from '../types';
import { SORT_OPTIONS, STATUS_LABELS } from '../utils/taskFormat';

export type StatusFilter = TaskStatus | 'ALL';

interface TaskFiltersProps {
  status: StatusFilter;
  sort: TaskSort;
  onStatusChange: (status: StatusFilter) => void;
  onSortChange: (sort: TaskSort) => void;
}

export function TaskFilters({ status, sort, onStatusChange, onSortChange }: TaskFiltersProps) {
  return (
    <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2}>
      <FormControl size="small" sx={{ minWidth: 180 }}>
        <InputLabel id="status-filter-label">Status</InputLabel>
        <Select
          labelId="status-filter-label"
          id="status-filter"
          label="Status"
          value={status}
          onChange={(e) => onStatusChange(e.target.value as StatusFilter)}
        >
          <MenuItem value="ALL">All statuses</MenuItem>
          {TASK_STATUSES.map((s) => (
            <MenuItem key={s} value={s}>
              {STATUS_LABELS[s]}
            </MenuItem>
          ))}
        </Select>
      </FormControl>
      <FormControl size="small" sx={{ minWidth: 200 }}>
        <InputLabel id="sort-label">Sort by</InputLabel>
        <Select
          labelId="sort-label"
          id="sort"
          label="Sort by"
          value={sort}
          onChange={(e) => onSortChange(e.target.value as TaskSort)}
        >
          {SORT_OPTIONS.map((o) => (
            <MenuItem key={o.value} value={o.value}>
              {o.label}
            </MenuItem>
          ))}
        </Select>
      </FormControl>
    </Stack>
  );
}
