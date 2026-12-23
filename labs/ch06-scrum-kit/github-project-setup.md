# Set up a GitHub Projects board for the capstone with the `gh` CLI

This guide turns `templates/product-backlog.csv` into a GitHub Projects (v2) board for the Task Manager:
one issue per backlog item, story points and priority as fields, and the issue forms from
`templates/github/ISSUE_TEMPLATE/`.

> The commands are **shown, not run**. Read each one before you paste it. Run them in **your own**
> repository (for example your fork of the capstone), not in this companion repo. Replace `OWNER/REPO`.

Book link: Chapter 5, "Use visuals everywhere and anywhere" (burn-down and Kanban dashboard), and
Chapter 6, "Product Backlog" (a ranked list owned by the PO; nothing is worked on unless it is in the backlog).

## 0. Prerequisites

```bash
gh --version                      # GitHub CLI 2.40 or later
gh auth login                     # if you are not signed in
gh auth refresh -s project        # Projects need the 'project' scope
export REPO=OWNER/REPO            # your repository
export OWNER=@me                  # or an organisation login
```

## 1. Copy the issue forms into your repository

```bash
mkdir -p .github/ISSUE_TEMPLATE
cp labs/ch06-scrum-kit/templates/github/ISSUE_TEMPLATE/*.yml .github/ISSUE_TEMPLATE/
git add .github/ISSUE_TEMPLATE && git commit -m "Add user story, task and impediment issue forms"
git push
```

## 2. Create labels

```bash
gh label create user-story --repo "$REPO" --color 1D76DB --description "Product backlog item (user story)"
gh label create tech-story --repo "$REPO" --color 5319E7 --description "Technical story for an NFR"
gh label create epic       --repo "$REPO" --color 0E8A16 --description "Too big for one sprint: split it"
gh label create task       --repo "$REPO" --color FBCA04 --description "Task of 8 hours or less"
gh label create impediment --repo "$REPO" --color D93F0B --description "Something slowing the team down"
gh label create ready      --repo "$REPO" --color C2E0C6 --description "Meets the Definition of Ready"
```

## 3. Create the project and its fields

```bash
gh project create --owner "$OWNER" --title "Task Manager"
gh project list --owner "$OWNER"                     # note the project NUMBER, e.g. 3
export PROJECT=3

gh project field-create $PROJECT --owner "$OWNER" --name "Story Points" --data-type NUMBER
gh project field-create $PROJECT --owner "$OWNER" --name "Priority"     --data-type NUMBER
gh project field-create $PROJECT --owner "$OWNER" --name "Epic" --data-type SINGLE_SELECT \
  --single-select-options "Accounts,Tasks,Dashboard,Platform"

gh project link $PROJECT --owner "$OWNER" --repo "$REPO"   # show the project on the repo page
```

The built-in **Status** field already has `Todo`, `In Progress` and `Done`. Add a `Ready` option in the
web UI if you want the Definition of Ready on the board.

**Sprints:** the `gh` CLI cannot create an *iteration* field. In the web UI, open the project, choose
**+ New field > Iteration**, name it `Sprint`, and set a 2-week duration (the book suggests starting at the
higher end of 2-4 weeks with a new team).

**Views:** views are also created in the web UI. Make two:
1. *Board*, grouped by Status: the Kanban dashboard.
2. *Backlog*, a table sorted by Priority and filtered to `-status:Done`: the ranked product backlog.

## 4. Import the product backlog

Look up the IDs the import needs:

```bash
export PROJECT_ID=$(gh project view $PROJECT --owner "$OWNER" --format json --jq .id)
gh project field-list $PROJECT --owner "$OWNER" --format json \
  --jq '.fields[] | {name, id, options: (.options // [] | map({name, id}))}'
export POINTS_FIELD=PVTF_xxx        # id of "Story Points"
export PRIORITY_FIELD=PVTF_yyy      # id of "Priority"
```

Then create one issue per CSV row and put it on the board:

```bash
# Columns: id,title,epic,points,priority,ready,status,source
tail -n +2 labs/ch06-scrum-kit/templates/product-backlog.csv | \
while IFS=, read -r id title epic points priority ready status source; do
  case "$id" in US-*) label=user-story ;; TS-*) label=tech-story ;; EP-*) label=epic ;; esac
  extra=""; [ "$ready" = "yes" ] && extra="--label ready"
  body="Source: $source

As a user ... (rewrite with templates/user-story.md before grooming)

## Acceptance criteria
- [ ] ..."
  url=$(gh issue create --repo "$REPO" --title "$id: $title" --label "$label" $extra --body "$body")
  item=$(gh project item-add $PROJECT --owner "$OWNER" --url "$url" --format json --jq .id)
  gh project item-edit --id "$item" --project-id "$PROJECT_ID" --field-id "$POINTS_FIELD"   --number "$points"
  gh project item-edit --id "$item" --project-id "$PROJECT_ID" --field-id "$PRIORITY_FIELD" --number "$priority"
  echo "$id -> $url"
done
```

Run it once. If it stops halfway, delete the duplicates (`gh issue list --repo "$REPO" --label user-story`)
before you run it again.

## 5. Plan the first sprint from the board

```bash
# Export the board back to CSV so scrumkit can plan from it
gh project item-list $PROJECT --owner "$OWNER" --format json --limit 200 \
  --jq '.items[] | [.content.title, ."story Points", .priority] | @csv'

python -m scrumkit plan templates/product-backlog.csv --velocity examples/velocity_history.csv
```

Field names in the JSON follow the field names you created, in lower camel case (for example
`story Points` → check the output of `--format json` once and adjust the `--jq` expression).

Set the `Sprint` field on the selected items in the web UI, then break each story into tasks with the
**Task** issue form (8 hours or less each, linked to the parent story).

## 6. Keep it honest

- Only the Product Owner changes Priority (the book: the PO owns the product backlog).
- Developers **pull** tasks by assigning themselves; nobody assigns tasks to them.
- Close a story as soon as its tasks are done, so the burn-down keeps falling.
- Every day, record the remaining points in a CSV (`day,date,remaining`) and run
  `python -m scrumkit burndown <file> --days 10` before the Daily Scrum.
