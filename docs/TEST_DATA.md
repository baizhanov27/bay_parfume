# Минимальные тестовые данные

Проект умеет заполнить локальную БД минимальным набором данных для ручной проверки сайта.

## Как включить

В `.env` или `.env.server` поставьте:

```env
APP_SEED_TEST_DATA=true
```

Также должны быть заданы начальные пользователи:

```env
INITIAL_ADMIN_EMAIL=admin@example.com
INITIAL_ADMIN_PASSWORD=BayAdmin_2026_Local
INITIAL_ADMIN_FULL_NAME=BAY Admin

INITIAL_TRADER_EMAIL=trader2@mail.com
INITIAL_TRADER_PASSWORD=trader_password_12345
INITIAL_TRADER_FULL_NAME=BAY Trader
INITIAL_TRADER_PHONE=+996700000002
```

После перезапуска backend создаст данные один раз. Повторный запуск не дублирует данные, потому что seeder создаёт marker в `audit_log`.

## Что создаётся

- активный ADMIN из `INITIAL_ADMIN_*`;
- активный TRADER из `INITIAL_TRADER_*`;
- 4 активных парфюма;
- 1 архивный парфюм;
- 1 закрытая кассовая смена за сегодняшний день;
- 1 продажа за сегодняшний день;
- 1 расход за сегодняшний день;
- движения склада;
- audit log записи.

## Данные для входа

```text
ADMIN:  admin@example.com / BayAdmin_2026_Local
TRADER: trader2@mail.com / trader_password_12345
```

Если вы поменяли значения в `.env`, используйте свои email/password.

## Что проверить вручную

1. Войти как ADMIN.
2. Открыть склад и увидеть тестовые парфюмы.
3. Открыть отчёты за сегодня и увидеть продажу/расход.
4. Открыть журнал действий.
5. Войти как TRADER.
6. Проверить, что TRADER видит только кассу, склад и личный кабинет.
7. Открыть новую смену, продать тестовый парфюм и закрыть смену.
