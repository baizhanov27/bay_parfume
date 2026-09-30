# Итерация 3 — Business Logic

Дата: 25 сентября 2026. Изменения в рабочем дереве; commit, deployment и запуск миграций на рабочей БД не выполнялись.

## Исправлено

- H01: checkout сохраняет ключ и неизменный payload в localStorage с привязкой к пользователю до определённого результата. Двойной клик блокируется. После потери ответа повторяется исходный запрос, включая после перезагрузки страницы. Неопределённая попытка показана отдельным чеком; изменения корзины заблокированы. Недоступное хранилище предотвращает отправку.
- H01 backend: отсутствующий/пустой HTTP Idempotency-Key возвращает 400. Новый request_hash сохраняется с продажей; повтор ключа с другим запросом возвращает 409 SALE_IDEMPOTENCY_CONFLICT. Проверка выполняется также после блокировки смены.
- H02: отдельные PerfumeUpdateRequest/BottleUpdateRequest не содержат stockQuantity. Начальный остаток задаётся только при создании; изменение остатка выполняется складской командой. Метаданные, archive/restore и фото используют те же блокировки товаров, что и продажа. Отдельные endpoints изображения меняют только imageDataUrl, не отправляя старую цену или остаток.
- H09: обязательный expectedTotal сравнивается с серверной суммой под блокировками товаров до записи продажи и списания склада. Несовпадение возвращает 409 SALE_PRICE_CHANGED. Frontend обновляет каталог и требует повторного подтверждения. Денежные суммы корзины округляются до двух знаков.
- Связанные проверки service layer: непустые позиции, количество 1–5000, согласованность типа и идентификатора товара.

## Изменённые файлы

Backend:
- src/main/java/kz/bay/parfume/modules/inventory/api/PerfumeController.java
- src/main/java/kz/bay/parfume/modules/inventory/api/BottleController.java
- src/main/java/kz/bay/parfume/modules/inventory/application/PerfumeService.java
- src/main/java/kz/bay/parfume/modules/inventory/application/BottleService.java
- src/main/java/kz/bay/parfume/modules/inventory/dto/PerfumeUpdateRequest.java (новый)
- src/main/java/kz/bay/parfume/modules/inventory/dto/BottleUpdateRequest.java (новый)
- src/main/java/kz/bay/parfume/modules/inventory/dto/ProductImageRequest.java (новый)
- src/main/java/kz/bay/parfume/modules/sales/api/SaleController.java
- src/main/java/kz/bay/parfume/modules/sales/application/SaleService.java
- src/main/java/kz/bay/parfume/modules/sales/application/SaleRequestFingerprint.java (новый)
- src/main/java/kz/bay/parfume/modules/sales/domain/Sale.java
- src/main/java/kz/bay/parfume/modules/sales/dto/SaleRequest.java
- src/main/java/kz/bay/parfume/shared/exception/ApiException.java
- src/main/java/kz/bay/parfume/platform/web/GlobalExceptionHandler.java
- src/main/resources/db/changelog/db.changelog-master.yaml
- src/main/resources/db/changelog/019-sale-request-hash.yaml (новый)

Frontend:
- frontend/src/app/app.js
- frontend/src/features/sales/checkout.js (новый)
- frontend/src/features/sales/cart.js

Тесты:
- src/test/java/kz/bay/parfume/modules/inventory/application/PerfumeServiceTest.java
- src/test/java/kz/bay/parfume/modules/inventory/application/BottleServiceTest.java (новый)
- src/test/java/kz/bay/parfume/modules/sales/application/SaleServiceTest.java
- src/test/java/kz/bay/parfume/modules/sales/api/SaleControllerContractTest.java (новый)
- frontend/tests/checkout.test.mjs (новый)
- frontend/tests/domain.test.mjs

Изменения предыдущей security-итерации сохранены. Общий unstaged diff содержит обе итерации.

## Добавленные тесты

6 backend cases: сохранность остатка/цены при редактировании и фото, состояние флакончика после archive/restore, несовпадение цены до записи, конфликт payload для одного ключа, пустой ключ, MVC-контракт ключа и expectedTotal.

8 frontend cases: двойной клик; потеря ответа после моделируемого commit и повтор после reload; неизменность payload; повторное подтверждение новой цены; 429 после неопределённого ответа; изоляция по пользователю; отказ storage; округление суммы/скидки.

## Результат тестов

- Maven 3.9.16 verify: BUILD SUCCESS; 128 cases, 124 passed, 4 skipped, failures/errors 0; JAR собран.
- Node frontend tests: 28/28 PASS.
- Финальная Vite production build после последней правки округления: PASS.
- git diff --check: PASS.

Первый запуск H02 остановился на компиляции теста: у нового DTO не было передано поле imageDataUrl. Тест исправлен; последующие полные проверки успешны. Один финальный запуск Vite был остановлен механизмом автоматического одобрения из-за лимита использования до выполнения команды; повтор после возобновления работы прошёл.

## Изменения контракта и приёмка

- POST /api/sales теперь требует expectedTotal с точностью до двух знаков. Старый frontend без этого поля получит 400; backend/frontend следует обновлять совместно.
- PATCH /api/perfumes/{id} и /api/bottles/{id} больше не меняют stockQuantity. Для остатков остаются stock-adjustments.
- PATCH /api/perfumes/{id}/image и /api/bottles/{id}/image принимают imageDataUrl.
- Миграция 019 добавляет nullable request_hash для совместимости с историческими строками. Старые idempotency keys без fingerprint не считаются доказательством совпадения запроса и дают конфликт; проверять такие операции следует по истории продаж, без нового ключа наугад.

## Оставшиеся проблемы

- PostgreSQL/Docker недоступен: 4 прежних DB tests пропущены. Fresh/upgrade миграция 019, реальные параллельные checkout/update/archive, rollback и HTTP loss после реального commit ещё не проверены.
- Frontend checkout-тесты исполняют модуль с заменёнными storage/network; это не browser E2E и не доказательство работы реальной БД.
- Неопределённый запрос сохраняется локально. Очистка браузерного хранилища или переход на другое устройство требует сверки истории продаж. Межвкладочная одновременная отправка разных новых чеков отдельно не тестировалась.
- M17 (инвентаризация через устаревшую дельту), остальные MEDIUM/LOW и оставшаяся приёмка security-итерации не объявляются закрытыми.
- Косметический рефакторинг не выполнялся.

## Следующий этап

Итерация 4 — Database / Transactions / Concurrency: согласование расходов со сменой, инвариант последнего ADMIN, переходы регистрации, инвентаризация, исправления миграций и интеграционные проверки.

После итерации 3 остаются три плановые итерации: 4, 5 (Frontend ↔ Backend), 6 (Architecture / Performance / LOW). Блокирующие приёмочные проверки предыдущих итераций также остаются до релиза.
