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

The OpenAPI document was not exported locally during this foundation task, so endpoint-specific request/response types should be verified against Swagger before feature integration. Placeholder types are isolated in `src/types` and API calls should go through `src/lib/api/client.ts`.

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
- `/professors` public placeholder
- `/courses` public placeholder
- `/placement` public placeholder
- `/login` public placeholder
- `/register` public placeholder
- `/profile` authenticated placeholder
- `/moderation` MODERATOR or ADMIN placeholder
- `/admin` ADMIN placeholder
