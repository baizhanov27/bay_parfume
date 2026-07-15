# BAY Parfume v2.0 deployment guide

## 1. Prepare VPS

Install Docker and Docker Compose plugin on the VPS. Open only required ports:

- `22/tcp` for SSH;
- `80/tcp` for HTTP;
- `443/tcp` if TLS reverse proxy is added.

Do not expose PostgreSQL to the public internet. Keep it inside the Docker network or behind a private firewall.

## 2. Configure environment

```bash
cp .env.server.example .env.server
nano .env.server
```

Required production values:

```properties
APP_PRODUCTION_MODE=true
FRONTEND_ORIGIN=https://your-domain.example
POSTGRES_PASSWORD=<strong-db-password>
JWT_SECRET=<64-plus-random-characters>
JWT_TTL_MINUTES=60
JWT_REFRESH_TTL_DAYS=30
TELEGRAM_BOT_TOKEN=<telegram-bot-token>
TELEGRAM_ADMIN_CHAT_IDS=<admin-chat-id-or-comma-list>
TELEGRAM_REGISTRATION_SECRET_REQUIRED=true
TELEGRAM_REGISTRATION_SECRET=<random-secret>
TELEGRAM_WEBHOOK_SECRET_REQUIRED=true
TELEGRAM_WEBHOOK_SECRET=<random-secret>
INITIAL_ADMIN_EMAIL=<first-admin-email>
INITIAL_ADMIN_PASSWORD=<first-admin-password>
```

## 3. Start services

```bash
docker compose -f docker-compose.server.yml --env-file .env.server up --build -d
```

## 4. Check health

```bash
docker compose -f docker-compose.server.yml --env-file .env.server ps
docker compose -f docker-compose.server.yml --env-file .env.server logs -f backend
curl http://localhost/api/health
```

Frontend should open at:

```text
http://SERVER_IP/
```

Swagger should open at:

```text
http://SERVER_IP/swagger-ui.html
```

## 5. Backup PostgreSQL

```bash
docker exec bay-parfume-postgres pg_dump -U "$POSTGRES_USER" "$POSTGRES_DB" > bay_parfume_backup.sql
```

If shell variables are not available outside compose, use values from `.env.server` directly:

```bash
docker exec bay-parfume-postgres pg_dump -U bay_user bay_parfume > bay_parfume_backup.sql
```

## 6. Restore PostgreSQL

```bash
cat bay_parfume_backup.sql | docker exec -i bay-parfume-postgres psql -U bay_user bay_parfume
```

## 7. Update deployment

```bash
git pull
docker compose -f docker-compose.server.yml --env-file .env.server up --build -d
```

## 8. Rollback

```bash
git checkout <previous-good-commit>
docker compose -f docker-compose.server.yml --env-file .env.server up --build -d
```

Restore database only if the release changed data in an incompatible way.

## 9. Manual production smoke test

1. Login as ADMIN.
2. Check ADMIN navigation: Cash, Warehouse, Admin, Profile.
3. Check admin sections: registration requests, reports, workers, expenses, audit log, settings.
4. Login as TRADER.
5. Confirm TRADER cannot see/open admin sections.
6. Create perfume as ADMIN.
7. Open cash shift.
8. Create sale as TRADER.
9. Confirm stock decreases.
10. Add expense as ADMIN.
11. Close cash shift.
12. Check daily report and audit log.
13. Disable TRADER and confirm login is blocked.
14. Check Telegram notifications for registration, disabled login, low stock, expense and cash close events.

## Production hardening checklist added in production patch

### VPS preparation

```bash
sudo apt update
sudo apt install -y ca-certificates curl gnupg git
curl -fsSL https://get.docker.com | sh
sudo usermod -aG docker "$USER"
```

Log out and log in again after adding the user to the docker group.

### First deployment

```bash
git clone <repo-url> bay-parfume
cd bay-parfume
cp .env.server.example .env.server
nano .env.server

docker compose -f docker-compose.server.yml --env-file .env.server up --build -d
```

Check services:

```bash
docker compose -f docker-compose.server.yml --env-file .env.server ps
docker compose -f docker-compose.server.yml --env-file .env.server logs -f backend
docker compose -f docker-compose.server.yml --env-file .env.server logs -f frontend
docker compose -f docker-compose.server.yml --env-file .env.server logs -f postgres
```

### Backup PostgreSQL

```bash
mkdir -p backups
docker compose -f docker-compose.server.yml --env-file .env.server exec -T postgres \
  pg_dump -U "$POSTGRES_USER" "$POSTGRES_DB" > "backups/bay_parfume_$(date +%F_%H-%M).sql"
```

### Restore PostgreSQL

```bash
cat backups/<backup-file>.sql | docker compose -f docker-compose.server.yml --env-file .env.server exec -T postgres \
  psql -U "$POSTGRES_USER" "$POSTGRES_DB"
```

### Update deployment

```bash
git pull
docker compose -f docker-compose.server.yml --env-file .env.server up --build -d
docker compose -f docker-compose.server.yml --env-file .env.server logs -f backend
```

### Rollback

```bash
git checkout <previous-good-commit>
docker compose -f docker-compose.server.yml --env-file .env.server up --build -d
```

Database rollback must be handled through backups or explicit Liquibase rollback scripts if they are added later. Do not manually edit production tables without a documented incident procedure.
