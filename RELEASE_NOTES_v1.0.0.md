# CampusHub v1.0.0 Release Notes

Release classification: READY WITH KNOWN LIMITATIONS.

## Summary

CampusHub V1 is the first source-code release checkpoint for the full-stack campus review and placement-preparation application. It includes the Spring Boot backend, PostgreSQL/Flyway persistence, JWT authentication, Next.js frontend, CI checks, Docker/deployment preparation, demo data support, and release documentation.

## Implemented Modules

- Authentication: register, login, refresh, logout
- User profile view/update
- Public professor and course catalog
- Professor reviews, browsing, ownership edits, and rating summaries
- Placement company directory and placement-entry CRUD
- Helpful voting for placement entries
- User reporting for reviews and placement entries
- Moderator report queue and resolution
- Admin user management and analytics
- Swagger/OpenAPI, Actuator health, CI, Dockerfile, and Render-style deployment descriptor

## Security And Testing Summary

- Refresh tokens are transported through an HttpOnly cookie and stored hashed in PostgreSQL.
- Browser JSON responses expose access tokens only; `refreshToken` remains `null` for response-shape compatibility.
- Admin, moderator, owner-only, authenticated, and public-read access policies are covered by backend and frontend tests.
- Backend verification passed with 152 Maven tests and package build.
- Frontend verification passed with lint, TypeScript checking, 100 Vitest tests, and production build.
- `npm audit --audit-level=high` exits clean; 2 moderate Next/PostCSS advisories remain documented.

## Local Setup Links

- README: `README.md`
- Deployment guide: `docs/deployment-guide.md`
- API index: `docs/api-index.md`
- Feature matrix: `docs/v1-feature-matrix.md`
- Demo script: `docs/demo-script.md`
- Test report: `docs/v1-test-report.md`

## Deployment Status

Deployment is prepared but intentionally not performed for this checkpoint. Backend Docker build could not be verified locally because Docker Desktop Linux engine was unavailable.

## Known Limitations

- Docker image build was not verified locally because Docker Desktop Linux engine was unavailable.
- Main `application.yml` includes dev fallback datasource/JWT values for local convenience; production must provide environment values.
- Redis health may report down if Redis is unavailable; decide whether Redis is operationally required or customize health grouping.
- Duplicate active reports are application-checked rather than protected by a database unique constraint.
- Browser Playwright E2E tests and manual accessibility validation are deferred.
- Some Spring Security unauthenticated/forbidden responses are generated outside the standard `ApiResponse` envelope.
- npm audit reports 2 moderate Next/PostCSS advisories.

## Deferred V2 Modules

- Community feed
- Notes marketplace
- Events
- Marketplace
- Notifications
- AI summaries and recommendations
- Advanced moderation automation
- Payment flows
- Mobile apps
