# BAY Parfume production acceptance checklist

Use this checklist before showing the project to the business owner or deploying it to a VPS.

## Security

- [ ] `.env`, `.env.server`, real JWT secrets, DB passwords, Telegram tokens and webhook secrets are not committed.
- [ ] Release archive was created by `scripts/create-release-archive.ps1` or `scripts/create-release-archive.sh`.
- [ ] Release archive passes `scripts/verify-release-archive.ps1` or `scripts/verify-release-archive.sh`.
- [ ] Any credentials previously sent in an archive were revoked and rotated.
- [ ] `APP_PRODUCTION_MODE=true` on the server.
- [ ] `JWT_SECRET` is generated randomly and is at least 64 characters long.
- [ ] `TELEGRAM_REGISTRATION_SECRET_REQUIRED=true`.
- [ ] `TELEGRAM_WEBHOOK_SECRET_REQUIRED=true`.
- [ ] `CORS_ALLOWED_ORIGINS` contains only the real frontend origin.
- [ ] `POST /api/auth/login` returns `429` after too many failed attempts from the same IP/email pair.
- [ ] `POST /api/telegram/webhook` returns `429` after too many requests from the same IP.
- [ ] Disabled users cannot login.
- [ ] TRADER receives `403` on `/api/admin/**`, `/api/reports/**`, `/api/expenses/**`, `/api/audit-log/**`.

## Backend

- [ ] `./mvnw clean compile` passes on Linux/macOS or `.\mvnw.cmd clean compile` passes on Windows.
- [ ] `./mvnw test` or `.\mvnw.cmd test` passes.
- [ ] Liquibase applies all changesets on a clean PostgreSQL database.
- [ ] Swagger opens at `/swagger-ui.html`.
- [ ] `GET /api/health` returns `UP`.
- [ ] Access token expires according to `JWT_TTL_MINUTES`.
- [ ] Refresh token rotation works.
- [ ] Logout revokes refresh token.

## Frontend

- [ ] `cd frontend && npm install && npm run lint && npm run test && npm run build` passes.
- [ ] ADMIN sees Cash, Warehouse, Admin, Profile.
- [ ] TRADER sees only Cash, Warehouse, Profile.
- [ ] Forbidden page is displayed if a TRADER is forced into an admin-only page.
- [ ] Registration requests can be filtered by status.
- [ ] Rejection reason is required in the web UI.
- [ ] Worker role can be changed from the Workers page.
- [ ] Errors and success messages are visible to the user.

## Telegram

- [ ] Bot `/start` and `/register` start registration.
- [ ] Bot collects full name, phone, email and desired role.
- [ ] ADMIN receives notification for a new request.
- [ ] User receives approval/rejection notification.
- [ ] Password setup link opens the web page, not Telegram Mini App.
- [ ] Bot does not implement warehouse, cash register, reports or admin tables.

## Inventory and sales

- [ ] ADMIN can create perfume.
- [ ] ADMIN can edit perfume.
- [ ] ADMIN can archive/restore perfume.
- [ ] TRADER cannot create, edit, archive or restore perfume through backend API.
- [ ] Sale cannot be created without an open shift.
- [ ] Sale creation and cash-shift closing acquire the same pessimistic row lock before checking shift status.
- [ ] `CashShiftRepositoryConcurrencyTest` runs with Docker and confirms that sale and close cannot both pass the OPEN-state check concurrently.
- [ ] Sale cannot sell more than current stock.
- [ ] Sale decreases stock atomically.
- [ ] Sale item stores price at sale.
- [ ] Low stock notification is sent after sale.
- [ ] TRADER sees only own sales from `GET /api/sales`.
- [ ] TRADER cannot read another trader's sale by id.

## Cash and reports

- [ ] Cash shift can be opened.
- [ ] Second open cash shift is rejected.
- [ ] TRADER cannot close another trader's shift.
- [ ] Cash shift close calculates expected cash.
- [ ] ADMIN receives Telegram notification after close.
- [ ] Daily report includes sales, expenses and net result.
- [ ] TRADER cannot access admin reports.

## Database

- [ ] Foreign keys exist for sales, sale_items, cash_shifts, expenses, refresh tokens and password setup tokens.
- [ ] Check constraints prevent negative money and invalid quantities.
- [ ] Indexes exist for sales by trader/date, sales by shift/date, registration status/date and low-stock read model.
- [ ] PostgreSQL backup command was tested.
- [ ] PostgreSQL restore command was tested on a non-production database.

## Deployment

- [ ] `docker compose -f docker-compose.server.yml --env-file .env.server up --build -d` starts all services.
- [ ] Backend healthcheck is healthy.
- [ ] Frontend healthcheck is healthy.
- [ ] PostgreSQL volume is persistent.
- [ ] Logs are readable with `docker compose logs -f backend`.
- [ ] Backup is scheduled outside the application container.
