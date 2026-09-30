# BAY Parfume v2.0

Monorepo-проект:

```text
BAY-parfume-v2-architecture
├─ src/                 # Spring Boot backend
├─ frontend/            # web-интерфейс Vite
├─ docs/                # архитектурные заметки
├─ docker-compose.yml   # PostgreSQL для локального запуска через Docker, опционально
├─ pom.xml              # Maven backend
├─ mvnw / mvnw.cmd      # Maven Wrapper
└─ .env.example         # пример переменных окружения
```

## Backend

Backend — Spring Boot 3.4 + Java 21 + PostgreSQL + Liquibase.

Код организован по бизнес-модулям в `kz.bay.parfume.modules`: `identity`, `inventory`,
`sales`, `cash`, `expenses`, `reports`, `audit`, `settings`. Внутри модулей выделены
`api`, `dto`, `application`, `domain`, `persistence`. Telegram вынесен в
`integration.telegram`, инфраструктура — в `platform`, общие контракты — в `shared`.
Границы слоёв проверяются ArchUnit при `mvn test`.

## Frontend

Frontend находится в `frontend/` и запускается через Vite.

Расчёты корзины и каталог выделены в `src/features`, форматирование и иконки — в
`src/shared`. Направление импортов и поведение расчётов проверяются через `npm test`.

Текущие порты:

```text
backend:  http://localhost:8081
frontend: http://localhost:5174
```

`frontend/vite.config.js` проксирует `/api` на `http://localhost:8081`.

## Запуск без Docker и без глобального Maven

Нужны только:

1. Java 21;
2. локальный PostgreSQL;
3. Node.js для frontend;
4. интернет при первом запуске Maven Wrapper.

### 1. Создать базу

В pgAdmin создай базу:

```text
bay_parfume
```

Для быстрого локального запуска можно использовать пользователя `postgres`.

### 2. Создать `.env`

Скопируй:

```text
.env.example -> .env
```

И заполни пароль PostgreSQL:

```env
APP_PORT=8081
FRONTEND_ORIGIN=http://localhost:5174

POSTGRES_DB=bay_parfume
POSTGRES_USER=postgres
POSTGRES_PASSWORD=your_postgres_password
POSTGRES_HOST=localhost
POSTGRES_PORT=5432

JWT_SECRET=replace-with-long-random-secret-at-least-32-characters
JWT_TTL_MINUTES=30

TELEGRAM_BOT_TOKEN=
TELEGRAM_ADMIN_CHAT_IDS=
```

### 3. Запустить backend

Из корня проекта:

```powershell
.\mvnw.cmd spring-boot:run
```

Swagger:

```text
http://localhost:8081/swagger-ui.html
```

### 4. Запустить frontend

Во втором терминале:

```powershell
cd frontend
npm install
npm run dev
```

Открыть:

```text
http://localhost:5174
```

## Запуск PostgreSQL через Docker, опционально

Если Docker установлен, можно поднять только PostgreSQL:

```powershell
docker compose up -d postgres
```

Backend всё равно запускается отдельно:

```powershell
.\mvnw.cmd spring-boot:run
```

## Документация

Настройка GitHub Actions и production-деплоя: [docs/CI_CD.md](docs/CI_CD.md).

Зашифрованные резервные копии и проверка восстановления: [docs/BACKUPS.md](docs/BACKUPS.md).

Подробная архитектура, REST API и MVP-потоки описаны в [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Проверка перед коммитом и деплоем

Локальные `.env` и `.env.server` не должны попадать в git, архивы и Docker build context. В репозитории оставляются только `.env.example` и `.env.server.example`.

Release-архив создавайте только проверяемыми скриптами из чистого commit:

```powershell
.\scripts\create-release-archive.ps1
```

или:

```bash
./scripts/create-release-archive.sh
```

Подробности и процедура ротации случайно раскрытых credentials: [`docs/SECURE_RELEASE_ARCHIVE.md`](docs/SECURE_RELEASE_ARCHIVE.md).

Для production укажи:

```env
APP_PRODUCTION_MODE=true
JWT_SECRET=<случайная строка минимум 32 символа>
TELEGRAM_REGISTRATION_SECRET_REQUIRED=true
TELEGRAM_REGISTRATION_SECRET=<случайная строка>
TELEGRAM_WEBHOOK_SECRET_REQUIRED=true
TELEGRAM_WEBHOOK_SECRET=<секрет для Telegram webhook>
```

Если `APP_PRODUCTION_MODE=true`, приложение завершит запуск при небезопасном `JWT_SECRET`, коротком `INITIAL_ADMIN_PASSWORD` или отсутствующих Telegram secrets. Это защищает production-запуск от небезопасной конфигурации.

## Production-ready hardening notes

### What this build includes

- Spring Boot REST API with PostgreSQL/Liquibase migrations.
- Browser-based frontend served by Vite/nginx.
- Telegram is used only for registration and notifications.
- Roles: `ADMIN` and `TRADER`.
- Short-lived JWT access token plus revocable refresh token flow.
- One-time password setup token stored only as SHA-256 hash.
- Cash shifts, sales, stock movements, expenses, reports and audit log.
- Docker Compose production-like launch for backend, frontend and PostgreSQL.

### Required environment variables

Create `.env.server` from `.env.server.example` and set real values:

```properties
APP_PRODUCTION_MODE=true
FRONTEND_ORIGIN=https://your-domain.example
POSTGRES_DB=bay_parfume
POSTGRES_USER=bay_user
POSTGRES_PASSWORD=change_me_strong_password
JWT_SECRET=replace_with_64_plus_random_characters
JWT_TTL_MINUTES=60
JWT_REFRESH_TTL_DAYS=30
TELEGRAM_BOT_TOKEN=123456:telegram-token
TELEGRAM_ADMIN_CHAT_IDS=123456789
TELEGRAM_REGISTRATION_SECRET_REQUIRED=true
TELEGRAM_REGISTRATION_SECRET=replace_with_random_secret
TELEGRAM_WEBHOOK_SECRET_REQUIRED=true
TELEGRAM_WEBHOOK_SECRET=replace_with_random_secret
INITIAL_ADMIN_EMAIL=admin@example.com
INITIAL_ADMIN_PASSWORD=change_me_strong_admin_password
INITIAL_ADMIN_FULL_NAME=BAY Admin
INITIAL_TRADER_EMAIL=trader2@mail.com
INITIAL_TRADER_PASSWORD=change_me_strong_trader_password
INITIAL_TRADER_FULL_NAME=BAY Trader
INITIAL_TRADER_PHONE=+996700000002
PUBLIC_HTTP_PORT=80
```

Do not commit real `.env.server` values. Treat Telegram tokens, JWT secrets and database passwords as production credentials.

### Telegram registration locally

Admin notifications need only outbound Telegram API calls, but registration through `/start` and `/register` needs inbound Telegram updates. Telegram cannot call `localhost` webhook directly, so local development should use long polling:

```env
TELEGRAM_LONG_POLLING_ENABLED=true
TELEGRAM_WEBHOOK_SECRET_REQUIRED=false
```

For detailed setup see [docs/TELEGRAM_REGISTRATION_LOCAL.md](docs/TELEGRAM_REGISTRATION_LOCAL.md). On VPS production prefer webhook and keep `TELEGRAM_LONG_POLLING_ENABLED=false`.

### Local backend check

Windows PowerShell:

```powershell
.\mvnw.cmd clean compile
.\mvnw.cmd test
```

Linux/macOS:

```bash
./mvnw clean compile
./mvnw test
```

### Local frontend check

```bash
cd frontend
npm install
npm run lint
npm run build
```

### Docker launch

```bash
cp .env.server.example .env.server
# edit .env.server before production launch
docker compose -f docker-compose.server.yml --env-file .env.server up --build -d
```

Check services:

```bash
docker compose -f docker-compose.server.yml --env-file .env.server ps
docker compose -f docker-compose.server.yml --env-file .env.server logs -f backend
docker compose -f docker-compose.server.yml --env-file .env.server logs -f frontend
docker compose -f docker-compose.server.yml --env-file .env.server logs -f postgres
```

Swagger:

```text
http://localhost/swagger-ui.html
```

### First ADMIN and test TRADER

On the first production launch set:

```properties
INITIAL_ADMIN_EMAIL=admin@example.com
INITIAL_ADMIN_PASSWORD=change_me_strong_admin_password
INITIAL_TRADER_EMAIL=trader2@mail.com
INITIAL_TRADER_PASSWORD=change_me_strong_trader_password
INITIAL_TRADER_FULL_NAME=BAY Trader
INITIAL_TRADER_PHONE=+996700000002
```

`INITIAL_TRADER_*` is optional and intended for local/demo testing. The seeder creates the trader only if the email does not already exist, so changing the password later in `.env` will not update an already-created user. For real production staff creation, use Telegram registration and ADMIN approval. Do not keep weak temporary passwords in production.

## Production-ready hardening notes

This project is intended to run as a web application where the browser UI is the primary interface. Telegram is used only for registration and notifications. Do not add stock, cash register, reports, worker management, filtering, or admin tables to Telegram.

### Required production environment

Before deploying to a VPS, create `.env.server` from `.env.server.example` and set real values:

- `APP_PRODUCTION_MODE=true`
- `CORS_ALLOWED_ORIGINS=https://your-domain.example`
- `FRONTEND_ORIGIN=https://your-domain.example`
- `POSTGRES_PASSWORD=<strong database password>`
- `JWT_SECRET=<long random secret, at least 64 characters>`
- `JWT_TTL_MINUTES=60` or less
- `JWT_REFRESH_TTL_DAYS=30` or less
- `TELEGRAM_BOT_TOKEN=<bot token>`
- `TELEGRAM_ADMIN_CHAT_IDS=<comma-separated admin chat ids>`
- `TELEGRAM_REGISTRATION_SECRET_REQUIRED=true`
- `TELEGRAM_REGISTRATION_SECRET=<long random secret>`
- `TELEGRAM_WEBHOOK_SECRET_REQUIRED=true`
- `TELEGRAM_WEBHOOK_SECRET=<long random secret>`
- `RATE_LIMIT_LOGIN_MAX_ATTEMPTS=10`
- `RATE_LIMIT_LOGIN_WINDOW_MINUTES=15`
- `RATE_LIMIT_TELEGRAM_MAX_ATTEMPTS=60`
- `RATE_LIMIT_TELEGRAM_WINDOW_MINUTES=1`

Do not commit `.env.server`, real bot tokens, database passwords, JWT secrets, or generated registration secrets.

### Production verification commands

Backend on Windows PowerShell:

```powershell
.\mvnw.cmd clean compile
.\mvnw.cmd test
```

Backend on Linux/macOS:

```bash
chmod +x ./mvnw
./mvnw clean compile
./mvnw test
```

Frontend:

```bash
cd frontend
npm install
npm run lint
npm run test
npm run build
```

Docker:

```bash
cp .env.server.example .env.server
# edit .env.server before running

docker compose -f docker-compose.server.yml --env-file .env.server up --build -d
docker compose -f docker-compose.server.yml --env-file .env.server ps
```

### Manual release scenarios

1. ADMIN login: ADMIN sees Cash, Warehouse, Admin, Profile. Admin area contains reports, workers, expenses, audit log, settings, and perfume creation.
2. TRADER login: TRADER sees only Cash, Warehouse, Profile. Direct backend requests to admin endpoints must return `403`.
3. Telegram registration: bot collects name, phone, email, role; ADMIN sees the request in web; approve sends password setup link; user creates password and logs in.
4. Inventory: ADMIN creates and edits perfume; TRADER can only view; low stock triggers ADMIN notification.
5. Cash and sale: TRADER opens shift, creates sale, stock decreases, sale item keeps price at sale, audit log is created.
6. Close shift: backend calculates expected cash, stores close data, sends ADMIN notification.
7. Expenses: ADMIN creates expense; it is visible in reports and audit log.
8. Disabled user: ADMIN disables user; user cannot login; attempt is logged and ADMIN is notified.

## Telegram password setup links

Password setup links sent to Telegram are generated from `FRONTEND_ORIGIN`. Keep `FRONTEND_ORIGIN` as one URL only. Use `CORS_ALLOWED_ORIGINS` for comma-separated browser origins. For phone testing on local Wi-Fi, use the laptop LAN IP in `FRONTEND_ORIGIN`, for example `http://192.168.1.10:8088`; `localhost` on a phone points to the phone, not to the laptop. See `docs/PASSWORD_SETUP_LINKS.md`.

## Тестовые данные для ручной проверки

Для локальной проверки можно включить минимальное заполнение БД:

```env
APP_SEED_TEST_DATA=true
```

После перезапуска backend создаст тестовые парфюмы, одну закрытую смену, продажу, расход и audit log записи. Подробности: `docs/TEST_DATA.md`.
