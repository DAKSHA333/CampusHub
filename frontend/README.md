# CampusHub Frontend

Next.js App Router frontend foundation for the CampusHub Spring Boot API.

## Stack

- Next.js with App Router
- TypeScript
- Tailwind CSS
- ESLint
- Vitest and Testing Library

## Environment

Copy `.env.example` to `.env.local` for local development if needed:

```bash
NEXT_PUBLIC_API_BASE_URL=http://localhost:8084
```

Do not put JWT secrets, database credentials, refresh-token secrets, or other server secrets in browser environment variables.

## Backend Contract

The frontend API layer is based on the backend DTOs in this repository:

- `ApiResponse<T>`: `{ success, message, data, errors, timestamp }`
- `PageResponse<T>`: `{ content, page, size, totalElements, totalPages, first, last }`

Endpoint-specific request/response types for authentication, catalog, reviews, placement, reports, admin, notes, events, marketplace, and feature flags are isolated in `src/types`. API calls go through `src/lib/api/client.ts`, with module helpers under `src/lib/api`.

## Auth Strategy

The backend returns the access token in JSON and transports refresh tokens through an HttpOnly cookie. The frontend token adapter in `src/lib/auth/token-adapter.ts` stores only the access-token session snapshot needed by the browser app.

This deliberately avoids `localStorage` and keeps token handling behind one adapter. `sessionStorage` remains readable by browser JavaScript, so keep access tokens short-lived, maintain strong XSS controls, and configure the refresh cookie as `Secure` on HTTPS deployments.

## Scripts

```bash
npm run dev
npm run lint
npm run typecheck
npm run test
npm run build
```

## Routes

- `/` public landing page
- `/professors` and `/courses`
- `/notes`, `/notes/[noteId]`, `/notes/new`
- `/events`, `/events/[eventId]`, `/events/new`, `/my-events`
- `/placement`, `/placement/companies/[companyId]`, `/placement/entries/[entryId]`, `/placement/new`
- `/marketplace`, `/marketplace/[listingId]`, `/marketplace/new`, `/marketplace/favorites`, `/my-listings`
- `/login` and `/register`
- `/profile`
- `/moderation` and `/moderation/reports/[reportId]` for MODERATOR or ADMIN
- `/admin`, `/admin/users/[userId]`, `/admin/analytics` for ADMIN
