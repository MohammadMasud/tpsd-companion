// Lab 13 / MongoDB part 1: modeling the same Task Manager data as documents.
// Book: Chapter 13 "NoSQL Database Concept" and Chapter 14 "MongoDB" ("a
// document database with the scalability and flexibility that you want with
// the querying and indexing").
// Run: docker compose exec -T mongo mongosh --quiet /mongo/01-document-model.js
db = db.getSiblingDB("tpsd");
db.dropDatabase();
const today = new Date("2026-02-15");
const section = (s) => print(`\n=== ${s}`);

// ---------------------------------------------------------------------------
// Model A: EMBED everything in the user document (a "document per aggregate").
// ---------------------------------------------------------------------------
db.users_embedded.insertMany([
  { _id: "alice", email: "alice@example.com",
    tasks: [
      { title: "Design login page", status: "DONE", dueDate: new Date("2026-01-10"), tags: ["ui", "auth"],
        project: { code: "WEB", name: "Web App" } },
      { title: "Dashboard counts", status: "TODO", dueDate: new Date("2026-02-01"), tags: ["ui"],
        project: { code: "WEB", name: "Web App" } },
    ] },
  { _id: "bob", email: "bob@example.com",
    tasks: [
      { title: "Implement JWT filter", status: "IN_PROGRESS", dueDate: new Date("2026-01-20"),
        tags: ["auth", "security", "backend"], project: { code: "API", name: "Backend API" } },
    ] },
]);
section("Model A (embedded): one read returns the user AND all their tasks - no joins");
printjson(db.users_embedded.findOne({ _id: "alice" }, { email: 1, "tasks.title": 1, "tasks.status": 1 }));
print("Trade-offs: unbounded arrays grow toward the 16 MB document limit; every task edit rewrites");
print("the user document; 'all overdue tasks across users' needs $unwind. Good for small, bounded children.");

// ---------------------------------------------------------------------------
// Model B: REFERENCE - a tasks collection with userId (closest to the capstone).
// Tags (bounded) and a project snapshot stay embedded: deliberate denormalization.
// ---------------------------------------------------------------------------
db.createCollection("tasks", {
  validator: { $jsonSchema: {                       // schema-on-write, if you want it
    bsonType: "object",
    required: ["userId", "title", "status", "createdAt"],
    properties: {
      userId: { bsonType: "string" },
      title:  { bsonType: "string", minLength: 1, maxLength: 120 },
      description: { bsonType: "string", maxLength: 2000 },
      status: { enum: ["TODO", "IN_PROGRESS", "DONE"] },
      dueDate: { bsonType: "date" },
      tags: { bsonType: "array", maxItems: 20, items: { bsonType: "string" } },
    },
  } },
  validationAction: "error",
});
db.users.insertMany([
  { _id: "alice", email: "alice@example.com" },
  { _id: "bob", email: "bob@example.com" },
  { _id: "chen", email: "chen@example.com" },
]);
db.tasks.insertMany([
  { userId: "alice", title: "Design login page", status: "DONE", dueDate: new Date("2026-01-10"),
    tags: ["ui", "auth"], project: { code: "WEB", name: "Web App" }, createdAt: new Date("2026-01-02") },
  { userId: "alice", title: "Dashboard counts", status: "TODO", dueDate: new Date("2026-02-01"),
    tags: ["ui"], project: { code: "WEB", name: "Web App" }, createdAt: new Date("2026-01-03") },
  { userId: "alice", title: "Overdue highlight", status: "IN_PROGRESS", dueDate: new Date("2026-03-01"),
    tags: ["ui"], project: { code: "WEB", name: "Web App" }, createdAt: new Date("2026-01-04") },
  { userId: "bob", title: "Implement JWT filter", status: "IN_PROGRESS", dueDate: new Date("2026-01-20"),
    tags: ["auth", "security", "backend"], project: { code: "API", name: "Backend API" },
    createdAt: new Date("2026-01-02") },
  { userId: "bob", title: "Task list endpoint", status: "TODO", dueDate: new Date("2026-01-25"),
    tags: ["backend"], project: { code: "API", name: "Backend API" }, createdAt: new Date("2026-01-05") },
]);

section("Schema validation rejects bad data (like the SQL CHECK constraint)");
try {
  db.tasks.insertOne({ userId: "bob", title: "Hack", status: "HACKED", createdAt: new Date() });
  print("UNEXPECTED: invalid document was accepted");
} catch (e) {
  // code 121 = DocumentValidationFailure
  print(`rejected (code ${e.code}): ${String(e.message).split("\n")[0]}`);
}

section("Query by array element - no task_tag join table needed");
db.tasks.find({ tags: "auth" }, { _id: 0, title: 1, tags: 1 }).forEach(printjson);

section("Index for GET /api/tasks?status=TODO&sort=dueDate,asc  (equality, sort -> ESR rule)");
db.tasks.createIndex({ userId: 1, status: 1, dueDate: 1 });
const plan = db.tasks.find({ userId: "bob", status: "TODO" }).sort({ dueDate: 1 }).explain("executionStats");
const stages = JSON.stringify(plan.queryPlanner.winningPlan);
print("winning plan uses index scan (IXSCAN): " + stages.includes("IXSCAN"));
print("docs examined: " + plan.executionStats.totalDocsExamined + ", returned: " + plan.executionStats.nReturned);

section("Dashboard summary for alice (GET /api/tasks/summary) with an aggregation pipeline");
db.tasks.aggregate([
  { $match: { userId: "alice" } },
  { $group: {
      _id: null,
      todo:       { $sum: { $cond: [{ $eq: ["$status", "TODO"] }, 1, 0] } },
      inProgress: { $sum: { $cond: [{ $eq: ["$status", "IN_PROGRESS"] }, 1, 0] } },
      done:       { $sum: { $cond: [{ $eq: ["$status", "DONE"] }, 1, 0] } },
      overdue:    { $sum: { $cond: [{ $and: [{ $lt: ["$dueDate", today] }, { $ne: ["$status", "DONE"] }] }, 1, 0] } },
  } },
  { $project: { _id: 0 } },
]).forEach(printjson);

section("$lookup = a LEFT OUTER JOIN (users without tasks still appear: chen)");
db.users.aggregate([
  { $lookup: { from: "tasks", localField: "_id", foreignField: "userId", as: "tasks" } },
  { $project: { email: 1, taskCount: { $size: "$tasks" } } },
  { $sort: { _id: 1 } },
]).forEach(printjson);

section("The denormalization price: renaming project WEB means updating every task copy");
const res = db.tasks.updateMany({ "project.code": "WEB" }, { $set: { "project.name": "Web Client" } });
print(`modified ${res.modifiedCount} task documents (in SQL 3NF: 1 row in project)`);
