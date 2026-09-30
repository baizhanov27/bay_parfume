# Итерация 6: эксплуатация и совместимость

## API и frontend

Frontend и backend этой итерации нужно выпускать вместе.

Старые GET-списки `/api/sales`, `/api/perfumes`, `/api/bottles`, `/api/expenses`, `/api/audit-log`, `/api/admin/workers`, `/api/admin/registrations`, `/api/reports/low-stock` теперь возвращают 400 с направлением к bounded API. POST/PATCH и получение отдельных сущностей сохраняют назначение.

Новый GET `/api/workspace/{resource}`:

- resource: sales, perfumes, bottles, expenses, audit, workers, registrations;
- page: от 0; size: 1–100, по умолчанию 20;
- q: строка до 160 символов; у продаж ищет номер продажи/имя продавца, у каталога name/sku/brand;
- status: каталог ACTIVE/ARCHIVED/LOW/ALL, продажи paymentMethod, заявки их status;
- from/to: оба ISO-даты включительно, максимум год; только sales/expenses/audit/registrations;
- mine=true для личных sales, shiftId для суммы продаж смены;
- ответ в ApiResponse.data: `{items,total,page,size,totals}`; totals продаж относятся ко всему фильтру, а не странице;
- TRADER получает только свои продажи и не имеет доступа к admin resources независимо от query parameters.

GET `/api/workspace/{perfumes|bottles}/{id}/image` возвращает data URL только авторизованному пользователю. Списки содержат hasImage, без base64. Фото открывается кнопкой «Открыть фото». Метаданные с imageDataUrl=null не удаляют существующее изображение; отдельный PATCH image сохраняется.

GET `/api/perfumes/{id}/stock-movements?page=0&size=20` возвращает `{items,total,page,size}`; модалка поддерживает страницы.

SQL отчёты сохраняют полузакрытые интервалы business timezone. Top — максимум 100 парфюмов по выручке. Это ranking, не полный экспорт каталога.

## Telegram delivery/recovery

Миграция 023 создаёт notification_outbox, telegram_inbox, telegram_inbox_failures, telegram_poll_cursor и индексы. Миграция additive; для отката приложения необходимо отдельно решить судьбу недоставленных сообщений — не удалять таблицы автоматически.

Рекомендуется отдельный **NOTIFICATION_ENCRYPTION_KEY** длиной минимум 32 случайных символа, сохранённый в secret storage и в процедуре backup/restore. Если не задан, применяется JWT secret. Нельзя менять используемый ключ, пока остались зашифрованные pending/dead payloads, без их обработки или отдельной миграции шифрования. Пустое/короткое значение запрещено. Не публиковать ключ или payload в логах/тикетах.

У worker connect timeout 3 s/read timeout 5 s; до 20 заданий за проход, backoff 10 s → ... → 1 h, максимум 8 попыток. Lease 60 s; после crash просроченное задание доступно другому worker. Повторный сетевой ответ может привести к дубликату Telegram-сообщения: доставка at least once. Получение update_id и бизнес-эффекты защищены inbox отдельно.

Проверка очередей через ADMIN API (обычный Bearer auth):

```text
GET  /api/admin/telegram/failures
POST /api/admin/telegram/notifications/{id}/retry
POST /api/admin/telegram/updates/{id}/replay
POST /api/admin/workers/{id}/password-setup
```

Список failures ограничен 100 записями каждого типа и не содержит payload. Retry применим только к DEAD; replay — только к quarantined update. Перед replay старого шага регистрации проверить текущее состояние пользователя/сессии, чтобы повтор соответствовал ожидаемому действию. Успешный replay и удаление quarantine атомарны; повторная ошибка сохраняет quarantine. Новая setup-ссылка выдаётся только PENDING_PASSWORD, прежние tokens отзываются.

Long polling должен выполняться одним экземпляром для одного bot token. Обработчик durable inbox допускает повтор updates и сериализует один chat. Не удалять обработанные update IDs без согласованной политики защиты от replay. DEAD сообщения требуют разбора оператором. Реальная отправка в Telegram в локальных тестах заменена transport mock.

## Контейнеры

Backend UID/GID 10001, nginx 101. Nginx слушает внутри контейнера 8080/8443; внешние production-порты остаются 80/443. Его pid/temp находятся в /tmp. Не возвращать root ради сертификата.

Production TLS mount должен содержать реальные читаемые файлы fullchain.pem/privkey.pem, а не symlink за пределы mount. На Linux приватный ключ должен быть доступен группе 101 (например root:101 и 0640), каталогу — разрешён проход этой группы. Пример smoke использует временный самоподписанный ключ; его permissions нельзя переносить на production private key.

На рабочем Docker runner, из корня проекта:

```sh
docker build -t bay-backend-test .
docker build -t bay-frontend-test frontend
bash scripts/container-smoke.sh
```

Smoke проверяет реальные UID, PostgreSQL, backend health, nginx с read-only rootfs/cap-drop ALL и HTTPS proxy. Контейнеры/network/certificates создаются с уникальными тестовыми именами и очищаются. Рабочая compose-БД и .env.server не используются.

В этой машине Docker engine не стал доступен, поэтому результат smoke **не подтверждён**. Наличие workflow не означает, что remote job уже выполнен.

## Проверки перед выпуском

```sh
./mvnw -Prelease verify
python3 scripts/check-test-results.py
cd frontend
npm ci
npm audit --audit-level=high
npm run lint
npm test
npm run build
npx playwright install --with-deps chromium
BROWSER_CHANNEL=chromium npm run test:browser
```

Для локального PostgreSQL вместо Testcontainers: `-Dtest.database.url=jdbc:postgresql://127.0.0.1:55439/postgres`; учётные данные задаются test.database.user/password, не production environment. Каждый test context создаёт отдельную schema. Release требует доступную БД. Test report checker запрещает любые skipped/error/failure.

Настоящий E2E: `BROWSER_CHANNEL=chromium TEST_PG_PORT=5432 PGPASSWORD=... node frontend/tests/browser-live.mjs` из корня. Требует собранный JAR, frontend/dist, Java (TEST_JAVA или JAVA_HOME для прямого executable), psql, Playwright и отдельную тестовую PostgreSQL; создаёт/удаляет собственную schema. На Windows по умолчанию Edge, psql PostgreSQL 18 и порт 55439. JVM запускается скрыто, с отключённым import .env и случайными тестовыми credentials; исходящие Telegram операции отключены.

GitHub workflow `.github/workflows/verify.yml`: backend, frontend, live-browser, containers. Настроить эти jobs как required checks в защищённой ветке. Workflow не создаёт deployment.

## Диагностика

HTTP unexpected errors: X-Request-ID и безопасный server log с классом/местом ошибки. JWT dependency failure: 503 с request ID. Лог не включает сообщение исключения (оно может содержать токен, SQL payload или пароль). Для Telegram failures используются ID задания/update, номер попытки и тип ошибки; payload остаётся зашифрованным в БД.

После CI ещё нужны тестовый deploy/TLS smoke и backup restore rehearsal. Измерение небольшой SQL fixture не заменяет capacity/load test и production p95/RPS.
