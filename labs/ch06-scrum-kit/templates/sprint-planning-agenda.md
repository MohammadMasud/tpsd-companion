# Sprint planning agenda (time-box: about 4 hours for a 2-week sprint)

> Book: Chapter 5, "Do the right Sprint planning", and Chapter 6, "Sprint Planning". The first goal is
> the sprint backlog; the more important goal is to break every story into tasks. 80-90% of the tasks
> should exist when planning ends, and new tasks found during the sprint should stay under 20%.

**Attendees:** Product Owner, Scrum Master, all Developers
**Inputs:** ranked product backlog (stories meeting the DoR), last sprints' velocity, team availability

| Time | Step | Output |
|---|---|---|
| 0:00 | **Sprint goal.** The PO proposes the goal and the top stories. | A one-sentence sprint goal |
| 0:15 | **Capacity.** Use the rolling-average velocity, adjusted for holidays. `python -m scrumkit velocity examples/velocity_history.csv` | Capacity in points |
| 0:30 | **Select stories.** Pull ready stories in rank order until capacity is used. `python -m scrumkit plan templates/product-backlog.csv --velocity examples/velocity_history.csv` | Draft sprint backlog |
| 1:00 | **Last questions to the PO.** Clarify acceptance criteria. Anything unclear goes back to the backlog. | Clarified stories |
| 1:30 | **Break into tasks.** The whole team creates tasks for every story (by layer, technology or component), each 8 hours or less. | Task board full of "Not Started" tasks |
| 3:15 | **Sanity check.** Do the task hours fit the team's available hours? `python -m scrumkit tasks <tasks.csv>` | Adjusted scope |
| 3:45 | **Commit.** The Developers own the sprint backlog from now on. | Committed sprint backlog |

**Warning signs (book):** the task board is not full of new tasks at the end of planning, which means
stories are not groomed enough or the team does not know what to do with them.
