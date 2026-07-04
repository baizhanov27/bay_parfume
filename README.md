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

## Frontend

Frontend находится в `frontend/` и запускается через Vite.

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
JWT_TTL_MINUTES=720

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

Подробная архитектура, REST API и MVP-потоки описаны в [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).
