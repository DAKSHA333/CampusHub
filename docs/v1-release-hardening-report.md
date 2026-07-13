# CampusHub V1 Release Hardening Report

Date: 2026-07-13

Final release classification: READY WITH KNOWN LIMITATIONS.

## Scope Verified

- Registration, login, refresh, logout
- Protected route and backend role enforcement
- Profile view/update
- Professor and course catalog browse/search
- Rating summary and review browsing
- Review create/update/delete ownership flow
- Placement company and entry browse/search
- Placement entry create/update/delete ownership flow
- Helpful vote add/remove/state
- Content reporting for reviews
- Moderator report queue/detail/resolution
- Admin analytics summary/date range
- Admin user management coverage remains in existing tests

## Frontend To Backend Contract Checklist

| Frontend API module | Method/path | Auth | Response shape |
| --- | --- | --- | --- |
| `auth.ts` | `POST /auth/register`, `/auth/login`, `/auth/refresh`, `/auth/logout` | public for register/login and refresh/logout with HttpOnly refresh cookie | `ApiResponse<AuthenticationResponse>` or `ApiResponse<Void>` |
| `profile.ts` | `GET /users/me`, `PUT /users/me` | authenticated | `ApiResponse<UserResponse>` |
| `academics.ts` | `GET /api/v1/professors`, `/api/v1/professors/{id}`, `/api/v1/professors/{id}/courses`, `/api/v1/courses`, `/api/v1/courses/{id}` | public | `ApiResponse<PageResponse<T>>` or detail DTO |
| `reviews.ts` | review list/detail/rating summary plus `POST/PUT/DELETE` review writes | public reads, authenticated writes | `ApiResponse<PageResponse<Review>>`, `Review`, `RatingSummary`, or void |
| `placement.ts` | company list/detail, placement entry list/detail/create/update/delete, helpful vote endpoints | public reads, authenticated writes/votes | `ApiResponse<PageResponse<T>>`, detail DTO, vote DTO |
| `reports.ts` | `POST /api/v1/reports` | authenticated | `ApiResponse<ReportResponse>` |
| `moderation.ts` | `/api/v1/admin/moderation/reports` | MODERATOR or ADMIN | `ApiResponse<PageResponse<ModerationReportSummary>>` or detail DTO |
| `admin-users.ts` | `/api/v1/admin/users` and role/status PATCH endpoints | ADMIN | `ApiResponse<PageResponse<AdminUser>>` or `AdminUser` |
| `admin-analytics.ts` | `GET /api/v1/admin/analytics/summary?from&to` | ADMIN | `ApiResponse<AdminAnalyticsSummary>` |

No frontend/backend path mismatch was found for V1. The profile/auth endpoints intentionally remain outside `/api/v1`.

## Fixes Applied

- Added explicit backend CORS configuration controlled by `APP_CORS_ALLOWED_ORIGINS`.
- Moved the main JWT config to environment-backed properties with dev-only fallback values.
- Expanded `.gitignore` to ignore `.env.*` files while keeping `.env.example` tracked.
- Added root `.env.example` with safe placeholder values.
- Changed invalid credentials/JWT/expired JWT exceptions to return `401` instead of the generic business-rule `400`.
- Removed PostgreSQL-only `ON CONFLICT` from helpful-vote service flow. Helpful votes now use JPA `saveAndFlush` and rely on the existing unique constraint as the final duplicate-vote safeguard.
- Added a full backend V1 smoke test that exercises real controllers, services, security filters, Flyway schema validation, and H2/PostgreSQL-mode persistence.

## Security Findings

- Backend authorization is enforced for admin analytics and admin user management with `hasRole("ADMIN")`.
- Backend authorization is enforced for moderation with `hasAnyRole("ADMIN", "MODERATOR")`.
- Review and placement writes require authentication and enforce owner-only update/delete in services.
- Suspended users cannot log in or refresh; bearer tokens for disabled users are rejected by the JWT authentication provider.
- Frontend protected content is wrapped in `RouteGuard`, which renders loading/access states before protected children.
- Frontend token refresh coalescing is implemented with a shared `refreshPromise`.
- Refresh-token transport is hardened: refresh tokens are set as HttpOnly cookies, and JSON responses expose only the access token plus `refreshToken: null` for response-shape compatibility.
- CSRF decision: application writes still use bearer access tokens. Refresh/logout use the HttpOnly refresh cookie with `SameSite=Lax` by default; add CSRF protection before using `SameSite=None` or expanding cookie-authenticated writes.

## Database, Concurrency, And Query Findings

- Flyway applies and Hibernate validates schema in repository/integration tests.
- Existing V2 constraints cover duplicate reviews, helpful votes, rating ranges, entry type/status checks, report status checks, and FK/cascade behavior.
- Duplicate helpful votes are protected by `uk_helpful_votes_user_placement_entry`; application behavior is idempotent success.
- Duplicate reviews are protected by `uk_reviews_user_professor_course_semester`.
- Duplicate active reports are application-checked because the polymorphic active-report uniqueness is not directly enforced by the current schema.
- Final-active-ADMIN invariant uses a pessimistic lock query in `UserRepository`.
- Admin analytics uses aggregate SQL queries and does not load full entities for counts.
- No new index migration was added; V2 already contains useful indexes for the audited V1 dashboard/report/catalog query paths.

## E2E Smoke Suite

Added `V1WorkflowSmokeTest`, covering:

1. Anonymous protected endpoint rejection
2. CORS for frontend origin
3. Student registration
4. Refresh token rotation
5. Profile update
6. Professor/course browse
7. Rating summary
8. Review create/update/list/delete
9. Company browse
10. Placement entry create/update/delete
11. Helpful vote add/remove
12. Report creation
13. Moderator queue and resolution
14. Admin analytics
15. Student forbidden from admin analytics
16. Suspended login rejection
17. Logout refresh-token revocation

## Accessibility And Reliability Notes

- Existing frontend tests cover loading, empty, error, retry, stale-response cancellation, role guards, and accessible chart table for admin analytics.
- Existing report/admin dialogs still use semantic `role="dialog"` and labelled forms, but focus trapping/restoration should be reviewed manually before production.
- Main list endpoints enforce bounded pagination sizes.

## Remaining Blockers

Critical/High:
- None currently known after the refresh-token cookie hardening.

Medium:
- Docker image build could not be verified locally because Docker Desktop Linux engine was unavailable.
- Main `application.yml` still includes dev fallback datasource password and JWT secret for local convenience. Deployment must provide environment values; do not use fallbacks in production.
- Redis health may report down if Redis is unavailable because Redis is on the classpath. Document whether Redis is required operationally or customize health grouping.
- Duplicate active reports are not guarded by a database unique constraint due to the polymorphic schema design.

Low:
- Browser-level Playwright smoke tests are not present. The added smoke suite verifies backend contracts end to end through `MockMvc`; add browser smoke coverage when the team is ready to manage browser runtime dependencies.
- Some Spring Security unauthenticated/forbidden responses are generated by the security entry point rather than the JSON `ApiResponse` envelope.
- npm audit reports 2 moderate PostCSS/Next advisories; `npm audit --audit-level=high` exits clean.

## Verification Commands

Backend:

```powershell
mvn test
mvn package
```

Focused smoke:

```powershell
mvn "-Dtest=V1WorkflowSmokeTest" test
```

Frontend:

```powershell
cd frontend
npm run lint
npm run typecheck
npm test
npm run build
```

Secret/config scan used during hardening:

```powershell
rg -n "password|secret|token|BEGIN .*PRIVATE|AKIA|ghp_" . -g "!target/**" -g "!frontend/node_modules/**" -g "!frontend/.next/**"
```

## Deferred Improvements

- Browser Playwright E2E and manual accessibility validation.
- Browser E2E tests for the Next.js UI against a running backend.
- Production observability review for actuator exposure and Redis health semantics.
- Manual accessibility pass with keyboard and screen reader tooling.
