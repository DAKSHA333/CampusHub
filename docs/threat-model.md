# CampusHub Threat Model

## Scope

This threat model covers CampusHub V1 plus Release 1.5 security hardening. Community anonymous sessions, open-ended confessions, and AI features are future work and must receive separate design review before implementation.

## Assets

- user accounts and profile data
- JWT access tokens and refresh-token cookies
- refresh-token database records
- role assignments for students, moderators, and admins
- professor reviews, placement entries, notes, events, marketplace listings, and reports
- moderation decisions and audit logs
- database credentials, JWT secrets, and deployment secrets

## Actors

- anonymous visitor
- authenticated student
- verified student
- content owner
- moderator
- admin
- malicious authenticated user
- external attacker
- compromised browser session

## Trust Boundaries

- Browser to Next.js frontend.
- Frontend to Spring Boot API over HTTP(S).
- Spring Boot API to PostgreSQL.
- Spring Boot API to optional Redis health/infrastructure dependency.
- GitHub Actions to repository and dependency ecosystems.
- Deployment provider to runtime environment variables.

## Primary Risks And Controls

### Token Replay And JWT Reuse

Risk: a stolen refresh token could be reused after logout or refresh.

Controls:

- refresh tokens are transported in an HttpOnly cookie
- refresh tokens are stored only as hashes
- login deletes previous refresh tokens for that user
- refresh rotates tokens by revoking the previous token
- logout revokes the matching stored token
- Release 1.5A adds token lifecycle tests for rotation, revocation, and logout behavior

### Authorization Bypass

Risk: write, admin, or moderator endpoints may be reachable without the intended role.

Controls:

- Spring Security route rules separate public reads from authenticated writes
- admin routes require `ADMIN`
- moderation routes require `ADMIN` or `MODERATOR`
- service methods enforce owner and role decisions for content changes
- Release 1.5A adds authorization boundary tests for anonymous public reads, protected writes, and admin/moderation access

### Browser Attack Surface

Risk: missing browser headers increase clickjacking, object injection, referrer leakage, or excess browser API exposure.

Controls:

- `X-Frame-Options: DENY`
- `X-Content-Type-Options: nosniff`
- `Referrer-Policy: no-referrer`
- conservative Content Security Policy for API responses
- restrictive Permissions Policy
- Release 1.5A adds header tests

### Vulnerable Dependencies

Risk: backend, frontend, or workflow dependencies may gain known vulnerabilities.

Controls:

- Dependabot for Maven, npm, and GitHub Actions
- CodeQL for Java and TypeScript/JavaScript
- security scan workflow with npm audit and OWASP dependency check
- branch protection should require security checks before merging team changes

### Malicious Uploads

Risk: uploaded files could contain malware, excessive content, or unsafe metadata.

Release 1.5B controls:

- storage abstraction
- local/test storage implementation
- content-type allowlist
- size limits
- extension validation
- archive/executable signature rejection
- PDF re-save sanitization

Remaining future controls:

- malware scanning hook
- private object storage policy for production cloud storage

### Abuse And Write Flooding

Risk: authenticated users may spam writes, votes, reports, or future anonymous community actions.

Current V1 controls:

- authentication required for writes
- database uniqueness constraints for duplicate-sensitive actions
- moderation/report workflows

Release 1.5B controls:

- Redis-backed rate limiting

Remaining future controls for Release 2:

- anonymous session quotas
- moderator controls for anonymous community content
- audit events for abuse-sensitive actions

## Release 2 Security Design Notes

Before Community starts, design and review:

- anonymous session issuance, refresh, revocation, and device limits
- rate limits per anonymous session, user, IP, and target
- poll vote uniqueness and replay protection
- report and moderation actions for anonymous content
- soft deletion and audit log retention
- feature flags for community and confessions

Release 1.5B design status: see [community-security.md](community-security.md). Implementation remains Future Work.

## AI Security Design Notes

Before AI features start, design and review:

- prompt-injection handling
- model-output labeling
- private-data exclusion rules
- abuse reporting for generated summaries
- moderation and audit of AI-assisted actions

Release 1.5B design status: see [ai-security.md](ai-security.md). Implementation remains Future Work.

## Mitigation Matrix

| Threat | Status | Code/Test Evidence |
| --- | --- | --- |
| Refresh-token replay after logout or refresh | Mitigated | `AuthenticationServiceImpl`, `AuthenticationServiceImplTest`. |
| Anonymous write access to protected APIs | Mitigated | `SecurityConfig`, `AuthorizationBoundaryTest`. |
| Clickjacking, object embedding, referrer leakage | Mitigated | `SecurityConfig`, `SecurityHeadersTest`. |
| Malicious upload content | Mitigated | `NoteUploadValidator`, `PdfSanitizer`, `NoteUploadValidatorTest`. |
| User-controlled storage paths | Mitigated | `LocalStorageService`, generated UUID storage names, traversal tests. |
| Login/write/upload flooding | Partially Mitigated | `RateLimitFilter`, `RateLimitService`, rate-limit tests. Production policies may need tuning after staging traffic. |
| Vulnerable dependencies | Partially Mitigated | Dependabot, CodeQL, `security-scan.yml`, `npm audit`. OWASP dependency check is configured for CI. |
| Browser security regression | Partially Mitigated | `frontend/e2e/security/security.spec.ts`, `security-e2e.yml`. |
| Community anonymous session abuse | Partially Mitigated | Release 2A adds HMAC-hashed anonymous session tokens, rotation, revocation, owner-only writes, duplicate vote/report constraints, and Community rate limits. Full moderation is Release 2B. |
| AI prompt injection or secret leakage | Future Work | `docs/ai-security.md`; no AI code in Release 1.5B. |

## Release 2A Community Addendum

Community introduces pseudonymous sessions and user-generated text content. Primary mitigations now include HMAC token hashing, token rotation and revocation, public UUID identifiers, owner-only content mutation, soft deletion, duplicate vote/report constraints, feature-flag gating, and Community-specific rate-limit buckets.

Residual risks deferred to Release 2B include full moderation workflows, abuse escalation, moderator audit views, and advanced automated content analysis.
