# CampusHub Release 1.5A Security Hardening Report

## Classification

Release 1.5A fast security hardening is implemented locally and ready for review.

## Implemented Controls

- Added API browser hardening headers:
  - `Content-Security-Policy`
  - `X-Frame-Options`
  - `X-Content-Type-Options`
  - `Referrer-Policy`
  - `Permissions-Policy`
- Added token lifecycle tests for refresh-token rotation, revoked-token rejection, and logout revocation.
- Added authorization boundary tests for public reads, protected writes, admin endpoints, and moderation endpoints.
- Added Dependabot configuration for Maven, npm, and GitHub Actions.
- Added CodeQL workflow for Java and TypeScript/JavaScript analysis.
- Added security scan workflow for frontend npm audit and backend OWASP dependency check.
- Added `SECURITY.md`, branch-protection guidance, and threat-model documentation.
- Replaced marketplace listing image tags with Next.js `Image`.
- Documented optional Redis health behavior for local and hosted environments.

## Verification Results

| Check | Result | Notes |
| --- | --- | --- |
| `mvn test` | Passed | 163 tests passed, 0 failures, 0 errors. |
| `mvn package -DskipTests` | Passed | Built `target/campushub-1.0.0.jar`. |
| `npm run lint` | Passed | Frontend lint clean. |
| `npm run typecheck` | Passed | TypeScript clean. |
| `npm run test` | Passed | 101 frontend tests passed. |
| `npm run build` | Passed with escalation | Sandboxed run hit Windows `spawn EPERM`; rerun outside sandbox passed. |
| `npm audit --audit-level=high` | Passed | 0 vulnerabilities reported. |
| `mvn org.owasp:dependency-check-maven:check` | Not completed locally | Initial sandbox run could not write to `.m2`; escalated run exceeded the 5-minute local timeout while updating scanner data. CI workflow added for remote execution. |

## Security Decisions

- CSP is intentionally conservative for API responses: it prevents object embedding, framing, unsafe base URI usage, and form submission while avoiding script/style directives that could break Swagger UI.
- HSTS is not asserted in local tests because Spring only emits HSTS for secure requests; production should terminate HTTPS at the hosting layer and preserve secure headers.
- Marketplace images use `next/image` with `unoptimized` so current external URLs keep working without broad remote image host configuration.
- Branch protection is documented instead of enforced by code because enforcement belongs in GitHub repository settings.

## Known Follow-Ups For Release 1.5B

- Secure Notes binary upload with storage abstraction, size/type validation, and scanning hook.
- Redis-backed write-rate limiting.
- Browser-level security E2E tests.
- Community anonymous-session security design.
- AI prompt-injection and data-exposure design.
- Consider aligning test profile closer to Flyway-backed schema validation; current inherited test profile has Flyway disabled and Hibernate `create-drop`.
