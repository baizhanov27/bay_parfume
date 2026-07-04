# Архитектура BAY Parfume v2.0

Проект приведён к структуре, похожей на `gocomp_service_attractor`: backend находится в корне репозитория, frontend вынесен в отдельную папку `frontend/`.

```mermaid
flowchart TD
    Browser["Web Browser"] --> Frontend["frontend: Vite + HTML/CSS/Vanilla JS"]
    Frontend --> API["Spring Boot REST API"]
    API --> DB["PostgreSQL"]
    Telegram["Telegram Bot"] --> API
    API --> Telegram
```

## Backend

```text
src/main/java/kz/bay/parfume
├─ config/          # Security, CORS, Telegram/JWT настройки
├─ controller/      # REST API
├─ dto/             # request/response модели
├─ entity/          # JPA сущности
├─ enums/           # роли, статусы, способы оплаты
├─ exception/       # единый обработчик ошибок
├─ repository/      # Spring Data JPA
├─ security/        # JWT-каркас
├─ service/         # бизнес-логика
├─ telegram/        # маршрутизация Telegram-команд
└─ util/            # общие утилиты
```

### Основные backend-модули

- `auth` — вход, создание пароля после подтверждения регистрации.
- `registration` — заявки из Telegram и подтверждение через web-админку.
- `perfume` — склад, карточка парфюма, остатки.
- `cash` — открытие и закрытие кассовой смены.
- `sale` — продажа, уменьшение остатка, фиксация оплаты.
- `expense` — расходы с уведомлением ADMIN.
- `report` — дневные и периодические отчёты.
- `audit` — журнал действий.
- `telegram` — только регистрация и уведомления, не основной интерфейс.

## Frontend

```text
frontend
├─ index.html
├─ package.json
├─ vite.config.js
└─ src
   ├─ api/apiClient.js
   ├─ app/app.js
   └─ styles/styles.css
```

Текущий интерактивный прототип перенесён в `frontend/src/app/app.js` и `frontend/src/styles/styles.css`.

## Потоки MVP

### Регистрация через Telegram

```mermaid
sequenceDiagram
    participant U as Пользователь
    participant T as Telegram Bot
    participant API as Spring Boot
    participant A as ADMIN Web
    U->>T: /start → Регистрация
    T->>API: POST /api/telegram/registration
    API->>A: заявка в /api/admin/registrations
    A->>API: approve / reject
    API->>T: уведомление пользователю
```

### Продажа

```mermaid
sequenceDiagram
    participant TR as TRADER Web
    participant API as Spring Boot
    participant DB as PostgreSQL
    TR->>API: POST /api/cash-shifts/open
    TR->>API: POST /api/sales
    API->>DB: проверить смену и остатки
    API->>DB: сохранить sale + sale_items
    API->>DB: уменьшить perfume.stock_quantity
    API->>DB: записать audit_log
    API-->>TR: продажа проведена
```

## REST API MVP

| Модуль | Endpoint |
|---|---|
| Auth | `POST /api/auth/login`, `POST /api/auth/password/setup` |
| Telegram | `POST /api/telegram/registration` |
| Заявки | `GET /api/admin/registrations`, `POST /api/admin/registrations/{id}/approve`, `POST /api/admin/registrations/{id}/reject` |
| Склад | `GET /api/perfumes`, `GET /api/perfumes/{id}`, `POST /api/perfumes`, `PATCH /api/perfumes/{id}` |
| Остатки | `POST /api/perfumes/{id}/stock-adjustments` |
| Касса | `GET /api/cash-shifts/current`, `POST /api/cash-shifts/open`, `POST /api/cash-shifts/{id}/close` |
| Продажи | `GET /api/sales`, `POST /api/sales` |
| Расходы | `GET /api/expenses`, `POST /api/expenses` |
| Отчёты | `GET /api/reports/daily?date=2026-06-30` |
| Работники | `GET /api/admin/workers`, `PATCH /api/admin/workers/{id}/status` |
| Журнал | `GET /api/audit-log` |

## Что дальше реализовывать

1. Подключить настоящую JWT-авторизацию и роли `ADMIN/TRADER`.
2. Заменить demo-ответы сервисов на JPA-транзакции.
3. Реализовать Telegram Bot API/webhook.
4. Связать frontend с `apiClient`.
5. Добавить интеграционные тесты для продажи и уменьшения остатка.
