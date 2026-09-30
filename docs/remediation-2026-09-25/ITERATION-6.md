# Итерация 6 — Architecture / Performance / LOW

Дата: 2026-09-26. Изменения выполнены локально; рабочее дерево включает также итерации 1–5. Commit, push и deployment не выполнялись.

## Исправлено

- **M03**: отказ входа/просроченный refresh сохраняет audit в отдельной REQUIRES_NEW транзакции. Уведомление о входе отключённого сотрудника ставится в очередь в этой же независимой транзакции. Raw X-Forwarded-For больше не используется для audit.
- **M13, M20**: Telegram sendMessage заменён durable outbox в PostgreSQL. Rollback бизнеса откатывает сообщение. Worker забирает задания через SKIP LOCKED, завершает транзакцию перед HTTP, использует lease, защищает завершение номером попытки. Connect/read timeout 3/5 секунд; backoff, максимум 8 попыток, DEAD, ручной retry. Payload AES-GCM, после доставки удаляется; exception messages, URI с bot token и setup link не выводятся в logs. Scheduler имеет два потока, чтобы long polling не задерживал outbox.
- **M13**: ADMIN может повторно выдать setup link для PENDING_PASSWORD из карточки сотрудника; старые setup tokens удаляются. ACTIVE/DISABLED не активируются этой операцией.
- **M14**: общая проверка ФИО 3–120/email до 160 на шагах Telegram; старые некорректные данные возвращают пользователя к нужному шагу. Ожидаемый конфликт email не помечает внешнюю транзакцию rollback-only; восстановление шага EMAIL действительно сохраняется.
- **M15**: durable inbox по update_id и cursor в БД. Cursor продвигается после успешной транзакции; повтор не выполняет бизнес-эффект второй раз. После пяти ошибок update попадает в зашифрованный quarantine, доступен явный admin replay. Обработка одного чата сериализуется advisory lock.
- **M16**: bounded `/api/workspace/{resource}` для продаж, каталога, расходов, audit, работников и заявок. Размер 1–100, серверные поиск/фильтры, отдельные глобальные totals. TRADER ограничен своим traderId. Страница продаж выполняет 4 read-запроса, позиции получаются batch join; история склада тоже постраничная. Read models и самостоятельные отчёты используют REPEATABLE_READ для согласованности нескольких SELECT в одном ответе. Списки не загружают base64 изображений, фото открывается по отдельному авторизованному запросу. Детали продажи используют lightweight catalog labels без image. Индекс sale_items(sale_id).
- **M16**: финансовые суммы и дневные группы считаются SQL-агрегациями, без загрузки годовой истории и IN по всем sale ID. Top ограничен 100 позициями; дневные группы ограничены разрешённым годовым интервалом. Проверена сохранность mixed cash, себестоимости и прибыли.
- **M19**: настоящий ESLint, npm audit, CI backend release verify с PostgreSQL, запрет skipped tests, production frontend/browser tests и отдельный live Java/PostgreSQL checkout. Release без PostgreSQL явно падает. Две HIGH npm dev-зависимости обновлены совместимыми версиями, audit = 0.
- **L01**: backend USER 10001:10001, nginx USER 101:101, внутренние 8080/8443, pid/temp в /tmp, согласованные compose mappings. Nginx access log исключает query string. Добавлен runtime smoke с read-only filesystem, cap-drop ALL, TLS и настоящей БД. Локальный запуск этого smoke заблокирован Docker engine — см. ограничения.
- **L02**: неожиданные ошибки получают request ID и серверную диагностику без текста исключения/секретов. Ошибка БД в JWT filter даёт 503; повреждённый JWT не маскирует её под отказ аутентификации. Неиспользуемая генерация Spring default security password отключена.
- При финальной проверке обнаружена и исправлена гонка двух вкладок: access token повторно сверяется внутри refresh lock, чтобы запоздавший 401 не ротировал уже обновлённый successor.

## Примеры изменений

| До | После |
|---|---|
| HTTP Telegram выполняется под бизнес-блокировкой | В транзакции сохраняется зашифрованное задание, HTTP выполняет worker после commit |
| Offset сдвигается до обработки | Inbox, бизнес-эффект и cursor фиксируются атомарно |
| Загрузка всех продаж и фото | 20 строк, batch items, totals независимо от страницы; фото по запросу |
| Год продаж и sale IDs в памяти Java | SQL SUM/GROUP BY, в Java только агрегаты и дни |
| Skip PostgreSQL tests не останавливает release | Release без DB завершился ожидаемой ошибкой |
| Контейнеры запускаются root | Явные UID, высокие внутренние порты, writable /tmp |

## Изменённые файлы

Основные production/config файлы именно этой итерации:

- [src/main/java/kz/bay/parfume/modules/audit/application/AuditLogService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/audit/application/AuditLogService.java)
- [src/main/java/kz/bay/parfume/modules/identity/application/AuthService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/AuthService.java)
- [src/main/java/kz/bay/parfume/modules/identity/application/RegistrationService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/RegistrationService.java)
- [src/main/java/kz/bay/parfume/shared/validation/RegistrationFields.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/shared/validation/RegistrationFields.java)
- [src/main/java/kz/bay/parfume/integration/telegram/application/TelegramBotService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/application/TelegramBotService.java)
- [src/main/java/kz/bay/parfume/integration/telegram/application/TelegramOutbox.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/application/TelegramOutbox.java)
- [src/main/java/kz/bay/parfume/integration/telegram/application/TelegramOutboxWorker.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/application/TelegramOutboxWorker.java)
- [src/main/java/kz/bay/parfume/integration/telegram/application/TelegramTransport.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/application/TelegramTransport.java)
- [src/main/java/kz/bay/parfume/integration/telegram/application/TelegramPayloadCipher.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/application/TelegramPayloadCipher.java)
- [src/main/java/kz/bay/parfume/integration/telegram/application/TelegramInbox.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/application/TelegramInbox.java)
- [src/main/java/kz/bay/parfume/integration/telegram/application/TelegramLongPollingService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/application/TelegramLongPollingService.java)
- [src/main/java/kz/bay/parfume/integration/telegram/application/TelegramUpdateRouter.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/application/TelegramUpdateRouter.java)
- [src/main/java/kz/bay/parfume/integration/telegram/application/TelegramRecoveryService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/application/TelegramRecoveryService.java)
- [src/main/java/kz/bay/parfume/integration/telegram/api/TelegramController.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/api/TelegramController.java)
- [src/main/java/kz/bay/parfume/integration/telegram/api/TelegramRecoveryController.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/integration/telegram/api/TelegramRecoveryController.java)
- [src/main/java/kz/bay/parfume/modules/workspace/application/WorkspaceReadService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/workspace/application/WorkspaceReadService.java)
- [src/main/java/kz/bay/parfume/modules/workspace/api/WorkspaceController.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/workspace/api/WorkspaceController.java)
- [src/main/java/kz/bay/parfume/modules/reports/application/ReportService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/reports/application/ReportService.java)
- [src/main/java/kz/bay/parfume/modules/sales/application/SaleService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/sales/application/SaleService.java)
- [src/main/java/kz/bay/parfume/modules/inventory/application/StockMovementService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/application/StockMovementService.java)
- [src/main/java/kz/bay/parfume/modules/inventory/application/PerfumeService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/application/PerfumeService.java)
- [src/main/java/kz/bay/parfume/modules/inventory/application/BottleService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/application/BottleService.java)
- [src/main/java/kz/bay/parfume/modules/inventory/domain/InventoryLabel.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/domain/InventoryLabel.java)
- [src/main/java/kz/bay/parfume/modules/inventory/persistence/PerfumeRepository.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/persistence/PerfumeRepository.java)
- [src/main/java/kz/bay/parfume/modules/inventory/persistence/BottleRepository.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/persistence/BottleRepository.java)
- [src/main/java/kz/bay/parfume/modules/inventory/persistence/StockMovementRepository.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/persistence/StockMovementRepository.java)
- [src/main/java/kz/bay/parfume/platform/security/JwtAuthenticationFilter.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/security/JwtAuthenticationFilter.java)
- [src/main/java/kz/bay/parfume/platform/web/GlobalExceptionHandler.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/web/GlobalExceptionHandler.java)
- [src/main/java/kz/bay/parfume/BayParfumeApplication.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/BayParfumeApplication.java)
- [src/main/resources/application.yml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/resources/application.yml)
- [src/main/resources/db/changelog/023-delivery-and-read-model.yaml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/resources/db/changelog/023-delivery-and-read-model.yaml)
- [src/main/resources/db/changelog/db.changelog-master.yaml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/resources/db/changelog/db.changelog-master.yaml)
- [frontend/src/app/app.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js)
- [frontend/src/api/apiClient.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/api/apiClient.js)
- [frontend/src/features/inventory/catalog.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/features/inventory/catalog.js)
- [frontend/eslint.config.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/eslint.config.js)
- [frontend/package.json](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/package.json)
- [frontend/package-lock.json](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/package-lock.json)
- [Dockerfile](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/Dockerfile)
- [frontend/Dockerfile](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/Dockerfile)
- [frontend/nginx-main.conf](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/nginx-main.conf)
- [frontend/nginx.conf](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/nginx.conf)
- [frontend/nginx.server.conf](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/nginx.server.conf)
- [docker-compose.server.yml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/docker-compose.server.yml)
- [.env.server.example](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/.env.server.example)
- [pom.xml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/pom.xml)
- [.github/workflows/verify.yml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/.github/workflows/verify.yml)
- [scripts/container-smoke.sh](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/scripts/container-smoke.sh)
- [scripts/check-test-results.py](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/scripts/check-test-results.py)
- [src/main/java/kz/bay/parfume/modules/sales/api/SaleController.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/sales/api/SaleController.java)
- [src/main/java/kz/bay/parfume/modules/inventory/api/PerfumeController.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/api/PerfumeController.java)
- [src/main/java/kz/bay/parfume/modules/inventory/api/BottleController.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/api/BottleController.java)
- [src/main/java/kz/bay/parfume/modules/audit/api/AuditLogController.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/audit/api/AuditLogController.java)
- [src/main/java/kz/bay/parfume/modules/expenses/api/ExpenseController.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/expenses/api/ExpenseController.java)
- [src/main/java/kz/bay/parfume/modules/identity/api/WorkerController.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/api/WorkerController.java)
- [src/main/java/kz/bay/parfume/modules/identity/api/RegistrationAdminController.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/api/RegistrationAdminController.java)

## Добавленные тесты

- DeliveryAndReadModelTest: 10 PostgreSQL-тестов — commit/rollback outbox, encryption/tamper, retry/DEAD/recovery, inbox replay/cursor/quarantine, failed auth audit, ownership, пагинация и SQL-отчёты на 1000 продажах.
- TelegramRegistrationFlowTest: 4 PostgreSQL-теста — duplicate email через настоящие Spring proxies, границы полей, восстановление старой сессии, повторная выдача setup token.
- SafeDiagnosticsTest: 2 теста — request ID, отсутствие секретов в logs, 503 при сбое JWT dependency.
- auth-refresh.test.mjs: новая проверка межвкладочной гонки между 401 и refresh snapshot.
- browser-live.mjs: настоящий Java + PostgreSQL + headless browser: страницы каталога/склад, отдельное фото, продажа с потерянным ответом, reload/retry того же ключа, одна продажа и одно списание, SQL-отчёт.
- Адаптированы ReportServiceTest, AuthServiceTest, SaleServiceTest, browser-contracts и smoke-контракты под новый API. Старые финансовые проверки сохранены на агрегатах и дополнены реальной БД. Тестовые Hikari pools ограничены 5 соединениями на контекст.

## Результат тестов

- `mvn -Prelease -Dtest.database.url=jdbc:postgresql://127.0.0.1:55439/postgres verify`: **169 tests (31 PostgreSQL), 0 failures, 0 errors, 0 skipped; BUILD SUCCESS**, JAR собран.
- `scripts/check-test-results.py`: 37 suites, без failure/error/skip.
- Frontend: **40/40**, ESLint и Vite production build проходят.
- Браузерные CSP/auth/две вкладки/ошибки отчётов: **3 последовательных успешных прогона** после устранения гонки.
- Live browser + Java + PostgreSQL: **PASS**; cleanup завершает только дочернюю JVM и удаляет изолированную schema.
- `npm audit`: **0 vulnerabilities** после обновлений.
- Release без URL тестовой PostgreSQL при недоступном Docker: **ожидаемый BUILD FAILURE**, причина `Release requires PostgreSQL`.
- Fixture 1000 продаж/20 строк: **4 read-запроса**, в локальном прогоне 20 ms (включая проверку spy). Это диагностическое измерение на небольшом наборе, не production p95/RPS или load-test SLA.
- Docker image build/runtime: **BLOCKED**, Linux engine pipe отсутствует даже после попытки запустить Docker Desktop; запуск службы com.docker.service также недоступен текущему процессу. CI workflow создан, но его выполнение на GitHub в этой задаче не запускалось.

Локальная БД — отдельный PostgreSQL 18.1 на 127.0.0.1:55439 с изолированными schemas. CI использует PostgreSQL 16. Рабочая БД и реальные Telegram credentials не использовались.

## Оставшиеся проблемы и ограничения

- Полное runtime-подтверждение **L01** требует рабочего Docker engine: сборка образов, non-root/read-only/TLS smoke. Реализация готова, но считать эту проверку пройденной нельзя.
- **M19**: сами команды локально проверены; remote CI execution/required branch checks ещё не выполнены/не настроены. Перед релизом все jobs должны пройти, включая containers.
- Доставка Telegram — **at least once**: после принятого Telegram запроса и потери ответа возможен повтор сообщения. Telegram не предоставляет idempotency key для sendMessage; бизнес-эффекты входящих updates дедуплицированы отдельно.
- Ключ шифрования должен оставаться доступным для pending/dead payloads. При отсутствии отдельного NOTIFICATION_ENCRYPTION_KEY используется JWT secret: перед его сменой очереди нужно обработать либо мигрировать шифрование. Не удалять inbox IDs без политики допустимого replay.
- Настоящий TLS deployment, restore backup, внешняя доставка в Telegram и capacity/load test не выполнялись. Они не подменяются локальными unit/browser результатами.
- Неразрешённых CRITICAL/HIGH security/business пунктов из исходного аудита по выполненным исправлениям не осталось; это не утверждение об отсутствии любых новых уязвимостей вне проверенного объёма.

## Следующий этап

Выполнить CI на рабочем Docker runner и container/TLS smoke, затем deploy smoke и backup/restore rehearsal на тестовом сервере. Новая седьмая итерация исправлений не планируется; остаётся внешняя проверка завершения шестой.

Практические команды и изменения API: [ITERATION-6-RUNBOOK.md](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/docs/remediation-2026-09-25/ITERATION-6-RUNBOOK.md).

## Файлы проверок и доказательства

- [src/test/java/kz/bay/parfume/support/DeliveryAndReadModelTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/support/DeliveryAndReadModelTest.java)
- [src/test/java/kz/bay/parfume/support/TelegramRegistrationFlowTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/support/TelegramRegistrationFlowTest.java)
- [src/test/java/kz/bay/parfume/platform/web/SafeDiagnosticsTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/platform/web/SafeDiagnosticsTest.java)
- [src/test/java/kz/bay/parfume/support/PostgresTestDatabase.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/support/PostgresTestDatabase.java)
- [src/test/java/kz/bay/parfume/modules/reports/application/ReportServiceTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/modules/reports/application/ReportServiceTest.java)
- [src/test/java/kz/bay/parfume/modules/identity/application/AuthServiceTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/modules/identity/application/AuthServiceTest.java)
- [src/test/java/kz/bay/parfume/modules/sales/application/SaleServiceTest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/test/java/kz/bay/parfume/modules/sales/application/SaleServiceTest.java)
- [frontend/tests/auth-refresh.test.mjs](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/tests/auth-refresh.test.mjs)
- [frontend/tests/frontend-smoke.test.mjs](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/tests/frontend-smoke.test.mjs)
- [frontend/tests/browser-contracts.mjs](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/tests/browser-contracts.mjs)
- [frontend/tests/browser-live.mjs](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/tests/browser-live.mjs)
- [target/iteration-6-verify.log](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/target/iteration-6-verify.log)
- [target/iteration-6-frontend.log](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/target/iteration-6-frontend.log)
- [target/iteration-6-browser-final.log](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/target/iteration-6-browser-final.log)
- [target/iteration-6-browser.log](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/target/iteration-6-browser.log)
- [target/iteration-6-live.log](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/target/iteration-6-live.log)
- [target/iteration-6-release-gate.log](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/target/iteration-6-release-gate.log)
- [target/iteration-6-npm-audit.log](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/target/iteration-6-npm-audit.log)
- [target/iteration-6-docker-frontend.log](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/target/iteration-6-docker-frontend.log)

После проверок подтверждено отсутствие оставшихся тестовых JVM; собственный PostgreSQL cluster на порту 55439 остановлен. Рабочий PostgreSQL service не затрагивался.
