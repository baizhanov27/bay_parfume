# Запуск BAY Parfume без Docker и без глобального Maven

Цель: запускать backend командой:

```powershell
.\mvnw.cmd spring-boot:run
```

## Что добавлено

```text
mvnw
mvnw.cmd
.mvn/wrapper/maven-wrapper.properties
```

Это Maven Wrapper. Он позволяет запускать Maven-команды без глобальной установки Maven.
При первом запуске wrapper скачает Maven в локальный кэш пользователя.

## Что нужно на компьютере

1. Java 21.
2. Локальный PostgreSQL.
3. Node.js для frontend.
4. Интернет при первом запуске Maven Wrapper, чтобы скачать Maven.

Docker для backend не нужен.

## 1. Создать базу PostgreSQL

Через pgAdmin создай базу:

```text
bay_parfume
```

Для быстрого локального запуска можно использовать пользователя `postgres`.

Если хочешь отдельного пользователя:

```sql
CREATE USER bay_user WITH PASSWORD 'bay_password';
GRANT ALL PRIVILEGES ON DATABASE bay_parfume TO bay_user;
GRANT ALL ON SCHEMA public TO bay_user;
ALTER SCHEMA public OWNER TO bay_user;
```

## 2. Создать .env

В корне проекта скопируй:

```text
.env.example -> .env
```

Пример для пользователя `postgres`:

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

## 3. Запустить backend

Из корня проекта:

```powershell
.\mvnw.cmd spring-boot:run
```

Swagger:

```text
http://localhost:8081/swagger-ui.html
```

## 4. Запустить frontend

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

## Важные порты

`frontend/vite.config.js` настроен так:

```text
frontend: http://localhost:5174
backend:  http://localhost:8081
```

Поэтому в `.env` должны быть:

```env
APP_PORT=8081
FRONTEND_ORIGIN=http://localhost:5174
```

## Если была странная папка/файл " .env"

Файл с пробелом перед названием нужно удалить. Нужен только нормальный файл:

```text
.env
```

Не отправляй `.env` в GitLab и архивы.
