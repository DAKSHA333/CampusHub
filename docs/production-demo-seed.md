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
