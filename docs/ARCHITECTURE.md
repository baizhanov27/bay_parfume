# Архитектура BAY Parfume

## Принятое решение

Backend — модульный монолит Spring Boot с группировкой по бизнес-функциям и слоями внутри каждой функции. Он собирается в один JAR и использует общую PostgreSQL. Frontend — отдельное приложение Vite на JavaScript. Продажа, списание остатков и аудит сохраняются в одной транзакции.

Сущности содержат JPA-аннотации: полная независимость домена от persistence-фреймворка не заявляется. Отдельные модели хранения и домена для текущего масштаба добавили бы дублирование.

```mermaid
flowchart LR
    Browser[Браузер] --> Frontend[Vite frontend]
    Frontend --> HTTP[REST API / Security]
    HTTP --> App[Прикладные сервисы]
    App --> Repositories[Spring Data repositories]
    Repositories --> DB[(PostgreSQL / Liquibase)]
    App --> Port[NotificationGateway]
    Port -. реализация .-> Adapter[TelegramBotService]
    Adapter --> Telegram[Telegram API]
    Telegram --> Inbound[Webhook / Long polling]
    Inbound --> Registration[Identity: регистрация]
```

## Backend

Пакеты под `src/main/java/kz/bay/parfume`:

```text
BayParfumeApplication.java       запуск и корень component scan
bootstrap/                      initial admin / demo seeders
modules/
  identity/                     пользователи, вход, refresh tokens, регистрация
  inventory/                    парфюмы, флаконы, остатки и движения
  sales/                        продажи, позиции, способы оплаты
  cash/                         кассовые смены и блокировки
  expenses/                     расходы
  reports/                      агрегированные отчёты
  audit/                        журнал действий
  settings/                     настройки продаж
integration/telegram/           транспорт, диалог регистрации, его хранение
platform/
  config/                       Spring, CORS, OpenAPI, startup checks
  security/                     JWT, фильтр аутентификации, rate limiting
  web/                          health endpoint, ошибки HTTP, request utilities
shared/
  api/                          общий envelope ответа и ошибок
  exception/                    прикладное исключение
  notification/                 исходящий порт NotificationGateway
  persistence/                  базовые JPA-классы
  security/                     роль и контекст текущего пользователя
  util/                         деньги и валидация изображений
```

Внутри модуля создаются только используемые слои:

| Пакет | Ответственность |
|---|---|
| `api` | HTTP mapping, входная валидация, вызов сервиса |
| `dto` | Контракты запросов и ответов для сервисов и контроллеров |
| `application` | Сценарии, транзакции, проверки прав, координация |
| `domain` | JPA-сущности и перечисления |
| `persistence` | Spring Data repositories и запросы |

Например, продажа реализована в `modules/sales/api/SaleController.java`, `modules/sales/application/SaleService.java`, `modules/sales/domain/` и `modules/sales/persistence/`. Тесты зеркально расположены в `src/test/java`.

## Правила зависимостей

1. Контроллеры вызывают сервисы и возвращают DTO. Доступ к репозиториям и возврат JPA-сущностей запрещены.
2. Домен не зависит от контроллеров, DTO, прикладных сервисов или инфраструктуры приложения. Допустимы JPA, Lombok и базовые сущности.
3. Репозитории не зависят от контроллеров, DTO и прикладных сервисов.
4. Бизнес-модули не зависят от Telegram. Уведомления идут через `NotificationGateway`.
5. `shared` не зависит от бизнес-модулей, `platform`, `integration` и `bootstrap`.
6. `UserPrincipalMapper` на границе аутентификации преобразует `User` в общий контекст. Общий контекст не ссылается на JPA-сущность.

Правила исполняются ArchUnit в `architecture/ArchitectureTest.java` при `mvn test`. Проверяется байткод: сигнатуры, поля и вызовы, а не только импорты.

### Межмодульная координация

Модули имеют логические, а не отдельные deployment-границы. Существующие обращения между модулями сохранены:

- продажи блокируют смену и складские позиции, обновляют остатки, фиксируют продажу и аудит;
- касса использует пользователей и отчёты;
- отчёты читают продажи, смены, расходы и склад;
- регистрация и управление сотрудниками используют аудит;
- seeders создают данные нескольких модулей.

Граф бизнес-модулей пока не ацикличен: касса вызывает отчёты, отчёты читают кассу. ArchUnit не утверждает обратное. При росте проекта запросы для отчётов можно выделить в query-интерфейсы, изменение чужих агрегатов — в прикладные контракты. Это требует тестов транзакционных сценариев.

### Транзакции и внешние эффекты

Границы `@Transactional`, pessimistic locks и идемпотентность сохранены. Перемещение Java-пакетов не меняет таблицы, REST-маршруты и JSON-поля. Полное имя enum в JPQL обновлено. Liquibase остаётся источником миграций схемы.

Telegram сохраняет best-effort доставку: исключения логируются, доставка не гарантируется. Некоторые уведомления отправляются внутри транзакции до commit. Для гарантии «уведомлять только о сохранённом событии» отдельным изменением нужен transactional outbox с повторными попытками; интерфейс сам по себе этого не обеспечивает.

## Frontend

```text
frontend/src/
  app/app.js                    состояние, запуск, страницы, DOM-обработчики
  api/apiClient.js              HTTP, refresh-token flow, хранение сессии
  features/
    inventory/catalog.js        адаптация API-карточек, единицы и лимиты
    sales/cart.js               расчёты корзины и ограничения скидки
    sales/cart-item.js          идентификатор позиции, сумма строки, оплата
  shared/
    lib/formatters.js           форматирование и HTML escaping
    ui/icons.js                 SVG-иконки
  styles/styles.css             оформление
```

`createCartModel(state)` читает актуальное состояние при каждом вызове: замена корзины и обновление настроек не оставляют устаревшие расчёты. Расчётные модули не обращаются к DOM, localStorage или HTTP и импортируются непосредственно в Node-тестах.

Импорты направлены от `app` к `features`, `api` и `shared`; `features` могут использовать `shared`; `shared` не импортирует вышележащие уровни. `tests/architecture.test.mjs` проверяет направление импортов, существование файлов и отсутствие циклов.

`app.js` ещё содержит страницы и DOM-обработчики. Для дальнейшего дробления UI нужны компонентные либо браузерные тесты регистрации, продажи и закрытия смены. Текущие smoke-тесты по исходному коду их не заменяют. CSS остаётся общим; визуальная переработка в этот рефакторинг не входит.

## Добавление функциональности

1. Выбрать бизнес-модуль по назначению функции.
2. Добавить DTO, прикладной сценарий и HTTP mapping в соответствующие слои.
3. Изменения схемы оформить новым Liquibase changeset; опубликованные changeset не переписывать.
4. Проверить права, транзакции, повторные запросы и конкурентные изменения.
5. Добавить поведенческие тесты и пройти архитектурные правила.
6. Расчёты frontend размещать в `features`, независимые общие функции — в `shared`.

## Проверка

Из корня:

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd package -DskipTests
```

Из `frontend`:

```powershell
npm ci
npm run lint
npm test
npm run build
```

`CashShiftRepositoryConcurrencyTest` требует Docker и PostgreSQL Testcontainers; без Docker пропускается. Перед релизом проверку блокировок необходимо выполнить с Docker. Unit-тесты и сборка не подтверждают миграции и запуск с реальной production-БД.

REST-контракты доступны в Swagger `/swagger-ui.html`, OpenAPI — `/v3/api-docs`. Инструкции запуска находятся в README и deployment-документации.
