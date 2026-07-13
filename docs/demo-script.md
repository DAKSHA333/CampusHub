# CampusHub V1 Demo Script

Target length: 5 to 7 minutes.

## Local Demo Preparation

1. Start PostgreSQL and ensure the `campushub` database exists.
2. Run the backend with demo data:

```powershell
$env:SPRING_PROFILES_ACTIVE="demo"
$env:SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/campushub"
$env:SPRING_DATASOURCE_USERNAME="campushub"
$env:SPRING_DATASOURCE_PASSWORD="change_me"
$env:APP_JWT_SECRET="local-demo-only-secret-local-demo-only-secret-local-demo-only-123"
$env:APP_JWT_ISSUER="CampusHub"
$env:APP_JWT_ACCESS_TOKEN_TTL="15m"
$env:APP_JWT_REFRESH_TOKEN_TTL="7d"
$env:APP_CORS_ALLOWED_ORIGINS="http://localhost:3000"
$env:SERVER_PORT="8080"
mvn spring-boot:run
```

3. Start the frontend:

```powershell
cd frontend
npm ci
npm run dev
```

4. Open `http://localhost:3000`.

Development-only demo accounts:

| Role | Email | Password |
| --- | --- | --- |
| Student | `demo.student@campushub.local` | `CampusHubDemo123!` |
| Moderator | `demo.moderator@campushub.local` | `CampusHubDemo123!` |
| Admin | `demo.admin@campushub.local` | `CampusHubDemo123!` |

These accounts are seeded only with the explicit `demo` profile and are blocked by `@Profile("demo & !prod")`.

## Demo Flow

1. Open landing page
   - Expected: CampusHub home loads and navigation is visible.
   - Fallback: If frontend is unavailable, open Swagger at `http://localhost:8080/swagger-ui.html`.

2. Register/login as a student
   - Use the seeded student account or register a new fictional student.
   - Expected: authenticated navigation/profile access becomes available.

3. View/edit profile
   - Open profile and change a harmless field such as phone or year.
   - Expected: save succeeds and profile reflects the update.

4. Browse professor/course catalog
   - Open professors and courses.
   - Search for `Asha`, `CSE201`, or `Data`.
   - Expected: seeded professor/course data appears.

5. Submit and view a review
   - Open a professor detail, select an associated course, submit a fictional review.
   - Expected: review appears in the review list and rating summary updates.
   - Fallback: If duplicate review conflict appears, show the existing seeded reviews.

6. Browse placement companies
   - Open Placement, choose `Acme Cloud Labs`.
   - Expected: OA, interview, and experience-style content is available across seeded companies.

7. Create an entry and cast a helpful vote
   - Add a fictional placement entry.
   - Open an entry and vote helpful.
   - Expected: helpful count/state changes.

8. Report content
   - Report a review or placement entry.
   - Expected: report submission succeeds; content remains visible until moderation.

9. Switch to moderator and resolve the report
   - Logout/login as `demo.moderator@campushub.local`.
   - Open moderation queue and resolve the pending report.
   - Expected: report moves to resolved/rejected state according to action.

10. Switch to admin and show user management and analytics
    - Logout/login as `demo.admin@campushub.local`.
    - Open admin users and analytics.
    - Expected: user counts and content metrics are nonzero.

11. Show Swagger, tests, CI, and architecture
    - Swagger: `http://localhost:8080/swagger-ui.html`
    - Architecture: `docs/architecture.md`
    - CI: `.github/workflows/ci.yml`
    - Test report: `docs/v1-test-report.md`

## Reset Or Reseed

The seeder is idempotent. Restarting the backend with `SPRING_PROFILES_ACTIVE=demo` reuses existing seeded records and fills missing ones.

For a fully clean local reset:

```sql
DROP SCHEMA public CASCADE;
CREATE SCHEMA public;
```

Then restart the backend with the `demo` profile so Flyway migrates and demo data is inserted again.

Never run this reset against shared or production databases.
