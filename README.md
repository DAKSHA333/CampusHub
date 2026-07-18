# CampusHub V1

[![CI](https://github.com/DAKSHA333/CampusHub/actions/workflows/ci.yml/badge.svg)](https://github.com/DAKSHA333/CampusHub/actions/workflows/ci.yml)
[![CodeQL](https://github.com/DAKSHA333/CampusHub/actions/workflows/codeql.yml/badge.svg)](https://github.com/DAKSHA333/CampusHub/actions/workflows/codeql.yml)
[![Security Scan](https://github.com/DAKSHA333/CampusHub/actions/workflows/security-scan.yml/badge.svg)](https://github.com/DAKSHA333/CampusHub/actions/workflows/security-scan.yml)
[![Security E2E](https://github.com/DAKSHA333/CampusHub/actions/workflows/security-e2e.yml/badge.svg)](https://github.com/DAKSHA333/CampusHub/actions/workflows/security-e2e.yml)

CampusHub V1 is a full-stack campus review and placement-preparation application. It combines a Spring Boot backend, PostgreSQL persistence, JWT authentication, and a Next.js frontend for students, moderators, and administrators.

## V1 Problem Statement

Students need one trusted place to discover professors and courses, share review context, prepare for placements, and report low-quality content. Moderators and admins need a small operational surface to keep shared content and users manageable.

## Implemented V1 Modules

- Authentication: register, login, refresh, logout
- User profile: view and update current user
- Professor and course catalog: public browse, search, detail pages
- Professor reviews: create, browse, update, delete, rating summary
- Placement hub: company directory and placement-entry CRUD
- Helpful votes for placement entries
- Notes repository: public browsing, verified-user note metadata creation, ratings, download audit tracking, and soft removal
- Events and RSVP: public event browsing, verified-user event creation/RSVP, organizer/moderator/admin cancellation
- Marketplace: public listing browsing, verified-user listing/favorite workflows, seller contact redaction for anonymous users
- Feature flags: public `/api/v1/features` endpoint and module-level enable/disable guards
- User reporting for reviews and placement entries
- Moderator report queue and resolution
- Admin user management and analytics dashboard
- Swagger/OpenAPI, health checks, Flyway migrations, CI, Docker configuration
- Release 1.5 security hardening: secure note uploads, rate limiting, security headers, CodeQL, Dependabot, npm audit, Playwright security smoke tests, and security design docs

## Deferred V2 Modules

The following are intentionally out of V1 scope: community feed, anonymous confessions, resume builder, lost and found, notifications, AI summaries, semantic search, recommendation engines, advanced moderation automation, payment flows, and mobile apps.

## Technology Stack

- Backend: Java 25, Spring Boot 3.5.4, Maven, Spring Security, Spring Data JPA, Flyway, Actuator, springdoc-openapi
- Frontend: Next.js 16, React, TypeScript, Tailwind CSS, Vitest, Testing Library
- Database: PostgreSQL
- Optional infrastructure: Redis dependency is present, but current V1 app logic stores refresh tokens in PostgreSQL
- CI/deployment prep: GitHub Actions, Docker, Render-style descriptor, Vercel-compatible frontend

## Architecture Summary

CampusHub is organized as a modular monolith. Controllers call services, services enforce business rules and transactions, repositories own persistence, DTOs define API boundaries, and Flyway owns schema changes.

See [architecture.md](docs/architecture.md) for system, module, database, auth, review, placement/report/moderation, and authorization diagrams.

## Repository Structure

```text
.
├── src/main/java/com/campushub     Spring Boot backend
├── src/main/resources/db/migration Flyway migrations
├── src/test/java/com/campushub     Backend tests and smoke suite
├── frontend                        Next.js frontend
├── docs                            Release, deployment, architecture, API, demo docs
├── .github/workflows/ci.yml        CI workflow
├── Dockerfile                      Backend production container
└── render.yaml                     Render-style backend descriptor
```

## Prerequisites

- Java 25
- Maven 3.9.x
- Node.js 24 and npm 11
- PostgreSQL 15 or newer; local verification used PostgreSQL 18.4
- Docker Desktop only for container verification

## Local Setup

1. Copy `.env.example` to `.env` for backend local runs and update values.
2. Copy `frontend/.env.example` to `frontend/.env.local` if needed.
3. Create a PostgreSQL database named `campushub`.
4. Ensure the configured database user can connect and create/update schema objects.

## Required Environment Variables

Backend variables are documented in [.env.example](.env.example). Production-like runs require datasource values, JWT settings, CORS origins, and a port.

Frontend variable:

```bash
NEXT_PUBLIC_API_BASE_URL=http://localhost:8080
```

## PostgreSQL Setup

Example local SQL:

```sql
CREATE DATABASE campushub;
CREATE USER campushub WITH PASSWORD 'change_me';
GRANT ALL PRIVILEGES ON DATABASE campushub TO campushub;
```

Flyway runs automatically on backend startup. Do not edit applied migration files.

## Backend Commands

```powershell
mvn test
mvn package
mvn spring-boot:run
```

Run with demo data:

```powershell
$env:SPRING_PROFILES_ACTIVE="demo"
mvn spring-boot:run
```

## Frontend Commands

```powershell
cd frontend
npm ci
npm run dev
npm run lint
npm run typecheck
npm test
npm run build
npm run start
```

## Test Commands

```powershell
mvn test
mvn "-Dtest=V1WorkflowSmokeTest" test
cd frontend
npm run lint
npm run typecheck
npm test
npm run build
```

## Docker And Production-Like Commands

```powershell
mvn package
docker build -t campushub-backend:local .
docker run --rm -p 8080:8080 --env-file .env campushub-backend:local
```

Production-like non-container run:

```powershell
$env:SPRING_PROFILES_ACTIVE="prod"
java -jar target/campushub-1.0.0.jar
```

See [deployment-guide.md](docs/deployment-guide.md) for provider-specific notes.

## Default Local URLs

- Frontend: `http://localhost:3000`
- Backend: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health: `http://localhost:8080/actuator/health`
- Feature flags: `http://localhost:8080/api/v1/features`

## CI Overview

GitHub Actions runs backend tests/package, frontend install/lint/typecheck/tests/build, and the backend V1 smoke suite on PRs to `main` and pushes to `main`. CI does not deploy.

Security automation now also includes Dependabot for Maven/npm/GitHub Actions, CodeQL analysis, and a scheduled security scan workflow. See [SECURITY.md](SECURITY.md), [threat model](docs/threat-model.md), and [branch protection guidance](docs/branch-protection.md).

## Documentation

- [Deployment guide](docs/deployment-guide.md)
- [Architecture diagrams](docs/architecture.md)
- [API endpoint index](docs/api-index.md)
- [Feature matrix](docs/v1-feature-matrix.md)
- [Demo script](docs/demo-script.md)
- [Release checklist](docs/release-checklist.md)
- [Final test report](docs/v1-test-report.md)
- [Security policy](SECURITY.md)
- [Threat model](docs/threat-model.md)
- [Branch protection guidance](docs/branch-protection.md)
- [Release 1.5A security hardening report](docs/release-1.5a-security-hardening-report.md)
- [Release 1.5B security hardening report](docs/release-1.5b-security-hardening-report.md)
- [Release 2A Community Core report](docs/release-2a-community-core-report.md)
- [Community security design](docs/community-security.md)
- [AI security design](docs/ai-security.md)

## Security Notes

- Production must set strong environment secrets; committed env files contain placeholders only.
- Refresh tokens are transported in an HttpOnly cookie. The frontend stores the short-lived access token and user snapshot in `sessionStorage`; keep XSS controls tight and configure cookie/CORS settings per environment.
- Refresh tokens are hashed at rest, rotated on refresh, and revoked on logout.
- Browser hardening headers are configured by Spring Security.
- Note uploads are validated with content detection, generated storage names, blocked archive/executable signatures, size limits, and PDF re-save sanitization.
- Abuse-sensitive writes are protected by Redis-backed rate limiting with bounded in-memory fallback for local development.
- Community sessions are pseudonymous credentials sent with `X-Community-Session`; raw Community tokens are never stored server-side.
- Admin and moderator workflows are role-protected.
- Real `.env` files and generated frontend/backend build output are ignored.

## Screenshots

Real screenshots are not committed yet. Suggested placeholders for a future README update:

- Landing page
- Professor catalog and detail
- Placement hub
- Moderator report queue
- Admin analytics dashboard
- Swagger UI

## Status

Release 2A Community Core is implemented on top of the V1 security-hardening foundation. No license file was found in the repository, so no license is claimed here.
