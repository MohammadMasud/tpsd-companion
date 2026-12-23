# ADR 0004: Host the SPA on S3 + CloudFront (OAC), route `/api/*` through CloudFront

- **Status:** Accepted
- **Date:** 2026-12
- **Spec:** §8 DevOps ("Terraform for AWS (VPC, EC2, RDS, S3 with CloudFront)"), NFR-1 (CORS) · **Book:** Ch 1, Step 6 ("Frontend on S3 + CloudFront")

## Context
The frontend is a static bundle (`frontend/dist`) after `npm run build`. It needs HTTPS, global caching, cheap hosting, and a way to reach the API without exposing the backend directly or fighting CORS.

## Decision
- Upload the SPA to a **private S3 bucket** with all public access blocked. **CloudFront** reads it through **Origin Access Control (OAC, SigV4)**, and the bucket policy allows only that distribution.
- A **CloudFront Function** rewrites extension-less paths (`/tasks`, `/login`) to `/index.html`, so client-side routing works. We **don't** use distribution-wide `custom_error_response` 403/404 → `index.html`, because that would also turn the API's intentional **404s (FR-6)** into HTML 200s.
- An ordered behavior sends `/api/*` to the EC2 backend origin with **caching disabled** and all viewer headers (including `Authorization`) forwarded. The browser sees a single origin, so production needs no CORS.
- Hashed assets are cached for a year. `index.html` is served with `no-cache`, and each deploy invalidates `/index.html`.

## Consequences
- ✅ It costs pennies per month at portfolio traffic, with HTTPS on the default `*.cloudfront.net` certificate and no servers for the UI.
- ✅ The bucket is never public. The backend is reachable only through CloudFront, because its security group allows only CloudFront's prefix list.
- ✅ Same-origin `/api` matches the local setup (nginx proxies `/api/` to the backend), so the frontend code is identical in every environment.
- ⚠️ CloudFront → EC2 runs over HTTP on port 8080. End-to-end TLS needs an ALB with an ACM certificate.
- ⚠️ CloudFront propagation and invalidation take minutes, so deploys are not instant.

## Alternatives considered
- **Serve the SPA from the same nginx container on EC2:** simpler, but there's no CDN, TLS is up to you, and it adds load to the single instance.
- **S3 static website hosting (a public bucket):** no HTTPS on the website endpoint, and the bucket must be public. Rejected.
- **AWS Amplify Hosting:** very convenient, but it hides the moving parts this book wants you to understand.
- **Legacy Origin Access Identity (OAI):** superseded by OAC, which supports SSE-KMS and all regions.
