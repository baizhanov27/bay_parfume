# Запуск BAY Parfume на тестовом / временном сервере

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
- открытым портом `80`.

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
FRONTEND_ORIGIN=http://SERVER_IP
APP_PORT=8081

POSTGRES_DB=bay_parfume
POSTGRES_USER=bay_user
POSTGRES_PASSWORD=change_me_strong_password
POSTGRES_HOST=postgres
POSTGRES_PORT=5432

JWT_SECRET=replace_with_long_random_secret_at_least_32_characters
JWT_TTL_MINUTES=720

TELEGRAM_BOT_TOKEN=
TELEGRAM_ADMIN_CHAT_IDS=

PUBLIC_HTTP_PORT=80
```

Для `FRONTEND_ORIGIN` поставь адрес временного сервера, например:

```env
FRONTEND_ORIGIN=http://123.123.123.123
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
http://SERVER_IP
```

Health endpoint:

```text
http://SERVER_IP/api/health
```

Swagger:

```text
http://SERVER_IP/swagger-ui.html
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
2. `TELEGRAM_BOT_TOKEN` для теста можно оставить пустым, потому что текущий `TelegramBotService` только логирует уведомления.
3. Если порт `80` занят, поменяй в `.env.server`:

```env
PUBLIC_HTTP_PORT=8080
```

Тогда открывай:

```text
http://SERVER_IP:8080
```
