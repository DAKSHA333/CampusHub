# CampusHub V1 Release Checklist

## Source Control

- [ ] Working tree reviewed and intentionally staged.
- [ ] No unrelated user work is included accidentally.
- [ ] No `.env` or real credential files are tracked.
- [ ] Final commit created.
- [ ] Optional `v1.0.0` tag prepared after approval.

## Verification

- [ ] `mvn test` passes.
- [ ] `mvn package` passes.
- [ ] `mvn "-Dtest=V1WorkflowSmokeTest" test` passes.
- [ ] `npm ci` passes in `frontend`.
- [ ] `npm run lint` passes.
- [ ] `npm run typecheck` passes.
- [ ] `npm test` passes.
- [ ] `npm run build` passes.
- [ ] Production-profile backend startup smoke passes.
- [ ] Frontend production-start smoke passes.
- [ ] Docker image builds and runs, if Docker engine is available.

## Database

- [ ] Clean database applies all Flyway migrations.
- [ ] Hibernate validates schema.
- [ ] Backup/snapshot plan is understood before production migration.
- [ ] Rollback plan uses application rollback plus forward-fix migration.

## API And Docs

- [ ] Swagger UI loads.
- [ ] `/v3/api-docs` loads.
- [ ] Endpoint index is current.
- [ ] Architecture diagrams are current.
- [ ] Deployment guide is current.
- [ ] Demo script is current.

## Security

- [ ] Secret scan reviewed.
- [ ] Production env vars configured outside Git.
- [ ] `APP_CORS_ALLOWED_ORIGINS` is explicit and correct.
- [ ] ADMIN/MODERATOR/STUDENT boundaries verified.
- [ ] Suspended-user behavior verified.
- [ ] Error responses do not expose stack traces.
- [ ] Refresh-token cookie settings verified for the deployed HTTPS domain.

## Demo

- [ ] Demo profile starts.
- [ ] Demo seed data is present.
- [ ] Demo accounts work.
- [ ] Demo data cannot activate under `prod`.
- [ ] Demo reset instructions reviewed.

## Deployment Readiness

- [ ] GitHub Actions green after push.
- [ ] Vercel frontend env configured.
- [ ] Backend provider env configured.
- [ ] PostgreSQL connection and TLS settings configured.
- [ ] Health endpoint configured for provider.
- [ ] Final smoke test completed after deployment.
