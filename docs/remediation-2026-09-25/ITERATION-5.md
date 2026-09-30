# Итерация 5 — Frontend ↔ Backend

Статус: завершена. Изменения не коммитились и не публиковались. Рабочая БД не использовалась.

## Исправлено

- **M01 — сессия**: /auth/me участвует в refresh; исключения перечислены явно (login/refresh/logout/password setup/verify). UI больше не хранит копию access token и не записывает старый token после загрузки пользователя. Новый login получает идентификатор сессии, refresh сохраняет его. Ответы старой сессии, включая успешные ответы с данными, отбрасываются. Запрос новой сессии не присоединяется к незавершённому refresh старой. Загрузка workspace/admin/reports защищена от запоздавших ответов; storage events синхронизируют смену пользователя и logout между вкладками. Обычный 403 и ошибка сети не стирают сессию.
- **M02 — HTML injection**: metricCard вынесен в общий renderer с escapeHtml для всех текстовых аргументов и атрибутов действия. Имя продавца отображается текстом, а не HTML.
- **M04 — HTTP-контракты**: malformed JSON, неверный enum, отсутствующие параметры/заголовки → 400; неподдерживаемый метод → 405 с Allow; content type → 415. Null-позиция чека отклоняется Bean Validation до вызова сервиса. Размер чека ограничен 100 позициями и согласован с frontend.
- **M05 — ограничения схемы**: денежные поля DTO ограничены NUMERIC(14,2), процентные поля — масштабом 2; регистрация ограничивает email 160, Telegram ID 64 и при прямом сервисном вызове. Вычисленная сумма продажи проверяется до записи продажи/остатков. Денежные поля frontend поддерживают дробную часть без молчаливого Math.trunc, цены и расходы имеют верхний предел ввода.
- **M07 — бизнес-дата**: /settings/sales возвращает businessTimeZone. Даты/время и фильтры frontend используют эту зону, календарные интервалы не зависят от часового пояса браузера. CashShift сохраняет businessDate; нумерация и UNIQUE индекс используют её. Seed также использует настройку зоны. Миграция 022 сохраняет исторические даты в прежней Asia/Bishkek и заменяет индекс. Новые смены используют настроенную зону. Исторические номера не перенумеровываются.
- **M18 — отчёты**: у периода и top отдельные data/loading/error/range. Нет подстановки daily вместо period или period вместо top. Ошибка видна в соответствующем блоке; числовые карточки отсутствуют до получения нужного отчёта. Старый диапазон не отображается под новым заголовком даже до запуска следующего запроса. Out-of-order ответы не меняют актуальный отчёт; ошибка shift report также отображается явно.
- **L03 — локальные итоги и лимиты**: TRADER видит сумму продаж своей текущей смены из разрешённого /sales; «Мои продажи» сравнивает только traderId, без совпадения имени. Bottle quantity ограничен 5000 как в API, нулевой склад не превращается в допустимую продажу одной единицы.

## Изменённые файлы

Основные production-файлы итерации (общий рабочий diff содержит также предыдущие итерации):

- [frontend/src/api/apiClient.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/api/apiClient.js)
- [frontend/src/app/app.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js)
- [frontend/src/shared/lib/formatters.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/shared/lib/formatters.js)
- [frontend/src/shared/ui/metric-card.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/shared/ui/metric-card.js)
- [frontend/src/features/reports/resource.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/features/reports/resource.js)
- [frontend/src/features/sales/summary.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/features/sales/summary.js)
- [frontend/src/features/sales/checkout.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/features/sales/checkout.js)
- [frontend/src/features/inventory/catalog.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/features/inventory/catalog.js)
- [src/main/java/kz/bay/parfume/platform/web/GlobalExceptionHandler.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/web/GlobalExceptionHandler.java)
- [src/main/java/kz/bay/parfume/modules/sales/application/SaleService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/sales/application/SaleService.java)
- [src/main/java/kz/bay/parfume/modules/identity/application/RegistrationService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/RegistrationService.java)
- [src/main/java/kz/bay/parfume/modules/settings/application/SettingsService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/settings/application/SettingsService.java)
- [src/main/java/kz/bay/parfume/modules/settings/dto/SalesSettingsResponse.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/settings/dto/SalesSettingsResponse.java)
- [src/main/java/kz/bay/parfume/modules/cash/domain/CashShift.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/cash/domain/CashShift.java)
- [src/main/java/kz/bay/parfume/modules/cash/persistence/CashShiftRepository.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/cash/persistence/CashShiftRepository.java)
- [src/main/java/kz/bay/parfume/modules/cash/application/CashShiftService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/cash/application/CashShiftService.java)
- [src/main/java/kz/bay/parfume/bootstrap/TestDataSeeder.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/bootstrap/TestDataSeeder.java)
- [src/main/resources/db/changelog/db.changelog-master.yaml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/resources/db/changelog/db.changelog-master.yaml)
- [src/main/resources/db/changelog/022-cash-business-date.yaml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/resources/db/changelog/022-cash-business-date.yaml)
- [src/main/java/kz/bay/parfume/modules/inventory/dto/PerfumeRequest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/dto/PerfumeRequest.java)
- [src/main/java/kz/bay/parfume/modules/inventory/dto/PerfumeUpdateRequest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/dto/PerfumeUpdateRequest.java)
- [src/main/java/kz/bay/parfume/modules/inventory/dto/BottleRequest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/dto/BottleRequest.java)
- [src/main/java/kz/bay/parfume/modules/inventory/dto/BottleUpdateRequest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/dto/BottleUpdateRequest.java)
- [src/main/java/kz/bay/parfume/modules/cash/dto/OpenShiftRequest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/cash/dto/OpenShiftRequest.java)
- [src/main/java/kz/bay/parfume/modules/cash/dto/CloseShiftRequest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/cash/dto/CloseShiftRequest.java)
- [src/main/java/kz/bay/parfume/modules/sales/dto/SaleRequest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/sales/dto/SaleRequest.java)
- [src/main/java/kz/bay/parfume/modules/settings/dto/SalesSettingsUpdateRequest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/settings/dto/SalesSettingsUpdateRequest.java)
- [src/main/java/kz/bay/parfume/modules/identity/dto/TelegramRegistrationRequest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/dto/TelegramRegistrationRequest.java)

## Добавленные тесты

Backend — 6 новых тестов:
- ApiContractTest (2): JSON/enum/null item/отсутствующая дата/невалидная календарная дата → 400 без вызова сервисов; 405 + Allow; 415.
- DtoLimitsTest (2): границы денежных колонок и длины строк, сверхточная сумма, Telegram ID 64/65.
- SaleServiceTest: overflow вычисленной суммы при допустимой цене — отказ до записи продажи и изменения stock.
- BusinessDateContractTest: настоящая БД, зона America/New_York, согласованность exposed settings, persisted businessDate и следующего номера смены.
- Существующие DB fixtures обновлены для business_date; upgrade-тесты и конкурентные сценарии предыдущих итераций выполнены повторно.

Frontend — 10 новых поведенческих тестов:
- 4 auth: refresh для /auth/me без возврата старого access; отбрасывание старого успешного ответа; invalid login не очищает другую сессию; новый login не ждёт refresh прежней сессии.
- 5 report/domain: ошибка периода, out-of-order/session change, экранирование HTML, бизнес-полночь/другая зона/високосный февраль, ID продавца/итог смены/лимит флаконов.
- 1 checkout: граница 100/101 позиций до отправки и сохранения pending.
- Удалён один старый тест, проверявший текст if-условия через regex; его поведение покрывается auth-тестами. Поэтому итоговое число увеличилось с 30 до 39.

Браузер — frontend/tests/browser-contracts.mjs:
- Production dist обслуживается временным localhost-сервером с CSP из nginx.server.conf; запущен headless Edge, часовой пояс браузера America/Los_Angeles.
- Проверены reload с expired access через /auth/me; имя с img/onerror в реальных деталях продажи как текст, без img-элемента и исполнения; два одноимённых продавца; ошибочный period без числовых карточек.
- Две вкладки используют одну refresh rotation через Web Locks; logout виден во второй вкладке; TRADER видит ненулевой итог своей смены.
- API в браузерном тесте контролируемый mock. Это проверка production frontend и взаимодействия вкладок, а не полный сетевой E2E с работающим backend. Backend-контракты и PostgreSQL проверены отдельно.

## Результат тестов

- **Maven verify: BUILD SUCCESS, 154/154, failures=0, errors=0, skipped=0.** Включает 17 PostgreSQL-тестов на изолированном PostgreSQL 18.1.
- **Frontend: 39/39**, без пропусков.
- **Vite production build: успешно.**
- **Браузер: оба набора сценариев PASS** на окончательной сборке.
- **git diff --check: успешно.**
- Логи: target/iteration-5-verify.log, target/iteration-5-frontend-tests.log, target/iteration-5-browser.log.
- Тестовый PostgreSQL в target/iteration4-postgres повторно запущен только на 127.0.0.1:55439 и остановлен после проверки. Рабочая PostgreSQL-служба не менялась.

Воспроизведение:

```powershell
mvn '-Dtest.database.url=jdbc:postgresql://127.0.0.1:55439/postgres' verify
# Из frontend:
node --test tests/*.test.mjs
node node_modules/vite/bin/vite.js build
node tests/browser-contracts.mjs
```

Браузерный script требует установленный Playwright и Edge; PLAYWRIGHT_MODULE позволяет указать путь к пакету, BROWSER_CHANNEL — другой установленный Chromium channel. В этой среде использован bundled runtime Playwright. Maven-параметр должен указывать на отдельную disposable БД, как описано в отчёте итерации 4.

## Оставшиеся проблемы

- Объём итерации 5 закрыт; production rollout и полный browser↔live-backend E2E не выполнялись.
- Обновление требует совместимого backend/frontend и миграции 022; старые смены сохраняют историческую бизнес-дату Asia/Bishkek.
- За рамками итерации остаются M03 (сохранение security audit при rollback), M13 (сетевые уведомления в транзакциях), M14/M15 (Telegram-диалог и polling), M16 (объём выборок), M19 (release CI), M20 (секреты в логах), L01/L02 (контейнеры и диагностика). Их следует закрывать в итерации 6, начиная с безопасности и корректности, до косметики.
- TLS/контейнерный rollout на целевом сервере по-прежнему требует отдельной проверки окружения.

## Следующий этап

**Итерация 6 — Architecture / Performance / LOW и оставшиеся системные проблемы. Осталась 1 итерация.**
