# Проверки безопасности и бизнес-логики

Дополнение к [отчёту](REPORT.md), 25 сентября 2026. Ниже — **план регрессионных тестов**, а не заявление об их выполнении. Выполненные штатные тесты и 19 дополнительных наблюдений перечислены отдельно в отчёте. Backend harness использует моки и standalone MockMvc; frontend harness — Node VM с подменёнными DOM/API. Они не заменяют PostgreSQL, browser E2E и reverse-proxy проверки.

Для интеграционных сценариев использовать отдельную PostgreSQL 16 и тестовый Telegram transport. Зафиксировать Clock, timezone, идентификаторы работников и начальные остатки. Конкуренцию синхронизировать барьерами перед чтением/записью, а не sleep. Проверять HTTP, строки БД, audit и уведомления после commit. Не запускать seed или destructive fixtures на пользовательской БД.

## Матрица доступа

Точные HTTP routes брать из текущих контроллеров. Проверять не только UI, но и прямой запрос с подменой ID/body.

| Ресурс / операция | Без токена | TRADER | ADMIN |
|---|---|---|---|
| Login / refresh / setup | Публичный маршрут с валидацией и лимитом | Те же правила | Те же правила |
| Текущий профиль | 401 | Свой | Свой |
| Каталог / доступная история склада | 401 | По текущему контракту; отдельно согласовать раскрытие себестоимости | Разрешено |
| Изменение каталога / stock | 401 | 403 | Разрешено |
| Продажа | 401 | От своего имени, при своей открытой смене | По контракту смены |
| Чужая продажа / история | 401 | 403/404 либо запись отсутствует в выдаче | Разрешено |
| Открыть / закрыть смену | 401 | Только свою, с соблюдением глобального ограничения | По текущему контракту |
| Расходы | 401 | Только доступные своему контексту, actor из principal | По текущему контракту |
| Финансовые отчёты | 401 | 403 | Разрешено |
| Работники / заявки / audit / settings | 401 | 403 | Разрешено; действуют last-admin ограничения |
| Telegram integration | По configured secret policy | Роль JWT не заменяет integration secret | То же |

Где бизнес-политика неоднозначна, сначала закрепить её контрактом. В проекте нет адресов клиентов, wishlist, referral, доставки и платёжного шлюза; придумывать для них тесты существующих API нельзя.

## Security tests

| ID | Тип | Сценарий и ожидаемый результат | Связь |
|---|---|---|---|
| S01 | Happy | Верный пароль ACTIVE → access/refresh; password hash не попадает в JSON | Auth |
| S02 | Negative | Неверный пароль/неизвестный login → согласованный ответ, без токенов; failed audit сохраняется | M03 |
| S03 | Unauthorized | DISABLED/PENDING не входят и не используют ранее выданный access | Auth |
| S04 | Negative | JWT с изменённой подписью, истёкшим exp, некорректным payload → 401 | JWT |
| S05 | Unauthorized | Изменить role в payload; либо демотировать ADMIN в БД → admin API запрещён | JWT/roles |
| S06 | Unauthorized | User B запрашивает sale/shift/expense User A по ID и через фильтры → чужих данных нет | IDOR |
| S07 | Unauthorized | TRADER вызывает каждый admin controller напрямую → 403, БД неизменна | Role matrix |
| S08 | Boundary | Setup с истёкшим/использованным/неизвестным токеном → отказ, user не изменён | H03 |
| S09 | Unauthorized | Выдать setup link, отключить user, применить link → DISABLED сохраняется | H03; проба воспроизводит дефект |
| S10 | Concurrency | 20 setup одного token → ровно один password transition | H03 |
| S11 | Happy | Refresh → старый token недействителен, новый работает, в БД только hash | H04 |
| S12 | Concurrency | 20 refresh одного token → один successor; проверить реальной БД | H04; mock interleaving воспроизведён |
| S13 | Negative | Повторное использование старого refresh → выбранная family/replay policy соблюдается | H04 |
| S14 | Unauthorized | Logout/disable/password change → проверить согласованную политику отзыва access и всех refresh | Session policy |
| S15 | Negative | Подменять первый X-Forwarded-For через nginx → лимит не обходится | H05 |
| S16 | Boundary | Исчерпать login limit, через 3 минуты вызвать Telegram endpoint → login остаётся заблокирован до своего expiry | H05; проба воспроизводит дефект |
| S17 | Boundary | >72 byte BCrypt passwords с одинаковым префиксом и разным хвостом → не считаются одним паролем | H07; проба воспроизводит дефект |
| S18 | Negative | Known template JWT/admin passwords в production config → отказ до bootstrap writes | H06 |
| S19 | Negative | Неизвестный origin preflight/actual request → браузер не получает разрешение CORS | CORS |
| S20 | Negative | Имя с HTML попадает в receipt → отображается текстом; CSP включена | M02; HTML injection воспроизведена |
| S21 | Negative | SQL-like строки поиска, sort/filter, login → данные, не SQL; исключения без SQL/stack/secrets | Injection |
| S22 | Boundary | Photo с неверным MIME/base64/размером → предсказуемый 4xx; внешние URL не скачиваются сервером | Images |
| S23 | Unauthorized | Неверный/отсутствующий Telegram secret → отказ согласно production policy | Telegram |
| S24 | Negative | Secret/token/setup link отсутствуют в logs и errors при disabled transport и сетевой ошибке | M20 |
| S25 | Deployment | HTTP redirect к HTTPS; действительный сертификат; login/refresh идут по HTTPS | H08 |
| S26 | Negative | Повреждённый JSON, отсутствующий header/query, неподдерживаемый method → корректный 4xx | M04; три 500 воспроизведены |
| S27 | Negative | DTO с items:[null] → 400 до сервиса, без частичных записей | M04; validation gap воспроизведён |
| S28 | Concurrency | Два ADMIN одновременно отключают/демотируют друг друга → остаётся ≥1 ACTIVE ADMIN | M11 |

## Business tests

| ID | Тип | Сценарий и ожидаемый результат | Связь |
|---|---|---|---|
| B01 | Happy | Открыть смену → продать perfume+bottle → расход → закрыть; сверить stock, cash/noncash, profit, audit | Основной E2E |
| B02 | Negative | Продажа без открытой/с чужой сменой → отказ, stock не меняется | Sales/cash |
| B03 | Boundary | quantity 0/negative/выше лимита, неизвестный/archived product → 4xx | Sales |
| B04 | Boundary | Продать ровно весь остаток → 0; ещё единицу → отказ | Stock |
| B05 | Concurrency | Две продажи последнего остатка → одна успешна, отрицательного stock нет | Product lock |
| B06 | Concurrency | Sale и close той же смены → sale либо включена до close, либо отклонена после | Shift lock |
| B07 | Concurrency | Двойной click/Enter checkout → один HTTP operation и одна sale | H01; UI gap воспроизведён |
| B08 | Negative | Сервер commit, ответ потерян, пользователь повторяет → та же sale, один debit | H01 |
| B09 | Boundary | Одинаковый idempotency key+payload повторно → тот же результат; изменённый payload → conflict | Idempotency |
| B10 | Concurrency | Одинаковый key в двух транзакциях → один commit, корректный response второй | DB idempotency |
| B11 | Negative | Цена изменилась после добавления в корзину → конфликт/повторное подтверждение до commit | H09 |
| B12 | Boundary | Cash+noncash согласованы с total; отрицательные/избыточные/недостающие суммы отклонены | Payment allocation |
| B13 | Boundary | Денежные значения у предела NUMERIC(14,2), quantity×price и сумма строк → 4xx при overflow | M05 |
| B14 | Happy | После продажи обновить фото через ранее открытую карточку → stock не восстанавливается | H02; stale body воспроизведён |
| B15 | Concurrency | Sale параллельно metadata update/archive/restore → ни одна запись не отменяет stock debit | H02 |
| B16 | Boundary | Инвентаризация до target=0 разрешена; старое состояние даёт conflict либо корректный server target | M17 |
| B17 | Concurrency | Inventory target 90 при snapshot100 и текущем80 → согласованный target90, не70 | M17 |
| B18 | Happy | Expense связан с выбранной кассой и отражён один раз в report/close | M06 |
| B19 | Concurrency | Expense и close → expense включён до close либо отклонён; закрытый итог стабилен | M06 |
| B20 | Boundary | Расход ADMIN B в день смены A, при наличии/отсутствии linked expenses → явное одинаковое правило | M06 |
| B21 | Boundary | 00:00/01:00 business timezone, browser в другой зоне → одна business date | M07; UTC сдвиг воспроизведён |
| B22 | Boundary | Запись точно в start следующего дня → только следующий отчёт, без двойного счёта | M08 |
| B23 | Happy | day/month/custom range breakdown суммируется в totals; revenue/cost/profit совпадают с sale snapshots | Reports |
| B24 | Negative | Period API упал, daily успешен → period показывает ошибку, не daily под неверным заголовком | M18; подмена воспроизведена |
| B25 | Boundary | Два работника с одинаковым fullName → личный report фильтруется исключительно по ID | L03; дефект воспроизведён |
| B26 | Boundary | Bottle stock6000 → UI учитывает серверный max5000 | L03; mismatch воспроизведён |
| B27 | Happy | TRADER после своей sale видит корректный shift total без доступа к admin report | L03 |
| B28 | Concurrency | Две open shift, включая границу midnight → глобально ровно одна OPEN | M09 |
| B29 | Concurrency | Approve и reject одной заявки → один согласованный terminal status/user/notification | M12 |
| B30 | Negative | Telegram name/email длиннее DTO/DB bounds → повтор текущего шага, нет застрявшей сессии | M14 |
| B31 | Negative | Telegram timeout/commit failure → нет ложного подтверждения; сообщение может быть доставлено повторно | M13 |
| B32 | Negative | Crash при обработке update → durable retry; повтор webhook update_id без дубликата заявки | M15 |
| B33 | Happy | Утраченная setup link переиздаётся с отзывом старой по согласованному admin workflow | M13 |
| B34 | Negative | Открыть app с истёкшим access и валидным refresh → восстановленная сессия | M01; дефект воспроизведён |
| B35 | Concurrency | Несколько 401 одновременно → один refresh; поздний отказ не очищает новую сессию | M01; race воспроизведён |

## Database, deployment и performance gates

| ID | Проверка | Критерий |
|---|---|---|
| D01 | Все Liquibase changesets на пустой PostgreSQL 16 | Schema создана, FK/unique/check соответствуют entity и DTO |
| D02 | Upgrade fixture с несколькими OPEN перед changeset012 | Явная коррекция/отказ; global unique index не пропущен молча (M09) |
| D03 | Старые смены на разных UTC dates, одной Bishkek date | Backfill согласован с unique index; upgrade успешен (M21) |
| D04 | Fresh seed и повторный seed | Нет null обязательных полей и reset существующих stock/price (M10) |
| D05 | Production invalid config с enabled seed | Startup отказывает до любой data mutation (H06/M10) |
| D06 | Rollback посреди sale | Sale/items/stock/payment/audit откатываются согласованно |
| D07 | Большая история: 10k/100k sales, 100 фото по 5MiB | Измерить SQL count, heap, payload, p95; лимиты и pagination; нет линейного N+1 (M16) |
| D08 | Backup restore в отдельную БД | Сверить schema, count, financial totals; документировать RPO/RTO |
| D09 | Чистый compose smoke + restart backend/nginx/DB | Health, startup, volume persistence, proxy headers, body limit, CSP |
| D10 | Runtime от non-root UID | nginx/backend работают с read-only FS и минимальными writable dirs (L01) |
| D11 | CI | PostgreSQL tests не skipped; security/business/browser gates обязательны (M19) |
| D12 | Dependency audit после обновления | Повторить npm audit и Java SCA; применимость CVE проверять отдельно |

## Воспроизведение выполненных дополнительных наблюдений

Из корня репозитория, Java 21 / Node 24:

```powershell
.\mvnw.cmd test
powershell -NoProfile -ExecutionPolicy Bypass -File .\docs\audit-2026-09-25\run-backend-probes.ps1
node .\docs\audit-2026-09-25\frontend-probes.mjs
```

Сначала нужны Surefire XML и compiled classes: backend launcher читает classpath из результата штатного AuthServiceTest. Он не поднимает Spring context и не подключается к реальному Telegram/PostgreSQL. Сообщение «reproduced» и exit0 подтверждают наличие наблюдения в проверенной версии; после исправления соответствующая проба должна перестать его подтверждать и быть заменена regression assertion правильного поведения.

`scan-secrets.py` — отдельная read-only проверка reachable Git blobs с записью только метаданных в `secret-scan.json`; секретные значения не выводятся. Четыре шаблона не являются полноценным secret scanner и не доказывают отсутствия других секретов.
