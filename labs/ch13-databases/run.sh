#!/usr/bin/env bash
# Run one or more lab SQL files inside the postgres container.
#   ./run.sh 00-unnormalized.sql            # one file
#   ./run.sh all                            # 00..07 in order
#   ./run.sh psql                           # interactive psql shell
set -euo pipefail
cd "$(dirname "$0")"
PSQL=(docker compose exec -T -e PGOPTIONS=--client-min-messages=warning postgres psql -U lab -d tasks -v ON_ERROR_STOP=1 -P pager=off)

if [[ "${1:-}" == "psql" ]]; then
  exec docker compose exec postgres psql -U lab -d tasks
fi
if [[ "${1:-}" == "all" || $# -eq 0 ]]; then
  set -- $(cd sql && ls [0-9][0-9]-*.sql)
fi
for f in "$@"; do
  f="$(basename "$f")"
  echo "################ $f ################"
  "${PSQL[@]}" -f "/sql/$f"
done
