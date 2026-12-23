# Release notes: Task Manager v1.1.0 (2026-03-12)

> Write for **users** first and engineers second. Keep the requirement IDs for traceability (Chapter 17: requirements should be traceable "from the inception to the operationalization"). You can generate a draft from Conventional Commits, but always edit it by hand.

## Highlights
- **Overdue tasks stand out.** Tasks past their due date that aren't done now show a red badge, and the dashboard counts them. *(FR-7)*
- **Sort by due date.** Your most urgent tasks come first. *(FR-4)*

## Improvements
- The task list loads about 40% faster for accounts with many tasks.

## Fixes
- Tasks due **today** are no longer shown as overdue. *(#42)*
- Creating a task with a blank title now shows a clear error. *(FR-3)*

## Security
- Dependencies updated to fix CVE-XXXX-YYYY (moderate). No action needed.

## Breaking changes / action required
- *None.* (If there are any: what changes, who is affected, what they must do, and by when.)

## Known issues
- Sorting by due date puts tasks **without** a due date last. This is intentional, and feedback is welcome.

## For developers
- API: `GET /api/tasks?sort=dueDate,asc` is now supported (see `capstone/specs/02-openapi.yaml`)
- DB migration `V3__task_due_date_index.sql` adds an index. It is backward compatible
- Full changelog: `v1.0.0...v1.1.0`

*Thanks to everyone who reported issues and reviewed code, including AI-assisted contributions reviewed by humans.*
