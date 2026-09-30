# Итерация 4 — Database / Transactions / Concurrency

Статус: завершена, включая блок A. Проверки выполнялись на отдельном временном PostgreSQL 18.1, localhost:55439; рабочая служба PostgreSQL и её данные не использовались.

## Исправлено

- **M06**: API расхода требует fundingSource=CASH_SHIFT/EXTERNAL и согласованный cashShiftId. Любой ADMIN может выбрать открытую смену, включая чужую. ExpenseService блокирует ту же строку смены, что и close, проверяет OPEN после получения блокировки. Для EXTERNAL cashShiftId отсутствует. Отчёт смены учитывает только явно связанные расходы; временной fallback удалён. UI требует явного выбора источника.
- **M08**: запросы продаж/расходов используют полуинтервал [start, end), исключая двойной учёт полуночи.
- **M09**: новый changeset гарантирует глобальный UNIQUE OPEN guard; несколько открытых смен останавливают upgrade с понятной ошибкой. Автоматического закрытия финансовых смен нет. После сверки и закрытия лишней смены повторный upgrade устанавливает индекс.
- **M10**: marker проверяется до изменения товаров; seed сериализуется advisory transaction lock. Существующие флаконы/товары не перезаписываются. Уже существующий основной товар тестовой продажи без marker останавливает seed с откатом. Заполнены обязательные cashAmount/nonCashAmount/itemType. APP_SEED_TEST_DATA запрещён при productionMode.
- **M11**: изменение статуса/роли ADMIN сериализовано общей транзакционной блокировкой до блокировки конкретного пользователя и проверки количества администраторов.
- **M12**: approve/reject получают PESSIMISTIC_WRITE на заявку перед проверкой PENDING; конкурирующее решение возвращает 409.
- **M17**: сервер вычисляет складскую операцию из operation/quantity. INVENTORY — абсолютный факт, включая 0, с обязательной expectedVersion. @Version на товарах выявляет изменения между открытием формы и отправкой, в том числе изменение с последующим возвратом к прежнему остатку. Приход/списание требуют >0. Защита от int overflow/отрицательного остатка; неизменный факт не создаёт нулевое движение. Ответы возвращают актуальную версию после flush.
- **M21**: новый changeset перед старым 011 рассчитывает номера смен по Asia/Bishkek, как UNIQUE индекс. Опубликованное содержимое changeset 011 не менялось. На базе с уже выполненным 011 подготовительный changeset помечается выполненным без перенумерации истории.

## Изменённые файлы

Список production-файлов этой итерации (общий рабочий diff также содержит сохранённые изменения итераций 2–3):

- [src/main/java/kz/bay/parfume/modules/identity/application/WorkerService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/WorkerService.java)
- [src/main/java/kz/bay/parfume/modules/identity/application/RegistrationService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/application/RegistrationService.java)
- [src/main/java/kz/bay/parfume/modules/identity/persistence/AdminInvariantLock.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/persistence/AdminInvariantLock.java)
- [src/main/java/kz/bay/parfume/modules/identity/persistence/RegistrationRequestRepository.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/identity/persistence/RegistrationRequestRepository.java)
- [src/main/java/kz/bay/parfume/modules/expenses/application/ExpenseService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/expenses/application/ExpenseService.java)
- [src/main/java/kz/bay/parfume/modules/expenses/dto/ExpenseRequest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/expenses/dto/ExpenseRequest.java)
- [src/main/java/kz/bay/parfume/modules/expenses/persistence/ExpenseRepository.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/expenses/persistence/ExpenseRepository.java)
- [src/main/java/kz/bay/parfume/modules/sales/persistence/SaleRepository.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/sales/persistence/SaleRepository.java)
- [src/main/java/kz/bay/parfume/modules/reports/application/ReportService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/reports/application/ReportService.java)
- [src/main/java/kz/bay/parfume/bootstrap/TestDataSeeder.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/bootstrap/TestDataSeeder.java)
- [src/main/java/kz/bay/parfume/platform/config/AppSecurityStartupValidator.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/platform/config/AppSecurityStartupValidator.java)
- [src/main/resources/db/changelog/db.changelog-master.yaml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/resources/db/changelog/db.changelog-master.yaml)
- [src/main/resources/db/changelog/020-database-invariants.yaml](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/resources/db/changelog/020-database-invariants.yaml)
- [frontend/src/app/app.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/app/app.js)
- [frontend/src/features/inventory/catalog.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/features/inventory/catalog.js)
- [frontend/src/features/inventory/adjustment.js](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/frontend/src/features/inventory/adjustment.js)
- [src/main/java/kz/bay/parfume/modules/inventory/domain/Perfume.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/domain/Perfume.java)
- [src/main/java/kz/bay/parfume/modules/inventory/application/PerfumeService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/application/PerfumeService.java)
- [src/main/java/kz/bay/parfume/modules/inventory/dto/PerfumeResponse.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/dto/PerfumeResponse.java)
- [src/main/java/kz/bay/parfume/modules/inventory/domain/Bottle.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/domain/Bottle.java)
- [src/main/java/kz/bay/parfume/modules/inventory/application/BottleService.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/application/BottleService.java)
- [src/main/java/kz/bay/parfume/modules/inventory/dto/BottleResponse.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/dto/BottleResponse.java)
- [src/main/java/kz/bay/parfume/modules/inventory/dto/StockAdjustmentRequest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/dto/StockAdjustmentRequest.java)
- [src/main/java/kz/bay/parfume/modules/inventory/dto/BottleStockAdjustmentRequest.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/dto/BottleStockAdjustmentRequest.java)
- [src/main/java/kz/bay/parfume/modules/inventory/application/StockAdjustment.java](C:/Users/ASUS/Desktop/java-27/my_projects/BAY-parfume-v2-architecture/src/main/java/kz/bay/parfume/modules/inventory/application/StockAdjustment.java)

## Добавленные и усиленные тесты

- IdentityDecisionsConcurrencyTest: реальные одновременные disable/demotion двух ADMIN; approve/reject с проверкой согласованности статуса, пользователя и setup token.
- AdminInvariantLockTest: удержание между соединениями до rollback, освобождение и обязательность транзакции.
- DatabaseWorkflowTest (6): fresh-schema seed и повтор после изменения/архивации; сохранение существующего флакона без marker; версия инвентаризации/нулевой/неизменный факт; оба порядка гонки expense/close; границы периодов для продаж и расходов с точностью микросекунды.
- MigrationUpgradeTest (2): upgrade с ночными сменами до 011; остановка upgrade с двумя OPEN и успешная установка guard после сверки. Повторный OPEN с другой бизнес-датой отвергается БД.
- StockAdjustmentTest (3): нулевой/неизменный факт, устаревшая/отсутствующая версия, overflow/underflow и недопустимые количества.
- ExpenseServiceTest: закрытая смена, внешний источник, противоречивый источник/ID; обновлён сценарий расхода другого ADMIN.
- AppSecurityStartupValidatorTest: запрет production seed.
- RegistrationServiceTest/WorkerServiceTest: необратимость решения и порядок блокировок.
- ReportServiceTest: отсутствие временного fallback; остальные тесты переведены на полуинтервалы.
- frontend/tests/stock-adjustment.test.mjs (2): абсолютный факт/версия/ноль; отклонение недопустимого ввода вместо молчаливого округления.
- PostgresTestDatabase/PostgresIntegrationTest: изолированная схема на каждый контекст. Можно использовать отдельную тестовую БД через -Dtest.database.url; без параметра используется Testcontainers при наличии Docker. .env приложения не читается.
- Существующие PostgreSQL concurrency-тесты переведены на общий источник тестовой БД и теперь также реально выполнены.

## Результат тестов

- **Maven verify: BUILD SUCCESS — 148 тестов, 0 failures, 0 errors, 0 skipped.** Из них 16 PostgreSQL-тестов. По сравнению с окончанием итерации 3 добавлено 20 backend-тестов, включая блок 4A.
- **Frontend: 30/30**, без пропусков; Vite production build успешен.
- git diff --check: ошибок нет.
- Логи: target/iteration-4-verify.log, target/iteration-4-db.log, target/iteration-4-frontend-tests.log.
- Первые прогоны выявили пропущенную передачу версии в low-stock response, устаревший mock fallback и запуск demo seeder до создания тестовых пользователей. Исправлено; итоговые проверки приведены выше.

Воспроизведение backend-проверок с отдельной временной БД:

```powershell
mvn '-Dtest.database.url=jdbc:postgresql://127.0.0.1:55439/postgres' verify
```

Параметры test.database.user (по умолчанию postgres) и test.database.password (по умолчанию пустой) относятся только к тестовой БД. Использовать disposable-кластер: тестовый код создаёт изолированные схемы; они сохраняются до удаления самого тестового кластера. В этом запуске кластер создан через initdb в target/iteration4-postgres с trust только для временной локальной проверки, слушал 127.0.0.1 и остановлен после тестов.

## Оставшиеся проблемы и ограничения

- В рамках оговорённого объёма итерации 4 незавершённых исправлений нет.
- Миграции приложения не применялись к рабочей базе. Старые расходы с cashShiftId=NULL считаются внекассовыми; историческую принадлежность нельзя безопасно восстановить по одному времени. Исторические отчёты, ранее зависевшие от fallback, требуют сверки перед rollout.
- Контракты складских операций и расходов изменились; backend и frontend необходимо обновлять совместно. Для INVENTORY требуется свежая версия из API.
- Проверки выполнены на PostgreSQL 18.1; контейнерный PostgreSQL 16 и production rollout в этой итерации не запускались.
- Browser E2E и оставшиеся frontend/backend-проблемы относятся к итерации 5; доставка уведомлений внутри транзакций (M13), архитектура/производительность и release CI — к итерации 6.
- Изменения не коммитились и не публиковались. Исходный аудит сохранён.

## Следующий этап

Итерация 5 — Frontend ↔ Backend. После неё итерация 6. **Осталось 2 итерации.**
