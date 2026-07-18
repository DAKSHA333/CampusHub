# CampusHub Release 2A Community Core Report

Status: implemented as a secure foundation for Release 2B moderation and abuse prevention.

## Scope Completed

- Community feature flag under `app.features.community`.
- Flyway V5 schema for anonymous sessions, posts, comments, poll options, poll votes, and Community reports.
- Pseudonymous anonymous-session lifecycle: creation, `X-Community-Session` authentication, rotation, revocation, and expiration checks.
- HMAC-SHA-256 token hashing with a server-side pepper.
- Generated display names and avatar seeds.
- Community post feed, detail, create, update, and soft delete.
- One-level comments and replies.
- Poll creation through post creation.
- One vote per session per poll.
- Basic report intake for posts and comments.
- Community-specific rate-limit policies using the Release 1.5 limiter.
- Frontend Community feed, create-post page, detail page, poll voting, comments, reporting, and session UX.
- Backend integration tests and frontend API tests.
- Playwright security smoke coverage extended for Community.

## API Overview

- `POST /api/v1/community/sessions`
- `GET /api/v1/community/sessions/current`
- `POST /api/v1/community/sessions/rotate`
- `DELETE /api/v1/community/sessions/current`
- `GET /api/v1/community/posts`
- `POST /api/v1/community/posts`
- `GET /api/v1/community/posts/{postId}`
- `PATCH /api/v1/community/posts/{postId}`
- `DELETE /api/v1/community/posts/{postId}`
- `GET /api/v1/community/posts/{postId}/comments`
- `POST /api/v1/community/posts/{postId}/comments`
- `PATCH /api/v1/community/comments/{commentId}`
- `DELETE /api/v1/community/comments/{commentId}`
- `POST /api/v1/community/posts/{postId}/votes`
- `POST /api/v1/community/reports`

## Security Model

Community sessions are separate from JWT authentication. A normal logged-in CampusHub user does not automatically own Community content. Community write operations require the `X-Community-Session` header. Raw anonymous tokens are returned only on creation and rotation, are treated as credentials, and are never stored in the database.

Community identities are pseudonymous, not guaranteed anonymous.

## Rate Limits

Configured policy buckets:

- `community-session`
- `community-post`
- `community-comment`
- `community-vote`
- `community-report`

The implementation reuses the existing Redis-backed rate limiter with bounded in-memory fallback.

## Data Integrity

- Public UUID identifiers are exposed instead of internal database IDs.
- Posts and comments use soft deletion.
- Poll votes enforce one vote per anonymous session per poll with a database unique constraint.
- Duplicate open reports from the same session for the same target return conflict.

## Mermaid Diagrams

```mermaid
sequenceDiagram
    participant Browser
    participant API
    participant Database
    Browser->>API: POST /api/v1/community/sessions
    API->>API: Generate random token and display name
    API->>Database: Store HMAC token hash only
    API-->>Browser: Return raw token once
    Browser->>API: X-Community-Session header
    API->>Database: Lookup token hash
    API-->>Browser: Community response
```

```mermaid
flowchart TD
    A["Request with X-Community-Session"] --> B["Resolve CommunityPrincipal"]
    B --> C["Load target post/comment"]
    C --> D{"Session owns content?"}
    D -- "yes" --> E["Allow edit/delete"]
    D -- "no" --> F["403 COMMUNITY_NOT_OWNER"]
```

```mermaid
flowchart TD
    A["Vote request"] --> B["Validate session"]
    B --> C["Load active poll"]
    C --> D["Validate option belongs to poll"]
    D --> E{"Existing vote?"}
    E -- "yes" --> F["409 COMMUNITY_ALREADY_VOTED"]
    E -- "no" --> G["Insert vote and increment counts"]
```

```mermaid
sequenceDiagram
    participant Browser
    participant API
    participant Database
    Browser->>API: POST /sessions/rotate with old token
    API->>Database: Validate old token hash
    API->>API: Generate new token
    API->>Database: Replace stored hash
    API-->>Browser: Return new token
```

## Known Limitations

- Full moderation dashboard, report assignment, moderator notes, and automated abuse handling are deferred to Release 2B.
- Community attachments, reactions, notifications, direct messaging, AI features, and confessions are not implemented in 2A.
- Display names are generated from a safe local word list, not a dedicated identity service.
- Feed poll option loading is simple and appropriate for the current page size; grouped projections can be added if feed volume grows.
- The Playwright Community test is smoke coverage, not exhaustive browser-level abuse testing.

## Deferred To Release 2B

- Full moderation queue for Community reports.
- Moderator hide/lock workflows.
- Abuse-rate escalation and moderator audit views.
- Advanced report lifecycle.
- Anonymous-session abuse analytics.
