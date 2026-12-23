#!/usr/bin/env bash
# Lab 13 / MongoDB part 2: BASE and CAP on a real 3-node replica set.
# Book: Chapter 13 "BASE" (Basically Available, Soft state, Eventually
# consistent) and "CAP" (a distributed system cannot guarantee Consistency,
# Availability and Partition tolerance all at once).
#
#   rs1  primary
#   rs2  normal secondary
#   rs3  DELAYED secondary (10 s behind, hidden) - makes "eventual" visible
#
# Usage (from labs/ch13-databases):  ./mongo/rs-demo.sh
# Clean up:                          docker compose --profile replica down -v
set -euo pipefail
cd "$(dirname "$0")/.."

DC=(docker compose --profile replica)
sh_on() { local node="$1"; shift; "${DC[@]}" exec -T "$node" mongosh --quiet --eval "$*"; }

echo "### Starting rs1, rs2, rs3"
"${DC[@]}" up -d rs1 rs2 rs3 >/dev/null
for n in rs1 rs2 rs3; do
  until sh_on "$n" "db.adminCommand('ping').ok" >/dev/null 2>&1; do sleep 1; done
done

echo "### Initiating replica set rs0 (idempotent)"
sh_on rs1 '
try { rs.status(); print("already initiated"); }
catch (e) {
  rs.initiate({ _id: "rs0", members: [
    { _id: 0, host: "rs1:27017", priority: 2 },
    { _id: 1, host: "rs2:27017", priority: 1 },
    { _id: 2, host: "rs3:27017", priority: 0, hidden: true, secondaryDelaySecs: 10 },
  ]});
  print("initiated");
}'
until [[ "$(sh_on rs1 'db.hello().isWritablePrimary' 2>/dev/null)" == "true" ]]; do sleep 1; done
until [[ "$(sh_on rs1 'rs.status().members.filter(m => m.stateStr === "SECONDARY").length' 2>/dev/null)" == "2" ]]; do sleep 1; done
sh_on rs1 'rs.status().members.forEach(m => print(`  ${m.name}  ${m.stateStr}`))'

STAMP="$(date +%s)"
echo
echo "### 1) BASE / eventual consistency"
echo "Write task-$STAMP to the PRIMARY with writeConcern w:1 (acknowledged by the primary only)"
sh_on rs1 "db.getSiblingDB('tpsd').tasks.insertOne({_id: 'task-$STAMP', title: 'Eventually visible', status: 'TODO'}, {writeConcern: {w: 1}}); print('  written')"
read_on() {
  sh_on "$1" "db.getMongo().setReadPref('secondaryPreferred'); const d = db.getSiblingDB('tpsd').tasks.findOne({_id: 'task-$STAMP'}); print(d ? 'FOUND' : 'not found (stale)')"
}
sleep 1
echo "  read on rs2 (normal secondary) : $(read_on rs2)"
echo "  read on rs3 (delayed secondary): $(read_on rs3)   <- soft state: nodes disagree"
echo "  ...waiting 12 s for replication to catch up..."
sleep 12
echo "  read on rs3 (delayed secondary): $(read_on rs3)   <- eventually consistent"

echo
echo "### 2) CAP: simulate a network partition by PAUSING rs2"
"${DC[@]}" pause rs2 >/dev/null
echo "Only rs1 (primary) and rs3 (10 s behind) are reachable."
echo "a) Prefer CONSISTENCY: w:'majority' with a 3 s timeout"
sh_on rs1 "
try {
  db.getSiblingDB('tpsd').tasks.insertOne({_id: 'maj-$STAMP', title: 'needs a majority'},
    {writeConcern: {w: 'majority', wtimeout: 3000}});
  print('  acknowledged by a majority');
} catch (e) {
  print('  NOT acknowledged by a majority in time: ' + (e.codeName || e.message));
  print('  (the write exists on the primary but is not durable cluster-wide; the client must treat it as uncertain)');
}"
echo "b) Prefer AVAILABILITY: w:1 succeeds immediately even though replicas are behind"
sh_on rs1 "db.getSiblingDB('tpsd').tasks.insertOne({_id: 'one-$STAMP', title: 'fast but risky'}, {writeConcern: {w: 1}}); print('  acknowledged by the primary only')"
"${DC[@]}" unpause rs2 >/dev/null
echo "rs2 unpaused - it catches up from the oplog (eventual consistency again)."

echo
echo "Done. Explore with:  docker compose --profile replica exec rs1 mongosh"
echo "Clean up with:       docker compose --profile replica down -v"
