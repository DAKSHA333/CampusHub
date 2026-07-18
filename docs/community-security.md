# Community Security Design

Community is not implemented in Release 1.5B. This document defines the security architecture that Release 2 must follow.

## Goals

- Allow structured anonymous community participation without exposing real identity publicly.
- Preserve moderator traceability for abuse investigation.
- Prevent spam, poll abuse, replay, and anonymous-session farming.
- Keep confessions disabled until moderation and abuse controls are proven.

## Anonymous Session Lifecycle

```mermaid
sequenceDiagram
    participant Browser
    participant API
    participant Redis
    participant DB

    Browser->>API: Request anonymous session
    API->>API: Generate opaque session secret
    API->>DB: Store hashed session token and lifecycle metadata
    API->>Redis: Initialize rate-limit buckets
    API-->>Browser: HttpOnly anonymous-session cookie
    Browser->>API: Refresh anonymous session
    API->>DB: Verify hash and rotate token
    API->>DB: Revoke previous hash
    API-->>Browser: New HttpOnly cookie
```

## Token Hashing And Rotation

- Never store anonymous session tokens in plaintext.
- Store only a keyed hash or strong one-way hash.
- Rotate sessions on refresh.
- Revoke prior token hashes after rotation.
- Record created, last-used, revoked, and expires timestamps.
- Keep session IDs separate from public post IDs.

## Moderation Traceability

Anonymous content is anonymous to students, not invisible to moderation systems.

- Store a moderation-only anonymous session reference.
- Store IP-derived rate-limit keys in Redis with short TTLs, not permanent public records.
- Audit moderator actions against posts, comments, reports, and sessions.
- Do not expose session IDs through public API responses.

## Soft Deletion

- Posts, comments, and poll records should use soft deletion or moderation status fields.
- Public reads exclude deleted/hidden content.
- Moderator views can display hidden content with an audit trail.
- Hard deletion should be reserved for legal or retention-policy requirements.

## Reports And Abuse

- Anonymous and authenticated users may report community content.
- Duplicate active reports should be constrained per reporter/session and target.
- Reporting must not automatically delete content.
- Report workflows should reuse the existing moderation queue patterns where possible.

## Spam Resistance

- Apply Redis-backed rate limits to session issuance, post creation, comment creation, poll voting, reports, and media upload.
- Use stricter anonymous limits than authenticated limits.
- Add per-target limits for comments and poll votes.
- Add temporary cooldowns for repeated rejected content.

## Poll Abuse

- One vote per anonymous session or authenticated user per poll.
- Store vote uniqueness in the database with a final unique constraint.
- Rate-limit vote attempts by session and IP.
- Do not reveal raw voter identities.

## Ownership Model

- Authenticated content is owned by user ID.
- Anonymous content is owned by anonymous session ID.
- Ownership checks must occur in the service layer.
- Moderator/admin override must require an explicit existing role policy.

## Privacy Guarantees

- Public responses must not expose email, IP address, anonymous session token, reporter identity, or moderation-only linkage.
- Anonymous display names should be generated labels, not identifiers that allow cross-context tracking unless product policy explicitly supports it.
- Logs must not contain raw anonymous tokens.

## Redis Rate Limiting

Community must reuse the Release 1.5B rate-limit module and define policies for:

- anonymous session issuance
- anonymous session refresh
- post creation
- comment creation
- poll voting
- reports
- uploads

## Future WebSocket Auth

If Community later adds realtime updates:

- Authenticate WebSocket handshake with the same JWT or anonymous-session cookie validation.
- Apply connection and message rate limits.
- Do not trust client-supplied user/session IDs.
- Re-check authorization for room/topic subscriptions.
- Close revoked sessions promptly.

## Feature Flags

Initial Release 2 flags should remain:

```yaml
app:
  features:
    community: true
    confessions: false
```

Confessions should stay disabled until abuse controls, moderation visibility, and escalation paths are verified.

## Release 2A Implementation Notes

Release 2A implements pseudonymous Community sessions with `X-Community-Session`. Raw session tokens are generated with 256 bits of entropy, returned only on creation or rotation, and stored only as HMAC-SHA-256 hashes with a server-side pepper.

Community identities are pseudonymous, not guaranteed anonymous. Tokens must be treated like credentials and must not be copied into URLs, logs, screenshots, analytics, or public bug reports.

Ownership is based on the resolved Community session, not JWT user authentication. JWT users do not automatically own Community posts, comments, votes, or reports.

Full moderation processing remains a Release 2B responsibility.
