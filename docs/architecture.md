# CampusHub V1 Architecture

## High-Level System

```mermaid
flowchart LR
    Browser["Student/Moderator/Admin Browser"] --> Frontend["Next.js Frontend\nfrontend/"]
    Frontend -->|HTTPS JSON API| Backend["Spring Boot Backend\nsrc/main/java"]
    Backend -->|JDBC| Postgres["PostgreSQL\nFlyway-managed schema"]
    Backend --> Swagger["Swagger/OpenAPI\n/v3/api-docs"]
    Backend --> Actuator["Actuator Health\n/actuator/health"]
    Backend -. optional .-> Redis["Redis dependency\nnot required by V1 logic"]
    GitHub["GitHub Actions CI"] --> Backend
    GitHub --> Frontend
```

## Backend Modular Monolith

```mermaid
flowchart TB
    Common["common\nApiResponse, PageResponse"]
    Security["security/auth\nJWT, roles, refresh tokens"]
    User["user\nprofile"]
    Catalog["professor + course\ncatalog"]
    Review["review\nwrite/read/rating summary"]
    Placement["placement\ncompanies, entries, helpful votes"]
    Report["report\nuser reports + moderation"]
    Admin["admin\nuser management + analytics"]
    Audit["audit\nmoderation/admin records"]
    Persistence["repositories + JPA entities"]
    DB["PostgreSQL"]

    Security --> User
    Catalog --> Persistence
    Review --> Catalog
    Review --> Persistence
    Placement --> Persistence
    Report --> Review
    Report --> Placement
    Admin --> User
    Admin --> Audit
    Common --> Security
    Common --> User
    Common --> Catalog
    Common --> Review
    Common --> Placement
    Common --> Report
    Common --> Admin
    Persistence --> DB
```

## Current Database ER Diagram

```mermaid
erDiagram
    USERS ||--o{ REFRESH_TOKENS : owns
    USERS ||--o{ REVIEWS : writes
    USERS ||--o{ PLACEMENT_ENTRIES : contributes
    USERS ||--o{ HELPFUL_VOTES : casts
    USERS ||--o{ REPORTS : submits
    USERS ||--o{ AUDIT_LOGS : acts

    PROFESSORS ||--o{ PROFESSOR_COURSES : teaches
    COURSES ||--o{ PROFESSOR_COURSES : assigned
    PROFESSORS ||--o{ REVIEWS : receives
    COURSES ||--o{ REVIEWS : reviewed_for

    COMPANIES ||--o{ PLACEMENT_ENTRIES : has
    PLACEMENT_ENTRIES ||--o{ HELPFUL_VOTES : receives

    USERS {
      bigint id PK
      uuid uuid UK
      varchar email UK
      varchar role
      boolean enabled
      boolean verified
    }
    PROFESSORS {
      bigint id PK
      varchar full_name
      varchar department
      numeric average_rating
      integer review_count
    }
    COURSES {
      bigint id PK
      varchar code UK
      varchar title
      varchar department
    }
    REVIEWS {
      bigint id PK
      bigint user_id FK
      bigint professor_id FK
      bigint course_id FK
      varchar semester
      integer rating
      varchar status
    }
    COMPANIES {
      bigint id PK
      varchar name UK
      varchar industry
    }
    PLACEMENT_ENTRIES {
      bigint id PK
      bigint user_id FK
      bigint company_id FK
      varchar entry_type
      varchar status
      integer helpful_count
    }
    HELPFUL_VOTES {
      bigint id PK
      bigint user_id FK
      bigint placement_entry_id FK
    }
    REPORTS {
      bigint id PK
      bigint reporter_user_id FK
      varchar target_type
      bigint target_id
      varchar status
    }
```

Key constraints:

- One review per user/professor/course/semester.
- One helpful vote per user/placement entry.
- Rating and difficulty values are constrained to valid ranges.
- Report targets are polymorphic; active duplicate report protection is application-level.

## Authentication Sequence

```mermaid
sequenceDiagram
    participant U as User
    participant F as Next.js Frontend
    participant A as Auth Controller
    participant S as Auth Service
    participant DB as PostgreSQL

    U->>F: Submit login form
    F->>A: POST /auth/login
    A->>S: Validate credentials
    S->>DB: Load user and refresh-token state
    DB-->>S: User
    S-->>A: Access token + HttpOnly refresh cookie + user DTO
    A-->>F: ApiResponse<AuthenticationResponse>
    F-->>U: Authenticated session
```

## Review Submission Sequence

```mermaid
sequenceDiagram
    participant F as Frontend
    participant C as ReviewController
    participant S as ReviewService
    participant DB as PostgreSQL

    F->>C: POST /api/v1/professors/{id}/reviews with bearer token
    C->>S: Create review using authenticated user ID
    S->>DB: Verify professor and course
    S->>DB: Verify professor-course association
    S->>DB: Check duplicate review
    S->>DB: Insert review
    DB-->>S: Persisted review
    S-->>C: ReviewResponse
    C-->>F: 201 ApiResponse<ReviewResponse>
```

## Placement, Report, And Moderation Sequence

```mermaid
sequenceDiagram
    participant Student
    participant API as Backend API
    participant DB as PostgreSQL
    participant Mod as Moderator

    Student->>API: POST placement entry
    API->>DB: Save approved entry
    Student->>API: POST /api/v1/reports
    API->>DB: Save OPEN report
    Mod->>API: GET /api/v1/admin/moderation/reports
    API->>DB: Load queue
    Mod->>API: PATCH /api/v1/admin/moderation/reports/{id}
    API->>DB: Resolve report and write audit log
```

## Role And Authorization Matrix

| Area | Anonymous | STUDENT | MODERATOR | ADMIN |
| --- | --- | --- | --- | --- |
| Register/login/refresh/logout | Yes | Yes | Yes | Yes |
| Profile `/users/me` | No | Own profile | Own profile | Own profile |
| Professor/course read APIs | Yes | Yes | Yes | Yes |
| Review browsing/rating summary | Yes | Yes | Yes | Yes |
| Review create/update/delete | No | Owner only | Owner only | Owner only |
| Placement browsing | Yes | Yes | Yes | Yes |
| Placement entry create/update/delete | No | Owner only | Owner only | Owner only |
| Helpful vote POST/DELETE | No | Yes | Yes | Yes |
| Helpful vote GET | Yes | Yes | Yes | Yes |
| Report content | No | Yes | Yes | Yes |
| Moderation queue/resolution | No | No | Yes | Yes |
| Admin user management | No | No | No | Yes |
| Admin analytics | No | No | No | Yes |

Current implementation keeps owner-only update/delete behavior for reviews and placement entries; moderator/admin override is not added for those ownership flows.
