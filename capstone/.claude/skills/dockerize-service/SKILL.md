---
name: dockerize-service
description: Write or review a production-grade multi-stage Dockerfile and docker-compose service entry (Spring Boot or Vite/React + nginx) with non-root user, layer caching, env-based config and healthchecks. Use when containerizing a service or debugging container builds.
---

# Skill: dockerize a service

> Book: Ch 1, Step 6 "Prompt (Dockerization)" and "Agents and Skills": *Producing a Docker file*.

## Steps
1. **Identify the runtime contract:** the port, the environment variables, the health endpoint and the build command. For this project:
   - backend: port 8080, `SPRING_DATASOURCE_*`, `APP_JWT_*` and `APP_CORS_ALLOWED_ORIGINS`, `/actuator/health`, `mvn -B package`
   - frontend: port 80 (nginx), proxies `/api/` → `http://backend:8080`, `npm ci && npm run build` → `dist/`
2. **Use a multi-stage build.**
   - Build stage: the full toolchain (`maven:3.9-eclipse-temurin-21`, `node:20-alpine`). Copy the dependency manifests **first** (`pom.xml`, `package*.json`) and resolve dependencies so that layer stays cached, then copy the sources.
   - Runtime stage: a minimal image (`eclipse-temurin:21-jre-alpine`, `nginx:1.27-alpine`). Copy only the artifact.
3. **Harden it:** run as a non-root `USER`, use no build secrets in layers, and add a `.dockerignore` (`target/`, `node_modules/`, `.env`, `.git`). Pin major and minor versions.
4. **Configure through the environment only.** Bake no URLs or secrets into the image. For the JVM, use `JAVA_OPTS="-XX:MaxRAMPercentage=75"`.
5. **Add health:** a `HEALTHCHECK` in the Dockerfile (where `wget` or `curl` exists) or a compose `healthcheck`. The backend should `depends_on: db: condition: service_healthy`.
6. **For an SPA on nginx**, use `try_files $uri /index.html;` for client-side routes, `location /api/ { proxy_pass http://backend:8080; }`, gzip, and long cache headers for hashed assets but not for `index.html`.
7. **Verify:** `docker build -t tm-<svc> ./<svc>`, `docker compose config --quiet`, `docker compose up --build`, `curl localhost:8080/actuator/health` → `{"status":"UP"}`, and `docker image ls` to check the size.

## Output format
1. The `Dockerfile` (with comments on each stage), 2. `.dockerignore`, 3. the compose service snippet, 4. a table of environment variables (name, required?, default, secret?), 5. the verification commands and their results, including the image size.
