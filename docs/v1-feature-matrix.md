# CampusHub V1 Feature Matrix

| Feature | Backend Status | Frontend Status | Automated-Test Status | Manual Verification Status | Notes |
| --- | --- | --- | --- | --- | --- |
| Registration | Passed | Passed | Passed | Passed locally through API smoke | STUDENT account creation. |
| Login | Passed | Passed | Passed | Passed locally through Swagger/API smoke | Disabled users rejected. |
| Refresh/logout | Passed | Passed | Passed | Passed locally through backend smoke | Refresh tokens stored hashed in PostgreSQL and transported by HttpOnly cookie. |
| Profile view/update | Passed | Passed | Passed | Passed locally through backend smoke | `/users/me`. |
| Professor catalog | Passed | Passed | Passed | Passed locally through build and API smoke | Public read. |
| Course catalog | Passed | Passed | Passed | Passed locally through build and API smoke | Public read. |
| Professor review create/update/delete | Passed | Passed | Passed | Passed locally through backend smoke | Owner-only writes. |
| Review browsing/rating summary | Passed | Passed | Passed | Passed locally through backend smoke | Public read. |
| Placement company directory | Passed | Passed | Passed | Passed locally through backend smoke | Public read. |
| Placement entry create/browse/update/delete | Passed | Passed | Passed | Passed locally through backend smoke | Owner-only writes. |
| Helpful voting | Passed | Passed | Passed | Passed locally through backend smoke | Duplicate add/remove are idempotent. |
| Notes repository | Passed | Passed | Passed | Build verified; browser smoke pending | Release 1 adds metadata-only note uploads, ratings, downloads, and soft removal. |
| Events and RSVP | Passed | Passed | Passed | Build verified; browser smoke pending | Release 1 adds event creation, RSVP/cancel RSVP, capacity checks, and soft cancellation. |
| Marketplace | Passed | Passed | Passed | Build verified; browser smoke pending | Release 1 adds listings, images, favorites, owner controls, and contact redaction. |
| Feature flags | Passed | Passed | Passed | Build verified; browser smoke pending | `/api/v1/features` drives navigation visibility. |
| User content reporting | Passed | Passed | Passed | Passed locally through backend smoke | REVIEW and PLACEMENT_ENTRY targets. |
| Moderator queue/resolution | Passed | Passed | Passed | Passed locally through backend smoke | MODERATOR or ADMIN. |
| Admin user management | Passed | Passed | Passed | Not browser-verified in this pass | Backend/controller/frontend tests exist. |
| Admin analytics | Passed | Passed | Passed | Passed locally through backend smoke | ADMIN only. |
| Swagger/OpenAPI | Passed | N/A | Not automated | Passed with production-profile local check | `/v3/api-docs` returned 26 paths and bearer auth metadata. |
| CI workflow | Configured | Configured | YAML parsed locally | Not run on GitHub in this pass | Requires push to GitHub. |
| Docker backend image | Configured | N/A | Not run | Blocked locally | Docker Desktop engine was unavailable. |
| Demo data | Passed | N/A | Passed by demo-profile startup | Passed through local seed/login check | Explicit `demo & !prod` profile only. |
| Browser E2E | Not implemented | Not implemented | Not run | Not run | Backend smoke covers prior API workflow; browser E2E for Release 1 modules deferred. |

Status meanings: Passed means implemented and verified in the current local environment or existing automated tests. Not run means no claim is made.
