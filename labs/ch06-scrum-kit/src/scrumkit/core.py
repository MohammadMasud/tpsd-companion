"""Burndown, velocity, sprint planning and task checks (Chapters 5 and 6).

Book references, summarised:

* Burn-down chart: its power is visualisation; if the line is not moving fast
  enough the team course-corrects. Close a story as soon as its tasks are done,
  so the chart falls steadily instead of dropping on the last day.
* Sprint velocity: the number one empirical data point; used in sprint and
  release planning to forecast capacity.
* Product backlog: a ranked list owned by the Product Owner; items move into the
  sprint backlog by priority. A healthy backlog holds 2-3 sprints of stories in
  the ready state (Definition of Ready).
* Tasks: created by the whole team during sprint planning. 4 hours or less is
  desirable, 4-8 hours is OK, more than 8 hours must be split. New tasks created
  during the sprint should stay under 20 %.
* User stories: if a story does not fit in a sprint, split it.
"""

from __future__ import annotations

import math
from dataclasses import dataclass, field
from statistics import mean, pstdev

from scrumkit._io import InputError, to_float

# ---------------------------------------------------------------- burndown


@dataclass
class Burndown:
    days: list[int]  # day numbers with data, starting at 0 (sprint start)
    remaining: list[float]
    sprint_days: int
    committed: float

    def ideal(self, day: float) -> float:
        return max(0.0, self.committed * (1 - day / self.sprint_days))

    @property
    def today(self) -> int:
        return self.days[-1]

    @property
    def gap(self) -> float:
        """Positive = behind the ideal line (more work left than planned)."""
        return self.remaining[-1] - self.ideal(self.today)

    @property
    def burn_rate(self) -> float:
        elapsed = self.today - self.days[0]
        return (self.remaining[0] - self.remaining[-1]) / elapsed if elapsed else 0.0

    @property
    def projected_finish_day(self) -> float | None:
        if self.remaining[-1] <= 0:
            return float(self.today)
        if self.burn_rate <= 0:
            return None
        return self.today + self.remaining[-1] / self.burn_rate

    @property
    def scope_increases(self) -> list[tuple[int, float]]:
        """Days where remaining points went up: work was added to the sprint backlog."""
        return [(d, r - p) for d, p, r in zip(self.days[1:], self.remaining, self.remaining[1:]) if r > p]

    @property
    def flat_streaks(self) -> list[tuple[int, int]]:
        """Runs of 2+ consecutive days without any burn: a sign of a blocker or unclosed stories."""
        streaks, start = [], None
        for i in range(1, len(self.remaining)):
            if self.remaining[i] >= self.remaining[i - 1] and self.remaining[i] > 0:
                start = self.days[i - 1] if start is None else start
            else:
                if start is not None and self.days[i - 1] - start >= 2:
                    streaks.append((start, self.days[i - 1]))
                start = None
        if start is not None and self.days[-1] - start >= 2:
            streaks.append((start, self.days[-1]))
        return streaks


def burndown(rows: list[dict[str, str]], sprint_days: int | None = None) -> Burndown:
    if not rows:
        raise InputError("burndown file is empty")
    pts = sorted(((int(to_float(r.get("day"), "day")), to_float(r.get("remaining"), "remaining")) for r in rows))
    days = [d for d, _ in pts]
    if len(set(days)) != len(days):
        raise InputError("burndown file has the same day twice")
    if days[0] != 0:
        raise InputError("burndown must start at day 0 with the committed points")
    sprint_days = sprint_days or days[-1]
    if sprint_days < days[-1] or sprint_days <= 0:
        raise InputError("sprint length must cover every day in the file")
    return Burndown(days, [r for _, r in pts], sprint_days, pts[0][1])


def ascii_burndown(b: Burndown, height: int = 12) -> str:
    """Plot actual (#) and ideal (.) remaining points per day as text."""
    top = max(max(b.remaining), b.committed) or 1
    width = b.sprint_days + 1
    actual = dict(zip(b.days, b.remaining))
    grid = [[" "] * width for _ in range(height + 1)]

    def row_of(value: float) -> int:
        return height - round(value / top * height)

    for d in range(width):
        grid[row_of(b.ideal(d))][d] = "."
        if d in actual:
            grid[row_of(actual[d])][d] = "#"
    label_w = len(f"{top:g}")
    lines = []
    for i, row in enumerate(grid):
        value = top * (height - i) / height
        label = f"{value:>{label_w}.0f}" if i % 3 == 0 or i == height else " " * label_w
        lines.append(f"{label} | " + "  ".join(row))
    lines.append(" " * label_w + " +-" + "---" * width)
    lines.append(" " * label_w + "   " + "".join(f"{d:<3}" for d in range(width)))
    lines.append(" " * label_w + "   day    (# actual, . ideal)")
    return "\n".join(lines)


def png_burndown(b: Burndown, out: str, title: str = "Sprint burn-down") -> None:  # pragma: no cover - optional
    plt = _pyplot()
    fig, ax = plt.subplots(figsize=(7, 4))
    ax.plot([0, b.sprint_days], [b.committed, 0], linestyle="--", color="#888", label="Ideal")
    ax.plot(b.days, b.remaining, marker="o", color="#1f4e79", linewidth=2, label="Actual")
    ax.set_xlabel("Sprint day")
    ax.set_ylabel("Story points remaining")
    ax.set_xlim(0, b.sprint_days)
    ax.set_ylim(0, max(b.remaining + [b.committed]) * 1.1)
    ax.set_title(title)
    ax.grid(alpha=0.3)
    ax.legend(frameon=False)
    fig.tight_layout()
    fig.savefig(out, dpi=120)
    plt.close(fig)


def _pyplot():  # pragma: no cover - optional
    try:
        import matplotlib

        matplotlib.use("Agg")
        import matplotlib.pyplot as plt
    except ImportError as exc:
        raise InputError("PNG charts need matplotlib: pip install -e '.[chart]'") from exc
    return plt


# ---------------------------------------------------------------- velocity


@dataclass
class SprintRecord:
    sprint: str
    committed: float | None
    completed: float


@dataclass
class VelocityReport:
    sprints: list[SprintRecord]
    window: int

    @property
    def completed(self) -> list[float]:
        return [s.completed for s in self.sprints]

    def rolling(self) -> list[float | None]:
        out: list[float | None] = []
        for i in range(len(self.sprints)):
            if i + 1 < self.window:
                out.append(None)
            else:
                out.append(mean(self.completed[i + 1 - self.window : i + 1]))
        return out

    @property
    def recent(self) -> list[float]:
        return self.completed[-self.window :]

    @property
    def forecast(self) -> float:
        return mean(self.recent)

    @property
    def cv(self) -> float:
        """Coefficient of variation of the recent window: lower = more predictable."""
        m = mean(self.recent)
        return pstdev(self.recent) / m if m else 0.0

    @property
    def stability(self) -> str:
        if len(self.recent) < 3:
            return "too little data (need 3+ sprints)"
        if self.cv <= 0.10:
            return "stable"
        if self.cv <= 0.20:
            return "fairly stable"
        return "unstable: investigate before using it for forecasts"

    def say_do(self, s: SprintRecord) -> float | None:
        return None if not s.committed else s.completed / s.committed


def velocity(rows: list[dict[str, str]], window: int = 3) -> VelocityReport:
    if window < 1:
        raise InputError("window must be at least 1")
    sprints = []
    for r in rows:
        completed = r.get("completed") or r.get("points")
        if completed in (None, ""):
            raise InputError("velocity file needs a 'completed' (or 'points') column")
        committed = r.get("committed")
        sprints.append(SprintRecord(r.get("sprint", str(len(sprints) + 1)),
                                    to_float(committed, "committed") if committed else None,
                                    to_float(completed, "completed")))
    if not sprints:
        raise InputError("velocity file is empty")
    return VelocityReport(sprints, min(window, len(sprints)))


def png_velocity(v: VelocityReport, out: str) -> None:  # pragma: no cover - optional
    plt = _pyplot()
    labels = [s.sprint for s in v.sprints]
    fig, ax = plt.subplots(figsize=(7, 4))
    ax.bar(labels, v.completed, color="#6b8fb3", label="Completed")
    if all(s.committed is not None for s in v.sprints):
        ax.plot(labels, [s.committed for s in v.sprints], marker="_", markersize=18, linestyle="none",
                color="#b36b00", label="Committed")
    roll = v.rolling()
    ax.plot([lab for lab, r in zip(labels, roll) if r is not None], [r for r in roll if r is not None],
            color="#1f4e79", linewidth=2, label=f"Rolling average ({v.window})")
    ax.set_xlabel("Sprint")
    ax.set_ylabel("Story points")
    ax.set_title("Sprint velocity")
    ax.legend(frameon=False)
    fig.tight_layout()
    fig.savefig(out, dpi=120)
    plt.close(fig)


# -------------------------------------------------------------------- plan

READY_VALUES = {"yes", "y", "true", "1", "ready"}


@dataclass
class Story:
    id: str
    title: str
    points: float
    priority: int
    ready: bool
    status: str = ""


@dataclass
class SprintPlan:
    capacity: float
    selected: list[Story] = field(default_factory=list)
    skipped_too_big: list[Story] = field(default_factory=list)
    not_ready: list[Story] = field(default_factory=list)
    left_in_backlog: list[Story] = field(default_factory=list)
    split_candidates: list[Story] = field(default_factory=list)
    ready_points: float = 0.0

    @property
    def planned_points(self) -> float:
        return sum(s.points for s in self.selected)

    @property
    def ready_sprints(self) -> float:
        return self.ready_points / self.capacity if self.capacity else 0.0


def parse_backlog(rows: list[dict[str, str]]) -> list[Story]:
    stories = []
    for r in rows:
        sid = r.get("id", "")
        if not sid:
            raise InputError("backlog: every row needs an 'id'")
        stories.append(Story(
            id=sid,
            title=r.get("title", ""),
            points=to_float(r.get("points"), f"{sid} points"),
            priority=int(to_float(r.get("priority"), f"{sid} priority")),
            ready=r.get("ready", "").lower() in READY_VALUES,
            status=r.get("status", "").lower(),
        ))
    return stories


def plan_sprint(stories: list[Story], capacity: float, fill: bool = False, split_over: float = 8) -> SprintPlan:
    """Pull ready stories in priority order until the capacity is used.

    By default the plan respects the ranking strictly: it stops at the first ready
    story that does not fit (the book: items progress into the sprint backlog by
    priority). With ``fill=True`` it skips that story and keeps looking for
    smaller, lower-priority ones that still fit.
    """
    if capacity <= 0:
        raise InputError("capacity must be positive")
    plan = SprintPlan(capacity=capacity)
    open_stories = sorted((s for s in stories if s.status not in {"done", "closed"}), key=lambda s: (s.priority, s.id))
    plan.ready_points = sum(s.points for s in open_stories if s.ready)
    left = capacity
    stopped = False
    for s in open_stories:
        if s.points > split_over or s.points > capacity:
            plan.split_candidates.append(s)
        if not s.ready:
            plan.not_ready.append(s)
            continue
        if not stopped and s.points <= left:
            plan.selected.append(s)
            left -= s.points
        elif not stopped and fill:
            plan.skipped_too_big.append(s)
        else:
            if not stopped:
                plan.skipped_too_big.append(s)
            stopped = True
            plan.left_in_backlog.append(s)
    return plan


# ------------------------------------------------------------------- tasks


@dataclass
class TaskReport:
    tasks: list[dict[str, str]]
    sizes: dict[str, list[str]]  # band -> task names
    unplanned_ratio: float
    hours_by_story: dict[str, float]

    @property
    def unplanned_ok(self) -> bool:
        return self.unplanned_ratio <= 0.20


def size_band(hours: float) -> str:
    if hours <= 4:
        return "desirable (<= 4 h)"
    if hours <= 8:
        return "ok (4-8 h)"
    return "split (> 8 h)"


def check_tasks(rows: list[dict[str, str]]) -> TaskReport:
    if not rows:
        raise InputError("tasks file is empty")
    sizes: dict[str, list[str]] = {"desirable (<= 4 h)": [], "ok (4-8 h)": [], "split (> 8 h)": []}
    by_story: dict[str, float] = {}
    unplanned = 0
    for r in rows:
        name = f"{r.get('story', '?')}: {r.get('task', '?')}"
        hours = to_float(r.get("hours"), f"{name} hours")
        sizes[size_band(hours)].append(name)
        by_story[r.get("story", "?")] = by_story.get(r.get("story", "?"), 0) + hours
        if r.get("added_during_sprint", "").lower() in READY_VALUES:
            unplanned += 1
    return TaskReport(rows, sizes, unplanned / len(rows), by_story)


def sprints_needed(points: float, velocity_value: float) -> int:
    return math.ceil(points / velocity_value - 1e-9)
