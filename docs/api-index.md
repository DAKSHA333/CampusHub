# CampusHub V1 API Index

Swagger UI is authoritative for request/response schemas:

- Local Swagger UI: `http://localhost:8080/swagger-ui.html`
- Local OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Export OpenAPI JSON:

```powershell
Invoke-WebRequest http://localhost:8080/v3/api-docs -OutFile docs/openapi-v1.json
```

Do not commit exported OpenAPI unless the team wants a frozen contract snapshot for a release.

## Authentication

| Method | Path | Access | Notes |
| --- | --- | --- | --- |
| POST | `/auth/register` | Public | Creates STUDENT account, returns an access token, and sets the HttpOnly refresh cookie. |
| POST | `/auth/login` | Public | Returns an access token and sets the HttpOnly refresh cookie. |
| POST | `/auth/refresh` | Public with refresh cookie | Rotates the refresh cookie and returns a new access token. |
| POST | `/auth/logout` | Public with refresh cookie | Revokes the refresh token and expires the refresh cookie. |

## Users/Profile

| Method | Path | Access | Notes |
| --- | --- | --- | --- |
| GET | `/users/me` | Authenticated | Current user profile. |
| PUT | `/users/me` | Authenticated | Update current user profile fields. |

## Professors/Courses

| Method | Path | Access | Notes |
| --- | --- | --- | --- |
| GET | `/api/v1/professors` | Public | Pageable; optional department and name filters. |
| GET | `/api/v1/professors/{id}` | Public | Professor detail. |
| GET | `/api/v1/professors/{id}/courses` | Public | Pageable associated courses. |
| GET | `/api/v1/courses` | Public | Pageable; optional department/search filters. |
| GET | `/api/v1/courses/{id}` | Public | Course detail. |

## Feature Flags

| Method | Path | Access | Notes |
| --- | --- | --- | --- |
| GET | `/api/v1/features` | Public | Safe module availability flags used by frontend navigation. |

## Notes

| Method | Path | Access | Notes |
| --- | --- | --- | --- |
| GET | `/api/v1/notes` | Public | Pageable active notes; optional courseId/search/fileType filters. |
| GET | `/api/v1/notes/{id}` | Public | Active note metadata. |
| POST | `/api/v1/notes` | Verified authenticated | Create note metadata for an existing course. |
| PUT | `/api/v1/notes/{id}` | Uploader, MODERATOR, or ADMIN | Update note metadata. |
| DELETE | `/api/v1/notes/{id}` | Uploader, MODERATOR, or ADMIN | Soft-removes the note. |
| POST | `/api/v1/notes/{id}/ratings` | Verified authenticated | Create or update current user's rating. |
| PUT | `/api/v1/notes/{id}/ratings` | Verified authenticated | Update current user's rating. |
| POST | `/api/v1/notes/{id}/downloads` | Verified authenticated | Records download audit row and returns file URL. |

## Events

| Method | Path | Access | Notes |
| --- | --- | --- | --- |
| GET | `/api/v1/events` | Public | Pageable upcoming events by default; optional from/to/status/search filters. |
| GET | `/api/v1/events/{id}` | Public | Event detail with safe RSVP summary. |
| POST | `/api/v1/events` | Verified authenticated | Create event; organizer is current user. |
| PUT | `/api/v1/events/{id}` | Organizer, MODERATOR, or ADMIN | Update event. |
| DELETE | `/api/v1/events/{id}` | Organizer, MODERATOR, or ADMIN | Cancels event without hard deletion. |
| POST | `/api/v1/events/{id}/rsvps` | Verified authenticated | RSVP if event is open and capacity remains. |
| DELETE | `/api/v1/events/{id}/rsvps/me` | Verified authenticated | Cancels current user's RSVP. |
| GET | `/api/v1/events/{id}/rsvps` | Organizer, MODERATOR, or ADMIN | Detailed RSVP list. |
| GET | `/api/v1/users/me/events` | Authenticated | Events organized by current user. |

## Reviews

| Method | Path | Access | Notes |
| --- | --- | --- | --- |
| GET | `/api/v1/professors/{professorId}/reviews` | Public | Pageable; optional course/semester filters. |
| GET | `/api/v1/reviews/{reviewId}` | Public | Visible review detail. |
| GET | `/api/v1/professors/{professorId}/rating-summary` | Public | Aggregated visible ratings. |
| POST | `/api/v1/professors/{professorId}/reviews` | Authenticated | Create owner review. |
| PUT | `/api/v1/reviews/{reviewId}` | Owner | Update owner review. |
| DELETE | `/api/v1/reviews/{reviewId}` | Owner | Delete owner review. |

## Placement

| Method | Path | Access | Notes |
| --- | --- | --- | --- |
| GET | `/api/v1/placement/companies` | Public | Pageable; optional search. |
| GET | `/api/v1/placement/companies/{companyId}` | Public | Company detail. |
| POST | `/api/v1/placement/companies/{companyId}/entries` | Authenticated | Create placement entry. |
| GET | `/api/v1/placement/companies/{companyId}/entries` | Public | Pageable; optional type/role/year/difficulty filters. |
| GET | `/api/v1/placement/entries/{entryId}` | Public | Placement entry detail. |
| PUT | `/api/v1/placement/entries/{entryId}` | Owner | Update owner entry. |
| DELETE | `/api/v1/placement/entries/{entryId}` | Owner | Delete owner entry. |

## Helpful Votes

| Method | Path | Access | Notes |
| --- | --- | --- | --- |
| POST | `/api/v1/placement/entries/{entryId}/helpful` | Authenticated | Idempotently adds current user's vote. |
| DELETE | `/api/v1/placement/entries/{entryId}/helpful` | Authenticated | Idempotently removes current user's vote. |
| GET | `/api/v1/placement/entries/{entryId}/helpful` | Public | Count plus current-user state when authenticated. |

## Marketplace

| Method | Path | Access | Notes |
| --- | --- | --- | --- |
| GET | `/api/v1/marketplace/listings` | Public | Pageable active listings by default; optional category/condition/price/location/search/status filters. |
| GET | `/api/v1/marketplace/listings/{id}` | Public | Listing detail; contact value is redacted unless current user is verified. |
| POST | `/api/v1/marketplace/listings` | Verified authenticated | Create listing; seller is current user. |
| PUT | `/api/v1/marketplace/listings/{id}` | Seller, MODERATOR, or ADMIN | Update listing. |
| DELETE | `/api/v1/marketplace/listings/{id}` | Seller, MODERATOR, or ADMIN | Closes listing without hard deletion. |
| PATCH | `/api/v1/marketplace/listings/{id}/status` | Seller, MODERATOR, or ADMIN | Sets ACTIVE/SOLD/CLOSED/REMOVED. |
| POST | `/api/v1/marketplace/listings/{id}/favorites` | Verified authenticated | Idempotently favorites listing. |
| DELETE | `/api/v1/marketplace/listings/{id}/favorites` | Verified authenticated | Idempotently removes favorite. |
| GET | `/api/v1/users/me/marketplace-listings` | Authenticated | Current user's listings. |
| GET | `/api/v1/users/me/marketplace-favorites` | Authenticated | Current user's favorite listings. |

## Reports

| Method | Path | Access | Notes |
| --- | --- | --- | --- |
| POST | `/api/v1/reports` | Authenticated | Report REVIEW or PLACEMENT_ENTRY target. |

## Moderation

| Method | Path | Access | Notes |
| --- | --- | --- | --- |
| GET | `/api/v1/admin/moderation/reports` | MODERATOR or ADMIN | Pageable queue. |
| GET | `/api/v1/admin/moderation/reports/{reportId}` | MODERATOR or ADMIN | Report detail. |
| PATCH | `/api/v1/admin/moderation/reports/{reportId}` | MODERATOR or ADMIN | Resolve/reject report. |

## Admin Users

| Method | Path | Access | Notes |
| --- | --- | --- | --- |
| GET | `/api/v1/admin/users` | ADMIN | Pageable/filterable user list. |
| GET | `/api/v1/admin/users/{userId}` | ADMIN | User detail. |
| PATCH | `/api/v1/admin/users/{userId}/role` | ADMIN | Change role with safeguards. |
| PATCH | `/api/v1/admin/users/{userId}/status` | ADMIN | Enable/suspend with safeguards. |

## Analytics

| Method | Path | Access | Notes |
| --- | --- | --- | --- |
| GET | `/api/v1/admin/analytics/summary` | ADMIN | Optional date range; aggregate counts. |

## Response Codes

Common representative responses:

- `200`: Successful read/update/action.
- `201`: Successful create.
- `204`: Successful delete where configured.
- `400`: Validation or unsupported parameter.
- `401`: Authentication required or invalid token/credentials.
- `403`: Authenticated but not authorized.
- `404`: Resource not found.
- `409`: Duplicate or state conflict.
- `503`: Feature disabled.
