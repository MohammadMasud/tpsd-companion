---
name: design-rest-endpoint
description: Design or extend a REST endpoint contract-first. Produces the OpenAPI path/schema change, status codes, validation, auth and ownership rules, error cases and the Spring controller/service/DTO skeleton plan. Use before implementing any new or changed API endpoint.
---

# Skill: design a REST endpoint (contract first)

> Book: Ch 1, "Agents and Skills": *Designing a REST API*. SDD: "API contracts" are part of every spec.

## Steps
1. **Start from the story.** Identify the resource (a noun) and the action. Keep resources plural (`/api/tasks`) and nest them only for real ownership.
2. **Choose the method and path.**
   | Action | Method and path | Success |
   |---|---|---|
   | List or filter | `GET /api/tasks?status=&sort=field,dir` | 200 with an array |
   | Create | `POST /api/tasks` | 201, a `Location` header and the body |
   | Read | `GET /api/tasks/{id}` | 200 |
   | Replace | `PUT /api/tasks/{id}` | 200 |
   | Delete | `DELETE /api/tasks/{id}` | 204, no body |
   | Aggregate | `GET /api/tasks/summary` | 200. Declare it **before** `/{id}` in routing. |
3. **Define the schemas.** Use a separate request DTO (`TaskRequest`) and response DTO (`Task`). Mark server-owned fields (id, createdAt, updatedAt, overdue) as response-only. Use camelCase, ISO-8601 dates (`date` or `date-time`), and enums in UPPER_SNAKE_CASE.
4. **Set the validation rules** with exact limits that match the spec. They map one-to-one to Jakarta annotations (`@NotBlank @Size(max=120)`).
5. **Write down the error cases.** Every endpoint lists the codes it can return: 400 (validation, with `fieldErrors`), 401 (no or invalid token), 404 (not found **or not owned**, FR-6), 409 (conflict). All of them use the `ErrorResponse` schema.
6. **Auth and ownership.** Mark the endpoint with `security: [{ bearerAuth: [] }]`. State the scoping rule: *the query always includes `userId = currentUser`*.
7. **Query parameters.** Allow-list the sort fields (`dueDate`, `createdAt`) and directions. Reject anything else with 400. Never pass raw input to `ORDER BY`.
8. **Plan the implementation.** Controller method → service method → repository query. Identify the index that supports the query (NFR-6).
9. **Update `specs/02-openapi.yaml`** (via spec-analyst or with the human's approval), then validate that it parses.

## Output format
```markdown
### Endpoint: <METHOD> <path>  (US-x, FR-y)
**Purpose:** ...
**Auth:** bearer · **Ownership:** scoped by userId → 404 if not owned
**Request:** <schema + validation table>
**Responses:** 200/201/204 <schema> · 400 · 401 · 404 · 409
**Example:** curl -H "Authorization: Bearer $TOKEN" ...
**OpenAPI diff:** ```yaml ... ```
**Implementation plan:** Controller `TaskController#...` → Service `TaskService#...` → Repo `TaskRepository#...` · Index: ...
**Tests to write:** ...
```
