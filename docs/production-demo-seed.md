# Production Demo Seed

CampusHub includes a guarded one-time production showcase seed for hackathon demos.

It is disabled by default and only runs under the `prod` Spring profile when both environment variables are present:

```text
APP_PRODUCTION_DEMO_SEED_ENABLED=true
APP_PRODUCTION_DEMO_SEED_CONFIRM=I_UNDERSTAND
```

The seed is idempotent. Running it more than once reuses the same demo records instead of creating duplicates.

## Render One-Time Run

1. Open the Render backend service.
2. Add these environment variables:

   ```text
   APP_PRODUCTION_DEMO_SEED_ENABLED=true
   APP_PRODUCTION_DEMO_SEED_CONFIRM=I_UNDERSTAND
   ```

3. Trigger a manual deploy or restart the service.
4. Check logs for:

   ```text
   Production demo seed completed
   ```

5. Remove or set these variables immediately after the successful run:

   ```text
   APP_PRODUCTION_DEMO_SEED_ENABLED=false
   APP_PRODUCTION_DEMO_SEED_CONFIRM=
   ```

6. Redeploy or restart once more so the service returns to normal disabled startup.

Do not leave the seed enabled after the demo data has been created.

## Local One-Time Run Against Neon

For production-like seeding, run the backend locally as a normal web application against Neon. Use the same production environment values you already use for Render, then add the one-time seed flags:

```powershell
$env:SPRING_PROFILES_ACTIVE="prod"
$env:SPRING_DATASOURCE_URL="<Neon JDBC URL>"
$env:SPRING_DATASOURCE_USERNAME="<Neon username>"
$env:SPRING_DATASOURCE_PASSWORD="<Neon password>"
$env:APP_JWT_SECRET="<production JWT secret>"
$env:APP_JWT_ISSUER="CampusHub"
$env:APP_JWT_ACCESS_TOKEN_TTL="15m"
$env:APP_JWT_REFRESH_TOKEN_TTL="7d"
$env:APP_CORS_ALLOWED_ORIGINS="https://campus-hub-rouge.vercel.app"
$env:APP_PRODUCTION_DEMO_SEED_ENABLED="true"
$env:APP_PRODUCTION_DEMO_SEED_CONFIRM="I_UNDERSTAND"

mvn spring-boot:run
```

The application starts Tomcat normally, then schedules the seed after startup so the web port is not blocked by seed work. After the command logs `Production demo seed completed`, clear the seed variables:

```powershell
Remove-Item Env:\APP_PRODUCTION_DEMO_SEED_ENABLED
Remove-Item Env:\APP_PRODUCTION_DEMO_SEED_CONFIRM
```

Do not paste real secrets into source files, shell history screenshots, issue comments, or chat messages.
