# CampusHub V1 Deployment Guide

## Architecture

CampusHub V1 ships as two deployable applications from one repository:

- Backend: Spring Boot 3.5.4, Java 25, Maven, PostgreSQL, Flyway, JWT auth, Actuator.
- Frontend: Next.js 16, React, npm, browser-safe `NEXT_PUBLIC_API_BASE_URL`.
- Database: PostgreSQL with forward-only Flyway migrations.
- CI: GitHub Actions runs backend, frontend, and backend smoke checks without deployment.

The backend project root is the repository root. The frontend project root is `frontend`.

## Prerequisites

- Java 25
- Maven 3.9.x
- Node.js 24 and npm 11, matching the current local development runtime
- PostgreSQL 15 or newer for hosted environments
- Docker, only when building the backend container

## Environment Variables

Backend production values:

| Variable | Required | Notes |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | yes | Use `prod`. |
| `SPRING_DATASOURCE_URL` | yes | JDBC URL, for example `jdbc:postgresql://host:5432/db?sslmode=require`. |
| `SPRING_DATASOURCE_USERNAME` | yes | Database role used by the app. |
| `SPRING_DATASOURCE_PASSWORD` | yes | Database password. |
| `APP_JWT_SECRET` | yes | Long random secret, at least 64 characters. |
| `APP_JWT_ISSUER` | yes | Usually `CampusHub`. |
| `APP_JWT_ACCESS_TOKEN_TTL` | yes | Example: `15m`. |
| `APP_JWT_REFRESH_TOKEN_TTL` | yes | Example: `7d`. |
| `APP_CORS_ALLOWED_ORIGINS` | yes | Comma-separated explicit frontend origins. No wildcard in production. |
| `APP_REFRESH_COOKIE_NAME` | no | Defaults to `campushub_refresh`. |
| `APP_REFRESH_COOKIE_SECURE` | yes in HTTPS | Use `true` for HTTPS production, `false` for local HTTP. |
| `APP_REFRESH_COOKIE_SAME_SITE` | yes | Defaults to `Lax`; use `None` only with `Secure` for true cross-site deployments. |
| `APP_REFRESH_COOKIE_DOMAIN` | no | Leave blank unless a shared parent domain is required. |
| `PORT` | host-provided | Render and similar hosts provide this automatically. |
| `MANAGEMENT_HEALTH_REDIS_ENABLED` | optional | Keep `false` unless Redis is a required production dependency. If Redis is unavailable locally, disable this health contributor instead of treating Redis as an app startup blocker. |
| `APP_STORAGE_PROVIDER` | no | Defaults to `local`; set to `cloudinary` only when Cloudinary values are configured. |
| `APP_STORAGE_LOCAL_ROOT` | no | Defaults to `uploads/notes`; use persistent disk storage if local uploads are enabled in a hosted environment. |
| `APP_UPLOAD_NOTES_MAX_SIZE` | no | Defaults to `10MB`. |
| `CLOUDINARY_CLOUD_NAME` | required for Cloudinary | Cloudinary cloud name. |
| `CLOUDINARY_UPLOAD_PRESET` | required for Cloudinary | Unsigned upload preset dedicated to CampusHub note uploads. |
| `CLOUDINARY_FOLDER` | no | Defaults to `campushub/notes`. |
| `APP_RATE_LIMIT_ENABLED` | no | Defaults to `true`; do not disable in production. |
| `APP_RATE_LIMIT_AUTH_CAPACITY` | no | Login/refresh/logout capacity per window. |
| `APP_RATE_LIMIT_WRITE_CAPACITY` | no | Write-operation capacity per window. |
| `APP_RATE_LIMIT_UPLOAD_CAPACITY` | no | Note-upload capacity per window. |

Frontend production values:

| Variable | Required | Notes |
| --- | --- | --- |
| `NEXT_PUBLIC_API_BASE_URL` | yes | Public backend origin, for example `https://api.example.com`. |

Never put database credentials, JWT secrets, refresh-token secrets, provider tokens, or admin credentials in `NEXT_PUBLIC_*` variables.

## Local Production-Like Backend Build

```powershell
mvn test
mvn package
$env:SPRING_PROFILES_ACTIVE="prod"
$env:SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/campushub"
$env:SPRING_DATASOURCE_USERNAME="campushub"
$env:SPRING_DATASOURCE_PASSWORD="change_me"
$env:APP_JWT_SECRET="replace-with-a-long-random-secret-at-least-64-characters"
$env:APP_JWT_ISSUER="CampusHub"
$env:APP_JWT_ACCESS_TOKEN_TTL="15m"
$env:APP_JWT_REFRESH_TOKEN_TTL="7d"
$env:APP_CORS_ALLOWED_ORIGINS="http://localhost:3000"
$env:PORT="8080"
java -jar target/campushub-1.0.0.jar
```

Health checks:

- Liveness: `/actuator/health/liveness`
- Readiness: `/actuator/health/readiness`
- General: `/actuator/health`

## Backend Container

The root `Dockerfile` is a multi-stage build. It packages with Maven in the first stage and runs only the jar in an Eclipse Temurin Java 25 JRE image as a non-root `campushub` user.

```powershell
docker build -t campushub-backend:local .
docker run --rm -p 8080:8080 --env-file .env.example campushub-backend:local
```

For real production, do not use `.env.example`; configure secrets in the hosting provider.

## Frontend Build And Start

```powershell
cd frontend
npm ci
npm run lint
npm run typecheck
npm test
npm run build
$env:NEXT_PUBLIC_API_BASE_URL="http://localhost:8080"
npm run start
```

For Vercel:

- Project root: `frontend`
- Install command: `npm ci`
- Build command: `npm run build`
- Output: standard Next.js output
- Environment variable: `NEXT_PUBLIC_API_BASE_URL`

No `vercel.json` is required for the current standard Next.js setup.

## GitHub Actions

`.github/workflows/ci.yml` runs on pull requests to `main` and pushes to `main`.

Jobs:

- `backend`: Java 25, Maven cache, `mvn test`, `mvn package -DskipTests`.
- `frontend`: Node 24, npm cache, `npm ci`, lint, typecheck, tests, production build.
- `backend-smoke`: Java 25, runs `V1WorkflowSmokeTest`.
- `CodeQL`: Java and TypeScript/JavaScript static analysis.
- `Security Scan`: frontend `npm audit --audit-level=high` and backend OWASP dependency check.
- `Security E2E`: Playwright browser smoke tests for authorization gates, security headers, refresh/logout rejection, and protected writes.

The workflows use minimal repository permissions, no deployment steps, and cancellation for superseded branch runs where applicable.

## PostgreSQL And Flyway

Provision a PostgreSQL database and set the backend datasource variables. Prefer TLS by adding provider-supported SSL parameters to `SPRING_DATASOURCE_URL`.

Flyway runs at startup and applies forward-only migrations from `src/main/resources/db/migration`. Hibernate remains on `validate`, so schema changes must go through Flyway.

Before production migrations:

1. Take a database backup or provider snapshot.
2. Deploy the new app version to staging first.
3. Verify `/actuator/health/readiness`.
4. Smoke-test register/login/read/write workflows.

Rollback strategy:

- Application rollback: redeploy the previous app artifact if the database remains compatible.
- Database rollback: create a new forward-fix migration. Do not run destructive automatic rollback migrations in production.

## CORS, Cookies, And Domains

Current V1 transport returns short-lived bearer access tokens in JSON and stores refresh tokens in an HttpOnly cookie. The frontend sends credentials on API requests so the refresh/logout cookie can be included when needed.

Recommended production arrangement:

- Frontend: `https://app.example.com`
- Backend: `https://api.example.com`
- `APP_CORS_ALLOWED_ORIGINS=https://app.example.com`
- `APP_REFRESH_COOKIE_SECURE=true`
- `APP_REFRESH_COOKIE_SAME_SITE=Lax`
- Use `SameSite=Lax` for same-site subdomains where practical; use `SameSite=None; Secure` only for truly cross-site domains.
- Add CSRF protection before expanding cookie-authenticated state-changing endpoints beyond refresh/logout, especially if `SameSite=None` is required.

Do not combine wildcard CORS with credentialed requests.

## Render-Style Backend Settings

`render.yaml` documents a Docker web service with `/actuator/health/readiness` as the health check. It intentionally leaves database credentials, JWT secret, and frontend origin unsynced so they must be configured in the provider UI or secret store.

Equivalent Java/Docker hosts should use:

- Build: Dockerfile at repository root
- Runtime profile: `SPRING_PROFILES_ACTIVE=prod`
- Health path: `/actuator/health/readiness`
- Port: host-provided `PORT`

## First Admin Bootstrap

V1 currently has no dedicated public bootstrap endpoint. Use a controlled operational path:

1. Register a normal user through the app.
2. On the production database, promote exactly one verified account to `ADMIN` using a one-time SQL statement executed by an authorized operator.
3. Record the action in operational notes.

Example shape, adjusted to the real email:

```sql
UPDATE users
SET role = 'ADMIN', enabled = TRUE, verified = TRUE, updated_at = CURRENT_TIMESTAMP
WHERE email = 'admin@example.com';
```

## Post-Deployment Smoke Checklist

- `GET /actuator/health/readiness` returns healthy.
- `GET /v3/api-docs` works if OpenAPI is intentionally exposed.
- Frontend loads with the production API base URL.
- Register a student test account.
- Login, refresh, and logout work.
- Profile read/update works.
- Professor/course browsing works.
- Review create/list/update/delete works.
- Placement company and entry browsing works.
- Placement entry create/update/delete works.
- Helpful vote add/remove/state works.
- Report submission works.
- Secure note upload accepts valid PDF/PNG/JPEG and rejects executable/archive/mismatch cases.
- Rate limiting returns `429`, `Retry-After`, and `RATE_LIMIT_EXCEEDED` when a configured bucket is exceeded.
- Moderator/admin dashboards enforce roles.

## Troubleshooting

- Database auth failures: verify datasource URL, username, password, network allowlist, and TLS mode.
- Flyway failure: inspect startup logs, restore from backup only if needed, then deploy a forward-fix migration.
- Health is down because of Redis: keep `MANAGEMENT_HEALTH_REDIS_ENABLED=false` unless Redis is required.
- Browser CORS failure: verify the exact frontend origin appears in `APP_CORS_ALLOWED_ORIGINS`.
- Frontend API failure after deployment: verify `NEXT_PUBLIC_API_BASE_URL` was set before the Next.js build.
