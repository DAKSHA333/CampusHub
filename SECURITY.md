# CampusHub Security Policy

## Supported Versions

CampusHub V1 is the currently supported source-code release line. Security fixes are prioritized on `main` until a separate maintenance branch is created.

## Reporting A Vulnerability

Do not open public issues for suspected vulnerabilities. Use GitHub private vulnerability reporting if it is enabled for the repository, or contact the repository owner through a private channel.

Please include:

- affected module or endpoint
- reproduction steps
- expected and observed behavior
- impact assessment
- any logs or screenshots with secrets removed

Do not include real credentials, JWTs, database exports, private keys, or personal data in reports.

## Security Baseline

- Authentication uses short-lived JWT access tokens and HttpOnly refresh-token cookies.
- Refresh tokens are stored server-side as hashes and are rotated on refresh.
- Admin and moderator endpoints are role-protected by Spring Security and service-layer checks.
- Browser hardening headers are configured for API responses.
- GitHub Actions runs tests and builds; CodeQL and dependency scanning are configured for security visibility.
- Dependabot is configured for Maven, npm, and GitHub Actions updates.

## Mitigation Status

| Threat | Status | Mitigation Evidence |
| --- | --- | --- |
| Refresh-token replay | Mitigated | Hashed refresh tokens, rotation/revocation service tests, logout revocation tests. |
| Authorization bypass | Mitigated | Spring Security route rules, owner/role service checks, authorization boundary tests. |
| Missing browser headers | Mitigated | Security header configuration and `SecurityHeadersTest`. |
| Vulnerable dependencies | Partially Mitigated | Dependabot, CodeQL, npm audit, security-scan workflow. OWASP local scan can be long-running and is verified in CI. |
| Malicious note uploads | Mitigated | Tika detection, generated names, size/type checks, blocked signatures, PDF re-save sanitization, upload tests. |
| Write spam and brute force | Partially Mitigated | Redis-backed rate-limit filter with bounded memory fallback and tests. More production tuning is expected after staging telemetry. |
| Browser-level regressions | Partially Mitigated | Playwright security smoke tests and CI workflow. Full authenticated ownership E2E expansion remains future work. |
| Anonymous community abuse | Future Work | Design documented in `docs/community-security.md`; implementation deferred to Release 2. |
| AI prompt injection and leakage | Future Work | Design documented in `docs/ai-security.md`; implementation deferred. |

## Secrets And Configuration

Committed `.env.example` files contain placeholders only. Production secrets must be configured in the deployment provider or a secret manager.

Never commit:

- real `.env` files
- database credentials
- JWT secrets
- API tokens
- provider keys
- build output
- logs or local test artifacts

## Release 1.5A Scope

Release 1.5A focuses on fast hardening: headers, dependency scanning, CodeQL, Dependabot, token lifecycle tests, authorization boundary tests, branch-protection guidance, and threat-model documentation.

Release 1.5B adds secure note uploads, Redis-backed write-rate limiting, browser-level security E2E tests, anonymous-community security design, and AI prompt-injection design.

## Community Sessions

Release 2A implements pseudonymous Community sessions that are separate from JWT user login. Clients send the anonymous credential in `X-Community-Session`. Raw Community session tokens are returned only during creation and rotation and are stored server-side only as HMAC-SHA-256 hashes with a server-side pepper.

Community identities are pseudonymous, not guaranteed anonymous. Do not include Community tokens in URLs, screenshots, logs, analytics events, or support tickets.
