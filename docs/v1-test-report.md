# CampusHub V1 Release-Candidate Test Report

Date: 2026-07-16
Environment: Windows 11, Java 25.0.3, Maven 3.9.16, Node 24.14.0, npm 11.9.0, PostgreSQL 18.4 local, Docker CLI installed but Docker Desktop Linux engine unavailable.

Release classification: READY WITH KNOWN LIMITATIONS.

## Backend

| Command | Result |
| --- | --- |
| `mvn test` | Passed: 156 tests, 0 failures, 0 errors |
| `mvn package` | Passed: 156 tests, jar built |
| `mvn "-Dtest=V1WorkflowSmokeTest" test` | Passed |

## Frontend

| Command | Result |
| --- | --- |
| `npm ci` | Passed; reported 2 moderate advisories |
| `npm run lint` | Passed |
| `npm run typecheck` | Passed |
| `npm test` | Passed: 21 test files, 101 tests |
| `npm run build` | Passed with Next.js 16.2.10 |

## Production Smoke

| Check | Result |
| --- | --- |
| Backend `prod` profile startup | Passed locally on port 18080 |
| Backend readiness | Passed: `/actuator/health/readiness` returned `UP` |
| Swagger/OpenAPI | Passed: `/v3/api-docs` returned 26 paths and `bearerAuth` security scheme |
| Frontend `next start -p 3100` | Passed; `/` returned HTTP 200 |

## Migration Verification

- Local production-profile startup connected to PostgreSQL 18.4.
- Flyway validated 4 migrations in automated tests.
- Release 1 adds `V4__release_1_core_expansion.sql` for notes, events, marketplace, and feature flags.
- Warning: current Flyway version reports PostgreSQL 18.4 as newer than its latest tested PostgreSQL support.

## Demo-Profile Verification

Added explicit demo seeder guarded by `@Profile("demo & !prod")`. Verified locally with:

```powershell
$env:SPRING_PROFILES_ACTIVE="demo"
mvn spring-boot:run
```

Expected seeded accounts:

- `demo.student@campushub.local`
- `demo.moderator@campushub.local`
- `demo.admin@campushub.local`

All use development-only password `CampusHubDemo123!` unless overridden by `APP_DEMO_PASSWORD`.

Result: demo profile started on port 18081, Flyway validated schema version 2, seeder logged ready state, readiness returned `UP`, and `demo.admin@campushub.local` login succeeded.

## E2E Scenarios

Automated backend smoke covers:

- Anonymous protected endpoint rejection
- CORS for frontend origin
- Registration, refresh, profile update
- Professor/course browse
- Review create/list/update/delete
- Placement entry create/update/delete
- Helpful vote add/remove
- Report creation
- Moderator resolution
- Admin analytics
- Feature-flag service
- Student forbidden from admin analytics
- Suspended login rejection
- Logout refresh-token revocation

Browser Playwright E2E was not added; this remains deferred.

## Security/Authorization Checks

- Admin endpoints require ADMIN.
- Moderation endpoints require MODERATOR or ADMIN.
- Review/placement write endpoints require authentication and owner authorization.
- Suspended users are rejected.
- Secret scan found placeholders/test values only in the previous pass; rerun before final commit.
- Secret scan in this pass found placeholders, test values, demo-only credentials, and normal password fields only.
- Real `.env` files are ignored.

## Accessibility Smoke

- Frontend tests cover route guards, loading/error/empty states, forms, and admin analytics table fallback.
- Manual keyboard/screen-reader pass was not performed in this environment.

## Known Warnings

- npm audit reports 2 moderate advisories from Next/PostCSS; no high/critical advisories under `npm audit --audit-level=high`.
- Docker build was attempted but Docker Desktop Linux engine was unavailable: `failed to connect to the docker API at npipe:////./pipe/dockerDesktopLinuxEngine`.
- Refresh-token storage blocker is resolved: refresh tokens are sent as HttpOnly cookies, while the frontend stores only the short-lived access-token session snapshot.
- Release 1 browser E2E coverage is not implemented; frontend validation is currently lint/typecheck/unit/build.
- Some Spring Security entry-point responses are not wrapped in the standard `ApiResponse`.
- Flyway warns that PostgreSQL 18.4 is newer than the latest tested PostgreSQL version for the current Flyway release.

## Reproduction Commands

```powershell
mvn test
mvn package
mvn "-Dtest=V1WorkflowSmokeTest" test

cd frontend
npm ci
npm run lint
npm run typecheck
npm test
npm run build
npm run start -- -p 3100
```

Additional final checks:

```powershell
docker build -t campushub-backend:rc .
npm audit --audit-level=high
rg -n "(AKIA|ghp_|BEGIN .*PRIVATE|APP_JWT_SECRET=.{20,}|SPRING_DATASOURCE_PASSWORD=|password\s*[:=]|secret\s*[:=])" . -g "!target/**" -g "!frontend/node_modules/**" -g "!frontend/.next/**" -g "!.git/**"
```
