# Production-ready patch notes

This patch closes the most dangerous production gaps found during the audit of `BAY parfume project v2.0`.

## Fixed

- Added release packaging guidance and script so real `.env` and `.env.server` files are excluded from release archives. Existing local secret files must be deleted locally and rotated manually.
- Cash shifts are now unique per user: one open shift per `opened_by_user_id`, not one global open shift for the whole database.
- `GET /api/cash-shifts/current` now returns the current authenticated user's open shift.
- A `TRADER` can create sales only inside their own open cash shift. `ADMIN` keeps administrative access.
- Expenses attach only to the current ADMIN user's open shift, not an arbitrary globally open shift.
- Sale price is now required to be greater than zero in DTO validation and database constraints.
- Release archive script excludes `.git`, local env files, build outputs and dependencies.

## Required checks after applying

```bash
./mvnw clean test
cd frontend
npm install
npm run lint
npm run test
npm run build
```

On Windows use `mvnw.cmd`.
