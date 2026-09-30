# Запуск BAY Parfume на тестовом / временном сервере

Production compose требует HTTPS. Перед запуском выполните шаги из [TLS_SETUP.md](TLS_SETUP.md). HTTP обслуживает только redirect и `/healthz`; интерфейс и API доступны по HTTPS.

Этот вариант запускает проект на сервере через Docker Compose:

- `postgres` — база PostgreSQL;
- `backend` — Spring Boot API;
- `frontend` — Vite-сборка, отданная через nginx;
- nginx проксирует `/api/*` на backend внутри Docker-сети.

## 1. Что должно быть на сервере

Нужен временный VPS / сервер с:

- Linux, например Ubuntu;
- Docker;
- Docker Compose plugin;
- доменом, направленным на сервер, и открытыми портами `80` и `443`;
- доверенным TLS-сертификатом для этого домена.

Глобальный Maven и Node.js на сервере не нужны: сборка происходит внутри Docker-контейнеров.

## 2. Какие файлы нужны

В корне проекта должны быть:

```text
Dockerfile
.dockerignore
docker-compose.server.yml
.env.server
```

В папке `frontend/` должны быть:

```text
frontend/Dockerfile
frontend/nginx.conf
```

## 3. Создать `.env.server`

Скопируй пример:

```bash
cp .env.server.example .env.server
```

Открой `.env.server` и заполни:

```env
FRONTEND_ORIGIN=https://YOUR_DOMAIN
APP_PORT=8081

POSTGRES_DB=bay_parfume
POSTGRES_USER=bay_user
POSTGRES_PASSWORD=change_me_strong_password
POSTGRES_HOST=postgres
POSTGRES_PORT=5432

JWT_SECRET=replace_with_long_random_secret_at_least_32_characters
JWT_TTL_MINUTES=60

TELEGRAM_BOT_TOKEN=
TELEGRAM_ADMIN_CHAT_IDS=

PUBLIC_HTTP_PORT=80
```

Для `FRONTEND_ORIGIN` поставь адрес временного сервера, например:

```env
FRONTEND_ORIGIN=https://YOUR_DOMAIN
```

Для `JWT_SECRET` сгенерируй длинную случайную строку.

## 4. Запуск

Из корня проекта:

```bash
docker compose -f docker-compose.server.yml --env-file .env.server up -d --build
```

Проверить контейнеры:

```bash
docker compose -f docker-compose.server.yml --env-file .env.server ps
```

Проверить логи backend:

```bash
docker logs -f bay-parfume-backend
```

Проверить логи frontend:

```bash
docker logs -f bay-parfume-frontend
```

## 5. Проверка в браузере

Frontend:

```text
https://YOUR_DOMAIN
```

Health endpoint:

```text
https://YOUR_DOMAIN/api/health
```

Swagger (только если явно включён `OPENAPI_ENABLED=true`; в production-примере отключён):

```text
https://YOUR_DOMAIN/swagger-ui.html
```

## 6. Обновление проекта на сервере

Если код изменился:

```bash
docker compose -f docker-compose.server.yml --env-file .env.server up -d --build
```

## 7. Остановка

Остановить контейнеры без удаления базы:

```bash
docker compose -f docker-compose.server.yml --env-file .env.server down
```

Остановить и удалить базу вместе с volume:

```bash
docker compose -f docker-compose.server.yml --env-file .env.server down -v
```

`down -v` удаляет данные PostgreSQL. Используй только для полного сброса тестового стенда.

## 8. Важные замечания

1. `.env.server` нельзя коммитить в Git.
2. Для Telegram-регистрации и доставки уведомлений нужны рабочий `TELEGRAM_BOT_TOKEN`, секреты и настроенный webhook. Пустой токен не позволяет проверить эти сценарии.
3. Если порт `80` занят, поменяй в `.env.server`:

```env
PUBLIC_HTTP_PORT=8080
```

Это меняет только HTTP-порт перенаправления. HTTPS остаётся на порту 443; открывай:

```text
https://YOUR_DOMAIN
```
