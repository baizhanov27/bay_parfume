# Telegram registration local setup

This project supports two ways to receive Telegram messages:

1. **Webhook** for VPS/production with public HTTPS URL.
2. **Long polling** for local development without public URL.

Admin notifications work with only `TELEGRAM_BOT_TOKEN` because backend sends messages to Telegram.
Registration through `/start` and `/register` requires incoming Telegram updates. On localhost Telegram cannot call your backend webhook, so enable long polling locally.

## Local `.env`

Use these values in the root `.env` when running backend with Maven or IntelliJ:

```env
TELEGRAM_BOT_TOKEN=your_real_bot_token
TELEGRAM_ADMIN_CHAT_IDS=your_admin_chat_id

TELEGRAM_REGISTRATION_SECRET_REQUIRED=true
TELEGRAM_REGISTRATION_SECRET=your_random_registration_secret

TELEGRAM_WEBHOOK_SECRET_REQUIRED=false
TELEGRAM_WEBHOOK_SECRET=your_random_webhook_secret

TELEGRAM_LONG_POLLING_ENABLED=true
TELEGRAM_LONG_POLLING_INTERVAL_MS=2000
TELEGRAM_LONG_POLLING_TIMEOUT_SECONDS=25
```

Then start backend:

```powershell
.\mvnw.cmd spring-boot:run
```

Open Telegram bot and send:

```text
/start
/register
```

The bot should ask for full name, phone, email and desired role.

## Docker local `.env.server`

If running the full stack through Docker locally, add the same long polling values to `.env.server`:

```env
TELEGRAM_LONG_POLLING_ENABLED=true
TELEGRAM_WEBHOOK_SECRET_REQUIRED=false
```

Then restart Docker Compose:

```powershell
docker compose -f docker-compose.server.yml --env-file .env.server down
docker compose -f docker-compose.server.yml --env-file .env.server up --build -d
```

## Production VPS

For VPS production prefer webhook:

```env
TELEGRAM_LONG_POLLING_ENABLED=false
TELEGRAM_WEBHOOK_SECRET_REQUIRED=true
```

Configure Telegram webhook to your public HTTPS backend URL:

```powershell
$token = "your_bot_token"
$secret = "your_webhook_secret"
$url = "https://your-domain.example/api/telegram/webhook"
Invoke-RestMethod "https://api.telegram.org/bot$token/setWebhook?url=$url&secret_token=$secret"
```

Do not enable long polling and webhook at the same time.
