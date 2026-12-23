# Phase 6: Docker

**Agent:** `devops-engineer` · **Skill:** `dockerize-service` · **Output:** `backend/Dockerfile`, `frontend/Dockerfile`, `docker-compose.yml`, `.env.example` · **Tag:** `phase-6-docker`

> Source: Ch 1, Step 6 "Prompt (Dockerization)" and the Phase 2 "DevOps Agent" prompt (its Docker and environment-variable parts).

## Prompt from the book (adapted)
```
Create Dockerfiles for:
1. Spring Boot backend
2. React frontend

Also provide docker-compose.yml for local development.
```

## Stronger version
```
Act as agents/devops-engineer.md and use the dockerize-service skill.
Create/review:
1. backend/Dockerfile — multi-stage (maven:3.9-eclipse-temurin-21 → eclipse-temurin:21-jre-alpine), dependency layer cached
   (copy pom.xml, `mvn dependency:go-offline`, then src), non-root user, EXPOSE 8080, JAVA_OPTS with MaxRAMPercentage.
2. frontend/Dockerfile — multi-stage (node:20-alpine `npm ci && npm run build` → nginx:1.27-alpine), nginx.conf with
   SPA fallback (try_files ... /index.html), `location /api/ { proxy_pass http://backend:8080; }`, security headers, EXPOSE 80.
3. .dockerignore for both (target, node_modules, dist, .env, .git).
4. docker-compose.yml: db (postgres:16-alpine, healthcheck pg_isready, named volume), backend (build ./backend,
   depends_on db service_healthy, env_file .env), frontend (build ./frontend, ports "5173:80").
5. .env.example with every variable the backend needs and safe dev defaults; explain how to generate APP_JWT_SECRET.
Verify: `docker compose config --quiet`, `docker compose up --build -d`, `curl -s localhost:8080/actuator/health`,
open http://localhost:5173 and complete register → create task. Report image sizes (`docker image ls`).
```

## What to check in the output
- [ ] `cp .env.example .env && docker compose up --build` works from a **clean clone**.
- [ ] `docker compose exec backend id` shows a non-root user.
- [ ] Changing one Java file and rebuilding does **not** re-download every Maven dependency (layer caching works).
- [ ] The backend starts only after the database is healthy, so there are no connection-refused crash loops.
- [ ] Deep-link refresh works (`http://localhost:5173/tasks`): the SPA fallback is configured.
- [ ] The images contain no secrets: `docker history --no-trunc <image>` shows none.
- [ ] The images are reasonably small. The backend JRE image should be roughly 200–300 MB, the nginx image about 50 MB.

```bash
git add . && git commit -m "Phase 6: containers + compose" && git tag phase-6-docker
```
