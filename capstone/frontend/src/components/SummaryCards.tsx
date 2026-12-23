import { Box, Card, CardContent, Skeleton, Typography } from '@mui/material';
import type { TaskSummary } from '../types';

const CARDS: { key: keyof TaskSummary; label: string; color: string }[] = [
  { key: 'todo', label: 'To do', color: 'text.primary' },
  { key: 'inProgress', label: 'In progress', color: 'info.main' },
  { key: 'done', label: 'Done', color: 'success.main' },
  { key: 'overdue', label: 'Overdue', color: 'error.main' },
];

interface SummaryCardsProps {
  summary: TaskSummary | undefined;
  loading: boolean;
}

export function SummaryCards({ summary, loading }: SummaryCardsProps) {
  return (
    <Box
      component="section"
      aria-label="Task summary"
      sx={{
        display: 'grid',
        gap: 2,
        gridTemplateColumns: { xs: 'repeat(2, 1fr)', md: 'repeat(4, 1fr)' },
      }}
    >
      {CARDS.map(({ key, label, color }) => (
        <Card key={key} variant="outlined">
          <CardContent>
            <Typography variant="overline" color="text.secondary" id={`summary-${key}`}>
              {label}
            </Typography>
            {loading && !summary ? (
              <Skeleton variant="text" width={48} height={48} />
            ) : (
              <Typography
                variant="h4"
                component="p"
                sx={{ color }}
                aria-labelledby={`summary-${key}`}
                data-testid={`summary-${key}`}
              >
                {summary?.[key] ?? '–'}
              </Typography>
            )}
          </CardContent>
        </Card>
      ))}
    </Box>
  );
}
